package com.bingo.games.app.bingo.game;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class GameModeImmutabilityIntegrationTest {

    @Autowired
    private JdbcClient jdbc;

    @Test
    void postgresTriggerRejectsModeChangeButAllowsOtherUpdates() {
        UUID ownerId = UUID.randomUUID();
        UUID gameId = UUID.randomUUID();
        String joinCode = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();

        try {
            jdbc.sql("""
                INSERT INTO app_user (id, name, email, password_hash)
                VALUES (:id, 'Owner', :email, 'test-hash')
                """)
                .param("id", ownerId)
                .param("email", ownerId + "@test.example")
                .update();
            jdbc.sql("""
                INSERT INTO game (id, name, owner_id, join_code, mode)
                VALUES (:id, 'Game', :owner_id, :join_code, 'AUTOMATIC')
                """)
                .param("id", gameId)
                .param("owner_id", ownerId)
                .param("join_code", joinCode)
                .update();

            jdbc.sql("UPDATE game SET name = 'Updated game' WHERE id = :id")
                    .param("id", gameId)
                    .update();
            assertEquals("AUTOMATIC", modeFor(gameId));

            assertThrows(DataAccessException.class, () -> jdbc.sql(
                            "UPDATE game SET mode = 'MANUAL' WHERE id = :id")
                    .param("id", gameId)
                    .update());
            assertEquals("AUTOMATIC", modeFor(gameId));
        } finally {
            try {
                jdbc.sql("DELETE FROM game WHERE id = :id").param("id", gameId).update();
            } finally {
                jdbc.sql("DELETE FROM app_user WHERE id = :id").param("id", ownerId).update();
            }
        }
    }

    private String modeFor(UUID gameId) {
        return jdbc.sql("SELECT mode FROM game WHERE id = :id")
                .param("id", gameId)
                .query(String.class)
                .single();
    }
}
