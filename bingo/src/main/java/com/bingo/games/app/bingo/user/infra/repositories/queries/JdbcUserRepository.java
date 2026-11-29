package com.bingo.games.app.bingo.user.infra.repositories.queries;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JdbcUserRepository {

    private final JdbcClient jdbc;

    public JdbcUserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<UserCredentials> findCredentialsByEmail(String email) {
        return jdbc.sql("""
                        SELECT id, password_hash
                          FROM app_user
                         WHERE email = :email
                        """)
                .param("email", email)
                .query((rs, rowNum) -> new UserCredentials(
                        rs.getObject("id", java.util.UUID.class),
                        rs.getString("password_hash")))
                .optional();
    }

    public record UserCredentials(java.util.UUID id, String passwordHash) {
    }
}
