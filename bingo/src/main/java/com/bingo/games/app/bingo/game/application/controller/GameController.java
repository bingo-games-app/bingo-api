package com.bingo.games.app.bingo.game.application.controller;

import com.bingo.games.app.bingo.game.domain.model.Game;
import com.bingo.games.app.bingo.game.domain.usecase.create.ICreateGame;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/games")
public class GameController {

    private final ICreateGame createGame;

    public GameController(ICreateGame createGame) {
        this.createGame = createGame;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Game create(@Valid @RequestBody ICreateGame.CreateGameInput input,
                       @AuthenticationPrincipal Jwt jwt) {
        return createGame.execute(input, UUID.fromString(jwt.getSubject()));
    }
}
