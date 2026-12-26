package hr.kvizarena.backend.controller;

import hr.kvizarena.backend.auth.CurrentUser;
import hr.kvizarena.backend.dto.req.LoginRequest;
import hr.kvizarena.backend.dto.req.RegisterRequest;
import hr.kvizarena.backend.dto.res.AuthResponse;
import hr.kvizarena.backend.dto.res.UserResponse;
import hr.kvizarena.backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            authService.logout(auth.substring(7).trim());
        }
    }

    @GetMapping("/me")
    public UserResponse me(@CurrentUser UUID userId) {
        return authService.me(userId);
    }
}
