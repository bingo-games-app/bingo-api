package com.bingo.games.app.bingo.user.domain.usecase.login;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public interface ILoginUser {

    LoginUserOutput execute(LoginUserInput input);

    record LoginUserInput(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank String password
    ) {
        public LoginUserInput {
            email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        }
    }

    record LoginUserOutput(String token, long expiresIn) {
    }
}
