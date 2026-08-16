package com.eaglebank.account;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {

    private final JdbcClient jdbcClient;

    public AccountRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void save(BankAccount account) {
        jdbcClient
                .sql("""
                    insert into accounts (
                        account_number,
                        user_id,
                        sort_code,
                        name,
                        account_type,
                        balance,
                        currency,
                        created_timestamp,
                        updated_timestamp
                    ) values (
                        :accountNumber,
                        :userId,
                        :sortCode,
                        :name,
                        :accountType,
                        :balance,
                        :currency,
                        :createdTimestamp,
                        :updatedTimestamp
                    )
                    """)
                .param("accountNumber", account.accountNumber())
                .param("userId", account.userId())
                .param("sortCode", account.sortCode())
                .param("name", account.name())
                .param("accountType", account.accountType())
                .param("balance", account.balance())
                .param("currency", account.currency())
                .param("createdTimestamp", account.createdTimestamp().atOffset(ZoneOffset.UTC))
                .param("updatedTimestamp", account.updatedTimestamp().atOffset(ZoneOffset.UTC))
                .update();
    }

    public Optional<BankAccount> findByAccountNumber(String accountNumber) {
        return jdbcClient
                .sql("""
                    select
                        account_number,
                        user_id,
                        sort_code,
                        name,
                        account_type,
                        balance,
                        currency,
                        created_timestamp,
                        updated_timestamp
                    from accounts
                    where account_number = :accountNumber
                    """)
                .param("accountNumber", accountNumber)
                .query(this::mapAccount)
                .optional();
    }

    public List<BankAccount> findByUserId(String userId) {
        return jdbcClient
                .sql("""
                    select
                        account_number,
                        user_id,
                        sort_code,
                        name,
                        account_type,
                        balance,
                        currency,
                        created_timestamp,
                        updated_timestamp
                    from accounts
                    where user_id = :userId
                    order by account_number
                    """)
                .param("userId", userId)
                .query(this::mapAccount)
                .list();
    }

    public void update(BankAccount account) {
        jdbcClient
                .sql("""
                    update accounts
                    set name = :name,
                        account_type = :accountType,
                        updated_timestamp = :updatedTimestamp
                    where account_number = :accountNumber
                    """)
                .param("name", account.name())
                .param("accountType", account.accountType())
                .param("updatedTimestamp", account.updatedTimestamp().atOffset(ZoneOffset.UTC))
                .param("accountNumber", account.accountNumber())
                .update();
    }

    public void delete(String accountNumber) {
        jdbcClient.sql("""
            delete from accounts
            where account_number = :accountNumber
            """).param("accountNumber", accountNumber).update();
    }

    public void deposit(String accountNumber, BigDecimal amount, Instant updatedTimestamp) {

        jdbcClient
                .sql("""
                    update accounts
                    set balance = balance + :amount,
                        updated_timestamp = :updatedTimestamp
                    where account_number = :accountNumber
                    """)
                .param("amount", amount)
                .param("updatedTimestamp", updatedTimestamp.atOffset(ZoneOffset.UTC))
                .param("accountNumber", accountNumber)
                .update();
    }

    public boolean withdraw(String accountNumber, BigDecimal amount, Instant updatedTimestamp) {

        var rowsUpdated = jdbcClient
                .sql("""
                    update accounts
                    set balance = balance - :amount,
                        updated_timestamp = :updatedTimestamp
                    where account_number = :accountNumber
                      and balance >= :amount
                    """)
                .param("amount", amount)
                .param("updatedTimestamp", updatedTimestamp.atOffset(ZoneOffset.UTC))
                .param("accountNumber", accountNumber)
                .update();

        return rowsUpdated == 1;
    }

    private BankAccount mapAccount(ResultSet rs, int rowNum) throws SQLException {
        return new BankAccount(
                rs.getString("account_number"),
                rs.getString("user_id"),
                rs.getString("sort_code"),
                rs.getString("name"),
                rs.getString("account_type"),
                rs.getBigDecimal("balance"),
                rs.getString("currency"),
                rs.getObject("created_timestamp", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_timestamp", OffsetDateTime.class).toInstant());
    }
}
