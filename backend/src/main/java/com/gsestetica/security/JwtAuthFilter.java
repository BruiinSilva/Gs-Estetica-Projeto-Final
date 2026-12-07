package com.gsestetica.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * FILTRO DE AUTENTICAÇÃO — O "PORTEIRO" DA API
 * ==============================================
 * Toda requisição passa por aqui antes de chegar ao controller.
 * O filtro olha o cabeçalho "Authorization: Bearer <token>":
 *
 *  - Se a rota for pública (login, cadastro, catálogo, demo,
 *    webhook do Mercado Pago), deixa passar sem token.
 *  - Se houver um token válido, anota quem é o usuário na
 *    requisição (atributos "authUserId" e "authUserEmail") e deixa
 *    passar. Os controllers leem esses atributos.
 *  - Se a rota for protegida e não houver token válido, devolve
 *    401 com uma mensagem em português — e a requisição nem
 *    chega ao controller.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getServletPath();

        // Rotas públicas: não precisam de login.
        if (isPublic(path, request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        // Procura o token no cabeçalho "Authorization: Bearer <token>".
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            if (jwtService.isValid(token)) {
                // Token ok: anota quem é o usuário e deixa passar.
                request.setAttribute("authUserId", jwtService.extractUserId(token));
                request.setAttribute("authUserEmail", jwtService.extractEmail(token));
                chain.doFilter(request, response);
                return;
            }
        }

        // Sem token válido numa rota protegida: barra a entrada.
        // (O setCharacterEncoding é importante: sem ele os acentos
        // da mensagem chegam quebrados no navegador.)
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"erro\":\"Você precisa estar logado para acessar. Faça login e tente novamente.\"}");
    }

    /** Decide quais rotas são públicas. */
    private boolean isPublic(String path, String method) {
        // Cadastro, login e "quem sou eu" não — o /me PRECISA de token.
        if (path.startsWith("/api/auth/login") || path.startsWith("/api/auth/register")) {
            return true;
        }
        // Login social (Google, Facebook, LinkedIn) também é público:
        // é por ele que a pessoa ENTRA; o token só existe depois.
        if (path.startsWith("/api/auth/google") || path.startsWith("/api/auth/facebook")
                || path.startsWith("/api/auth/linkedin") || path.startsWith("/api/auth/social-config")) {
            return true;
        }
        // Catálogo é público (qualquer visitante vê os produtos).
        if (path.startsWith("/api/products") && method.equalsIgnoreCase("GET")) {
            return true;
        }
        // O Mercado Pago chama o webhook sem token — ele é público.
        if (path.startsWith("/api/payments/webhook")) {
            return true;
        }
        // Saúde da API e a página de demonstração são públicas.
        if (path.equals("/api/health") || path.equals("/demo.html")
                || path.equals("/") || path.startsWith("/js/")
                || path.startsWith("/h2-console")) {
            return true;
        }
        return false;
    }
}
