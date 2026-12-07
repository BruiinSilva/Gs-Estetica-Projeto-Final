package com.gsestetica.controller;

import com.gsestetica.dto.Dtos.AuthResponse;
import com.gsestetica.dto.Dtos.SocialTokenRequest;
import com.gsestetica.service.SocialAuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * LOGIN SOCIAL — AS ROTAS DOS BOTÕES (GOOGLE / FACEBOOK / LINKEDIN)
 * ====================================================================
 *  GET  /api/auth/social-config     -> diz ao site quais provedores
 *                                      estão configurados (só os IDs
 *                                      públicos, nunca os segredos).
 *  POST /api/auth/google            -> entra com o ID token do Google.
 *  POST /api/auth/facebook          -> entra com o token do Facebook.
 *  GET  /api/auth/linkedin          -> manda o navegador ao LinkedIn.
 *  GET  /api/auth/linkedin/callback -> o LinkedIn devolve aqui com um
 *                                      "code"; trocamos pelo perfil e
 *                                      voltamos ao site com #token=...
 *
 * Todas são públicas (o filtro JwtAuthFilter libera estas rotas).
 * O login social devolve o MESMO token JWT do login por e-mail:
 * depois de entrar, o site funciona igual para todo mundo.
 */
@RestController
@RequestMapping("/api/auth")
public class SocialAuthController {

    private final SocialAuthService social;

    // Para onde o LinkedIn devolve a pessoa depois do login.
    // O token vai no "#" do endereço: o navegador não manda o "#"
    // ao servidor nas próximas requisições, e o login.js lê ele ali.
    @Value("${social.frontend-url:https://bruiinsilva.github.io/Gs-Estetica-Projeto-Final/login.html}")
    private String frontendUrl;

    public SocialAuthController(SocialAuthService social) {
        this.social = social;
    }

    /** Diz ao site quais botões podem funcionar (IDs públicos). Vazio = não configurado. */
    @GetMapping("/social-config")
    public Map<String, String> socialConfig() {
        return Map.of(
                "googleClientId", social.googleClientId(),
                "facebookAppId", social.facebookAppId(),
                "linkedinClientId", social.linkedinClientId()
        );
    }

    /** Entra com o Google: o corpo é {"token": "<ID token do Google>"}. */
    @PostMapping("/google")
    public AuthResponse google(@Valid @RequestBody SocialTokenRequest req) {
        return social.loginWithGoogle(req.token());
    }

    /** Entra com o Facebook: o corpo é {"token": "<token de acesso do Facebook>"}. */
    @PostMapping("/facebook")
    public AuthResponse facebook(@Valid @RequestBody SocialTokenRequest req) {
        return social.loginWithFacebook(req.token());
    }

    /** Manda o navegador pedir o login no LinkedIn. */
    @GetMapping("/linkedin")
    public void linkedin(HttpServletResponse response) throws IOException {
        response.sendRedirect(social.linkedinAuthorizeUrl());
    }

    /**
     * Volta do LinkedIn: o LinkedIn devolve um "code" (ou "error",
     * se a pessoa cancelou). Trocamos o code pelo perfil, entramos
     * na conta e voltamos ao site com o token no "#".
     */
    @GetMapping("/linkedin/callback")
    public void linkedinCallback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String error,
            HttpServletResponse response) throws IOException {
        if (error != null || code == null || code.isBlank()) {
            response.sendRedirect(frontendUrl + "#social=erro&mensagem="
                    + URLEncoder.encode("Login com LinkedIn cancelado.", StandardCharsets.UTF_8));
            return;
        }
        try {
            AuthResponse auth = social.loginWithLinkedInCode(code);
            response.sendRedirect(frontendUrl + "#token=" + auth.token());
        } catch (ResponseStatusException e) {
            String message = e.getReason() != null ? e.getReason() : "Não consegui entrar com o LinkedIn.";
            response.sendRedirect(frontendUrl + "#social=erro&mensagem="
                    + URLEncoder.encode(message, StandardCharsets.UTF_8));
        }
    }
}
