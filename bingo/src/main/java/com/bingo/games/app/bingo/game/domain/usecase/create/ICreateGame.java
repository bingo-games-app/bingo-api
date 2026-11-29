package com.bingo.games.app.bingo.game.domain.usecase.create;

import com.bingo.games.app.bingo.game.domain.model.Game;
import com.bingo.games.app.bingo.game.domain.model.GameMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public interface ICreateGame {

    Game execute(CreateGameInput input, UUID ownerId);

    record CreateGameInput(
            @NotBlank @Size(max = 100) String name,
            @NotNull GameMode mode
    ) {
    }
}
