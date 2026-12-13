package com.bingo.games.app.bingo.user.domain.usecase.register;

import com.bingo.games.app.bingo.user.domain.model.User;
import com.bingo.games.app.bingo.user.infra.repositories.commands.persist.JdbcPersistUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegisterUserServiceTest {

    @Test
    void savesOnlyBcryptHashAndReturnsPublicUserFields() {
        var repository = new FakeUserRepository();
        var encoder = new BCryptPasswordEncoder();
        var service = new RegisterUserService(repository, encoder);

        User created = service.execute(new IRegisterUser.RegisterUserInput(
                "Organizador", "  PERSON@Example.com ", "Senha123"));

        assertEquals("person@example.com", repository.email);
        assertTrue(encoder.matches("Senha123", repository.passwordHash));
        assertFalse(repository.passwordHash.equals("Senha123"));
        assertEquals("person@example.com", created.email());
        assertEquals("Organizador", created.name());
    }

    @Test
    void duplicateEmailReturnsConflict() {
        var repository = new FakeUserRepository();
        repository.result = Optional.empty();
        var service = new RegisterUserService(repository, new BCryptPasswordEncoder());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.execute(new IRegisterUser.RegisterUserInput(
                        "Organizador", "person@example.com", "Senha123")));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }

    @Test
    void rejectsPasswordOverBcryptByteLimit() {
        var repository = new FakeUserRepository();
        var service = new RegisterUserService(repository, new BCryptPasswordEncoder());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.execute(new IRegisterUser.RegisterUserInput(
                        "Organizador", "person@example.com", "á".repeat(37))));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals(0, repository.calls);
    }

    private static class FakeUserRepository extends JdbcPersistUserRepository {
        private Optional<User> result = Optional.of(new User(UUID.randomUUID(), "Organizador", "person@example.com"));
        private String email;
        private String passwordHash;
        private int calls;

        private FakeUserRepository() {
            super(null);
        }

        @Override
        public Optional<User> save(String name, String email, String passwordHash) {
            this.calls++;
            this.email = email;
            this.passwordHash = passwordHash;
            return result;
        }
    }
}
