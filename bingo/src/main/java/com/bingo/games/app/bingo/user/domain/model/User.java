package com.bingo.games.app.bingo.user.domain.model;

import java.util.UUID;

public record User(UUID id, String name, String email) {
}
