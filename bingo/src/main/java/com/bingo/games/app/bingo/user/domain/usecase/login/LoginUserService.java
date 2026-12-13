package com.bingo.games.app.bingo.user.domain.usecase.login;

import com.bingo.games.app.bingo.auth.JwtTokenService;
import com.bingo.games.app.bingo.user.infra.repositories.queries.JdbcUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Service
public class LoginUserService implements ILoginUser {

    private static final int BCRYPT_MAX_PASSWORD_BYTES = 72;

    private final JdbcUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokens;

    public LoginUserService(JdbcUserRepository users,
                            PasswordEncoder passwordEncoder,
                            JwtTokenService tokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
    }

    @Override
    public LoginUserOutput execute(LoginUserInput input) {
        if (input.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES) {
            throw invalidCredentials();
        }
        var credentials = users.findCredentialsByEmail(input.email())
                .orElseThrow(LoginUserService::invalidCredentials);
        if (!passwordEncoder.matches(input.password(), credentials.passwordHash())) {
            throw invalidCredentials();
        }
        JwtTokenService.Token token = tokens.issue(credentials.id());
        return new LoginUserOutput(token.token(), token.expiresIn());
    }

    private static ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou senha inválidos");
    }
}
