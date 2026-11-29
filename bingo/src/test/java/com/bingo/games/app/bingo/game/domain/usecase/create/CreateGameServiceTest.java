package com.bingo.games.app.bingo.game.domain.usecase.create;

import com.bingo.games.app.bingo.game.domain.model.Game;
import com.bingo.games.app.bingo.game.domain.model.GameMode;
import com.bingo.games.app.bingo.game.domain.model.GameStatus;
import com.bingo.games.app.bingo.game.infra.repositories.commands.persist.JdbcPersistGameRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateGameServiceTest {

    @Test
    void retriesJoinCodeCollisionAndCreatesWaitingGame() {
        UUID ownerId = UUID.randomUUID();
        var repository = new FakeGameRepository(1);
        var service = new CreateGameService(repository);

        Game game = service.execute(new ICreateGame.CreateGameInput("Bingo da Turma", GameMode.AUTOMATIC), ownerId);

        assertEquals(2, repository.codes.size());
        assertTrue(repository.codes.stream().allMatch(code -> code.matches("[A-Z0-9]{6}")));
        assertEquals(ownerId, game.ownerId());
        assertEquals(GameMode.AUTOMATIC, game.mode());
        assertEquals(GameStatus.WAITING, game.status());
    }

    @Test
    void stopsAfterMaximumNumberOfCollisions() {
        var repository = new FakeGameRepository(10);
        var service = new CreateGameService(repository);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.execute(new ICreateGame.CreateGameInput("Bingo", GameMode.MANUAL), UUID.randomUUID()));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, error.getStatusCode());
        assertEquals(10, repository.codes.size());
    }

    private static class FakeGameRepository extends JdbcPersistGameRepository {
        private final int collisionCount;
        private final ArrayList<String> codes = new ArrayList<>();

        private FakeGameRepository(int collisionCount) {
            super(null);
            this.collisionCount = collisionCount;
        }

        @Override
        public Optional<Game> save(String name, UUID ownerId, String joinCode, GameMode mode) {
            codes.add(joinCode);
            if (codes.size() <= collisionCount) {
                return Optional.empty();
            }
            return Optional.of(new Game(UUID.randomUUID(), name, ownerId, joinCode, mode, GameStatus.WAITING));
        }
    }
}
