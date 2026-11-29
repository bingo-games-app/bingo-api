package com.bingo.games.app.bingo.user.domain.usecase.login;

import com.bingo.games.app.bingo.auth.JwtTokenService;
import com.bingo.games.app.bingo.user.infra.repositories.queries.JdbcUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginUserServiceTest {

    @Test
    void validCredentialsIssueTokenForUser() {
        UUID userId = UUID.randomUUID();
        var encoder = new BCryptPasswordEncoder();
        var users = new FakeUserRepository(Optional.of(
                new JdbcUserRepository.UserCredentials(userId, encoder.encode("Senha123"))));
        var tokens = new FakeJwtTokenService();
        var service = new LoginUserService(users, encoder, tokens);

        ILoginUser.LoginUserOutput output = service.execute(
                new ILoginUser.LoginUserInput(" PERSON@Example.com ", "Senha123"));

        assertEquals("person@example.com", users.email);
        assertEquals("test-token", output.token());
        assertEquals(86400, output.expiresIn());
        assertEquals(userId, tokens.issuedFor);
    }

    @Test
    void unknownEmailAndWrongPasswordUseUnauthorizedResponse() {
        var encoder = new BCryptPasswordEncoder();
        var missingUser = new LoginUserService(
                new FakeUserRepository(Optional.empty()), encoder, new FakeJwtTokenService());
        var wrongPassword = new LoginUserService(
                new FakeUserRepository(Optional.of(new JdbcUserRepository.UserCredentials(
                        UUID.randomUUID(), encoder.encode("Senha123")))), encoder, new FakeJwtTokenService());

        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> missingUser.execute(new ILoginUser.LoginUserInput("a@example.com", "Senha123")))
                .getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> wrongPassword.execute(new ILoginUser.LoginUserInput("a@example.com", "SenhaErrada")))
                .getStatusCode());
    }

    @Test
    void passwordOverBcryptByteLimitIsRejectedBeforeLookup() {
        var users = new FakeUserRepository(Optional.empty());
        var tokens = new FakeJwtTokenService();
        var service = new LoginUserService(users, new BCryptPasswordEncoder(), tokens);

        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.execute(new ILoginUser.LoginUserInput("a@example.com", "á".repeat(37))))
                .getStatusCode());
        assertEquals(null, users.email);
        assertEquals(null, tokens.issuedFor);
    }

    private static class FakeUserRepository extends JdbcUserRepository {
        private final Optional<UserCredentials> result;
        private String email;

        private FakeUserRepository(Optional<UserCredentials> result) {
            super(null);
            this.result = result;
        }

        @Override
        public Optional<UserCredentials> findCredentialsByEmail(String email) {
            this.email = email;
            return result;
        }
    }

    private static class FakeJwtTokenService extends JwtTokenService {
        private UUID issuedFor;

        private FakeJwtTokenService() {
            super(null, 86400);
        }

        @Override
        public Token issue(UUID userId) {
            issuedFor = userId;
            return new Token("test-token", 86400);
        }
    }
}
