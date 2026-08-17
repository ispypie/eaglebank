package com.eaglebank.transaction;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class TransactionRepository {

    private final JdbcClient jdbcClient;

    public TransactionRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void save(Transaction transaction, String idempotencyKey, String requestFingerprint) {
        jdbcClient
                .sql("""
                    insert into transactions (
                        id,
                        account_number,
                        user_id,
                        amount,
                        currency,
                        type,
                        reference,
                        idempotency_key,
                        request_fingerprint,
                        created_timestamp
                    ) values (
                        :id,
                        :accountNumber,
                        :userId,
                        :amount,
                        :currency,
                        :type,
                        :reference,
                        :idempotencyKey,
                        :requestFingerprint,
                        :createdTimestamp
                    )
                    """)
                .param("id", transaction.id())
                .param("accountNumber", transaction.accountNumber())
                .param("userId", transaction.userId())
                .param("amount", transaction.amount())
                .param("currency", transaction.currency())
                .param("type", transaction.type())
                .param("reference", transaction.reference())
                .param("idempotencyKey", idempotencyKey)
                .param("requestFingerprint", requestFingerprint)
                .param("createdTimestamp", transaction.createdTimestamp().atOffset(ZoneOffset.UTC))
                .update();
    }

    public void acquireIdempotencyLock(String accountNumber, String idempotencyKey) {
        jdbcClient
                .sql("""
                    select 1
                    from pg_advisory_xact_lock(hashtextextended(:lockKey, 0))
                    """)
                .param("lockKey", accountNumber + ":" + idempotencyKey)
                .query(Integer.class)
                .single();
    }

    public Optional<IdempotentTransaction> findByIdempotencyKey(String accountNumber, String idempotencyKey) {
        return jdbcClient
                .sql("""
                    select
                        id,
                        account_number,
                        user_id,
                        amount,
                        currency,
                        type,
                        reference,
                        request_fingerprint,
                        created_timestamp
                    from transactions
                    where account_number = :accountNumber
                      and idempotency_key = :idempotencyKey
                    """)
                .param("accountNumber", accountNumber)
                .param("idempotencyKey", idempotencyKey)
                .query((rs, rowNum) ->
                        new IdempotentTransaction(mapTransaction(rs, rowNum), rs.getString("request_fingerprint")))
                .optional();
    }

    public Optional<Transaction> findById(String id) {
        return jdbcClient.sql("""
            select
                id,
                account_number,
                user_id,
                amount,
                currency,
                type,
                reference,
                created_timestamp
            from transactions
            where id = :id
            """).param("id", id).query(this::mapTransaction).optional();
    }

    private Transaction mapTransaction(ResultSet rs, int rowNum) throws SQLException {
        return new Transaction(
                rs.getString("id"),
                rs.getString("account_number"),
                rs.getString("user_id"),
                rs.getBigDecimal("amount"),
                rs.getString("currency"),
                rs.getString("type"),
                rs.getString("reference"),
                rs.getObject("created_timestamp", OffsetDateTime.class).toInstant());
    }

    public List<Transaction> findByAccountNumber(String accountNumber) {
        return jdbcClient
                .sql("""
                    select
                        id,
                        account_number,
                        user_id,
                        amount,
                        currency,
                        type,
                        reference,
                        created_timestamp
                    from transactions
                    where account_number = :accountNumber
                    order by created_timestamp desc
                    """)
                .param("accountNumber", accountNumber)
                .query(this::mapTransaction)
                .list();
    }
}
