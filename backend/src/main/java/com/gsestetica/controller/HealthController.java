package com.gsestetica.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * HEALTH CHECK — "A API ESTÁ NO AR?"
 * ====================================
 * GET /api/health -> responde {"status":"ok"}.
 * Serve para testar rapidinho se o servidor ligou, e para o
 * Render saber que a aplicação está viva depois de hospedar.
 */
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "app", "GS Estética API");
    }
}
