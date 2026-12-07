package com.gsestetica.controller;

import com.gsestetica.dto.Dtos.AuthResponse;
import com.gsestetica.dto.Dtos.LoginRequest;
import com.gsestetica.dto.Dtos.RegisterRequest;
import com.gsestetica.dto.Dtos.UserResponse;
import com.gsestetica.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * AUTH CONTROLLER — AS ROTAS DE CONTA (públicas, menos o /me)
 * ============================================================
 *  POST /api/auth/register -> cria a conta e já devolve o token.
 *  POST /api/auth/login    -> entra com e-mail e senha, devolve o token.
 *  GET  /api/auth/me       -> diz quem é o dono do token (precisa estar logado).
 *
 * O site guarda o token no localStorage e manda ele no cabeçalho
 * "Authorization: Bearer <token>" em toda chamada protegida.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @GetMapping("/me")
    public UserResponse me(HttpServletRequest request) {
        // O filtro JwtAuthFilter já anotou o id na requisição.
        Long userId = (Long) request.getAttribute("authUserId");
        return authService.me(userId);
    }
}
