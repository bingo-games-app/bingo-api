package com.bingo.games.app.bingo.user.domain.usecase.register;

import com.bingo.games.app.bingo.user.domain.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public interface IRegisterUser {

    User execute(RegisterUserInput input);

    record RegisterUserInput(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8) String password
    ) {
        public RegisterUserInput {
            email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        }
    }
}
