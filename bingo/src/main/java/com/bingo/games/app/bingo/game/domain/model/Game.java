package com.bingo.games.app.bingo.game.domain.model;

import java.util.UUID;

public record Game(
        UUID id,
        String name,
        UUID ownerId,
        String joinCode,
        GameMode mode,
        GameStatus status
) {
}
