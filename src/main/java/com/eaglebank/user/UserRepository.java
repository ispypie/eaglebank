package com.eaglebank.user;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {

    private final JdbcClient jdbcClient;

    public UserRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void save(User user) {
        jdbcClient
                .sql("""
                    insert into users (
                        id,
                        name,
                        address_line_1,
                        address_line_2,
                        address_line_3,
                        town,
                        county,
                        postcode,
                        phone_number,
                        email,
                        password_hash,
                        created_timestamp,
                        updated_timestamp
                    ) values (
                        :id,
                        :name,
                        :addressLine1,
                        :addressLine2,
                        :addressLine3,
                        :town,
                        :county,
                        :postcode,
                        :phoneNumber,
                        :email,
                        :passwordHash,
                        :createdTimestamp,
                        :updatedTimestamp
                    )
                    """)
                .param("id", user.id())
                .param("name", user.name())
                .param("addressLine1", user.address().line1())
                .param("addressLine2", user.address().line2())
                .param("addressLine3", user.address().line3())
                .param("town", user.address().town())
                .param("county", user.address().county())
                .param("postcode", user.address().postcode())
                .param("phoneNumber", user.phoneNumber())
                .param("email", user.email())
                .param("passwordHash", user.passwordHash())
                .param("createdTimestamp", user.createdTimestamp().atOffset(ZoneOffset.UTC))
                .param("updatedTimestamp", user.updatedTimestamp().atOffset(ZoneOffset.UTC))
                .update();
    }

    public Optional<User> findById(String id) {
        return jdbcClient.sql("""
            select
                id,
                name,
                address_line_1,
                address_line_2,
                address_line_3,
                town,
                county,
                postcode,
                phone_number,
                email,
                password_hash,
                created_timestamp,
                updated_timestamp
            from users
            where id = :id
            """).param("id", id).query(this::mapUser).optional();
    }

    private User mapUser(ResultSet rs, int rowNum) throws SQLException {
        return new User(
                rs.getString("id"),
                rs.getString("name"),
                new Address(
                        rs.getString("address_line_1"),
                        rs.getString("address_line_2"),
                        rs.getString("address_line_3"),
                        rs.getString("town"),
                        rs.getString("county"),
                        rs.getString("postcode")),
                rs.getString("phone_number"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getObject("created_timestamp", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_timestamp", OffsetDateTime.class).toInstant());
    }

    public boolean existsByEmail(String email) {
        return jdbcClient.sql("""
            select exists (
                select 1 from users
                         where email = :email
            )
            """).param("email", email).query(boolean.class).single();
    }

    public Optional<User> findByEmail(String email) {
        return jdbcClient.sql("""
            select
                id,
                name,
                address_line_1,
                address_line_2,
                address_line_3,
                town,
                county,
                postcode,
                phone_number,
                email,
                password_hash,
                created_timestamp,
                updated_timestamp
            from users
            where email = :email
            """).param("email", email).query(this::mapUser).optional();
    }

    public void update(User user) {
        jdbcClient
                .sql("""
                    update users
                    set name = :name,
                        address_line_1 = :addressLine1,
                        address_line_2 = :addressLine2,
                        address_line_3 = :addressLine3,
                        town = :town,
                        county = :county,
                        postcode = :postcode,
                        phone_number = :phoneNumber,
                        email = :email,
                        updated_timestamp = :updatedTimestamp
                    where id = :id
                    """)
                .param("name", user.name())
                .param("addressLine1", user.address().line1())
                .param("addressLine2", user.address().line2())
                .param("addressLine3", user.address().line3())
                .param("town", user.address().town())
                .param("county", user.address().county())
                .param("postcode", user.address().postcode())
                .param("phoneNumber", user.phoneNumber())
                .param("email", user.email())
                .param("updatedTimestamp", user.updatedTimestamp().atOffset(ZoneOffset.UTC))
                .param("id", user.id())
                .update();
    }

    public void delete(String userId) {
        jdbcClient.sql("""
            delete from users
            where id = :userId
            """).param("userId", userId).update();
    }
}
