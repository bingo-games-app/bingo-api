package com.bingo.games.app.bingo.user.infra.repositories.commands.persist;

import com.bingo.games.app.bingo.user.domain.model.User;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JdbcPersistUserRepository {

    private final JdbcClient jdbc;

    public JdbcPersistUserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<User> save(String name, String email, String passwordHash) {
        return jdbc.sql("""
                        INSERT INTO app_user (name, email, password_hash)
                        VALUES (:name, :email, :password_hash)
                        ON CONFLICT (email) DO NOTHING
                        RETURNING id, name, email
                        """)
                .param("name", name)
                .param("email", email)
                .param("password_hash", passwordHash)
                .query((rs, rowNum) -> new User(
                        rs.getObject("id", java.util.UUID.class),
                        rs.getString("name"),
                        rs.getString("email")))
                .optional();
    }
}
