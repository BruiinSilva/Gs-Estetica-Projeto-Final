package com.gsestetica.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT — O "CRACHÁ" DE LOGIN
 * =========================
 * Depois que o usuário faz login com e-mail e senha, a API devolve
 * um TOKEN (um texto longo e assinado). O navegador guarda esse
 * token e o manda em toda requisição seguinte, no cabeçalho:
 *
 *     Authorization: Bearer <token>
 *
 * O token carrega o e-mail do usuário e tem prazo de validade.
 * Como ele é assinado com um segredo que só o servidor conhece,
 * ninguém consegue falsificar um token. Se o token for inválido
 * ou vencido, a API responde 401 (não autorizado).
 */
@Service
public class JwtService {

    // Segredo lido do application.properties (ou da variável JWT_SECRET).
    @Value("${app.jwt.secret}")
    private String secret;

    // Validade em horas (padrão: 168h = 7 dias).
    @Value("${app.jwt.expiration-hours:168}")
    private long expirationHours;

    /** Gera um token novo para o usuário que acabou de logar. */
    public String generateToken(String email, Long userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationHours * 3_600_000L);
        return Jwts.builder()
                .subject(email)              // "de quem é este crachá"
                .claim("userId", userId)     // dado extra dentro do token
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getKey())          // assina com o segredo
                .compact();
    }

    /** Lê o e-mail guardado dentro de um token válido. */
    public String extractEmail(String token) {
        return parse(token).getSubject();
    }

    /** Lê o id do usuário guardado dentro de um token válido. */
    public Long extractUserId(String token) {
        Object id = parse(token).get("userId");
        return id instanceof Number number ? number.longValue() : null;
    }

    /** Confere se o token é válido (assinatura certa e dentro do prazo). */
    public boolean isValid(String token) {
        try {
            Claims claims = parse(token);
            return claims.getExpiration().after(new Date());
        } catch (Exception e) {
            return false; // assinatura errada, token quebrado ou vencido
        }
    }

    // Abre o token e devolve o conteúdo dele (ou explode se for falso).
    private Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Transforma o segredo (texto) na chave usada para assinar.
    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
