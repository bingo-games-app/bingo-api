package com.bingo.games.app.bingo.game.domain.usecase.create;

import com.bingo.games.app.bingo.game.domain.model.Game;
import com.bingo.games.app.bingo.game.infra.repositories.commands.persist.JdbcPersistGameRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.UUID;

@Service
public class CreateGameService implements ICreateGame {

    private static final char[] CODE_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".toCharArray();
    private static final int CODE_LENGTH = 6;
    private static final int MAX_ATTEMPTS = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JdbcPersistGameRepository games;

    public CreateGameService(JdbcPersistGameRepository games) {
        this.games = games;
    }

    @Override
    public Game execute(CreateGameInput input, UUID ownerId) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            var savedGame = games.save(input.name(), ownerId, newJoinCode(), input.mode());
            if (savedGame.isPresent()) {
                return savedGame.get();
            }
        }
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "Não foi possível gerar um código de sala único");
    }

    private static String newJoinCode() {
        char[] code = new char[CODE_LENGTH];
        for (int i = 0; i < code.length; i++) {
            code[i] = CODE_CHARACTERS[RANDOM.nextInt(CODE_CHARACTERS.length)];
        }
        return new String(code);
    }
}
