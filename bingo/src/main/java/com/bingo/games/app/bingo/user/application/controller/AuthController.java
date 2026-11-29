package com.bingo.games.app.bingo.user.application.controller;

import com.bingo.games.app.bingo.user.domain.model.User;
import com.bingo.games.app.bingo.user.domain.usecase.register.IRegisterUser;
import com.bingo.games.app.bingo.user.domain.usecase.login.ILoginUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final IRegisterUser registerUser;
    private final ILoginUser loginUser;

    public AuthController(IRegisterUser registerUser, ILoginUser loginUser) {
        this.registerUser = registerUser;
        this.loginUser = loginUser;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public User register(@Valid @RequestBody IRegisterUser.RegisterUserInput input) {
        return registerUser.execute(input);
    }

    @PostMapping("/login")
    public ILoginUser.LoginUserOutput login(@Valid @RequestBody ILoginUser.LoginUserInput input) {
        return loginUser.execute(input);
    }
}
