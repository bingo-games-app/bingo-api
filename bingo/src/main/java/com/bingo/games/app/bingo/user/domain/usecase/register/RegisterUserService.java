package com.bingo.games.app.bingo.user.domain.usecase.register;

import com.bingo.games.app.bingo.user.domain.model.User;
import com.bingo.games.app.bingo.user.infra.repositories.commands.persist.JdbcPersistUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Service
public class RegisterUserService implements IRegisterUser {

    private static final int BCRYPT_MAX_PASSWORD_BYTES = 72;

    private final JdbcPersistUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public RegisterUserService(JdbcPersistUserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public User execute(RegisterUserInput input) {
        if (input.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A senha deve possuir no máximo 72 bytes em UTF-8");
        }

        String passwordHash = passwordEncoder.encode(input.password());
        return users.save(input.name(), input.email(), passwordHash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Este email já está cadastrado"));
    }
}
