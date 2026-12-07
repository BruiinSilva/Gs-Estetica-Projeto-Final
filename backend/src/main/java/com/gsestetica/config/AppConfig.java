package com.gsestetica.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CONFIGURAÇÕES GERAIS DA API
 * ===========================
 * Aqui ficam dois ajustes importantes:
 *  1. O codificador de senhas (BCrypt): nunca guardamos a senha
 *     como ela é; guardamos um "hash" — um texto embaralhado que
 *     não dá para reverter. Na hora do login, comparamos o hash.
 *  2. O CORS: uma trava de segurança do navegador. Sem ela, o
 *     site publicado no GitHub Pages não conseguiria chamar esta
 *     API. Só liberamos as origens do próprio site e do teste local.
 */
@Configuration
public class AppConfig {

    // Lista de origens liberadas, lida do application.properties.
    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    /** Codificador de senhas usado no cadastro e no login. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Cliente HTTP usado pelo login social para conferir os tokens
     * direto com Google, Facebook e LinkedIn (servidor com servidor).
     */
    @Bean
    public org.springframework.web.client.RestTemplate restTemplate() {
        return new org.springframework.web.client.RestTemplate();
    }

    /** Libera o acesso à API só para as origens do site. */
    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins(allowedOrigins.split(","))
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(false);
            }
        };
    }
}
