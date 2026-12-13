package com.bingo.games.app.bingo.game.infra.repositories.commands.persist;

import com.bingo.games.app.bingo.game.domain.model.Game;
import com.bingo.games.app.bingo.game.domain.model.GameMode;
import com.bingo.games.app.bingo.game.domain.model.GameStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcPersistGameRepository {

    private final JdbcClient jdbc;

    public JdbcPersistGameRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Game> save(String name, UUID ownerId, String joinCode, GameMode mode) {
        return jdbc.sql("""
                        INSERT INTO game (name, owner_id, join_code, mode)
                        VALUES (:name, :owner_id, :join_code, :mode)
                        ON CONFLICT (join_code) DO NOTHING
                        RETURNING id, name, owner_id, join_code, mode, status
                        """)
                .param("name", name)
                .param("owner_id", ownerId)
                .param("join_code", joinCode)
                .param("mode", mode.name())
                .query((rs, rowNum) -> new Game(
                        rs.getObject("id", UUID.class),
                        rs.getString("name"),
                        rs.getObject("owner_id", UUID.class),
                        rs.getString("join_code"),
                        GameMode.valueOf(rs.getString("mode")),
                        GameStatus.valueOf(rs.getString("status"))))
                .optional();
    }
}
