package com.gsestetica.service;

import com.gsestetica.dto.Dtos.AuthResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * LOGIN SOCIAL — GOOGLE, FACEBOOK E LINKEDIN
 * ============================================
 * A ideia é simples e vale para os três provedores:
 *
 *   1. O navegador faz o login no provedor (botão do Google,
 *      do Facebook, ou o redirecionamento do LinkedIn) e recebe
 *      uma prova de quem a pessoa é (um token ou um "code").
 *   2. O navegador manda essa prova para ESTE serviço.
 *   3. ESTE serviço confere a prova DIRETO com o provedor
 *      (uma chamada de servidor para servidor). Só se o provedor
 *      confirmar é que a pessoa entra na conta.
 *
 * Por que conferir no servidor? Porque qualquer um pode inventar
 * um e-mail no navegador. A prova só vale quando o próprio
 * Google/Facebook/LinkedIn diz "sim, essa pessoa é quem diz ser".
 *
 * SEGREDO: nenhum segredo (client secret) fica no código nem no
 * repositório. Eles chegam por variável de ambiente (no Railway).
 * Os Client IDs são públicos e podem ir no front-end.
 */
@Service
public class SocialAuthService {

    private final AuthService authService;
    private final RestTemplate rest;

    // Google: só o Client ID (público). O ID token já vem assinado.
    @Value("${social.google.client-id:}")
    private String googleClientId;

    // Facebook: o App ID é público; o App Secret é segredo.
    @Value("${social.facebook.app-id:}")
    private String facebookAppId;

    @Value("${social.facebook.app-secret:}")
    private String facebookAppSecret;

    // LinkedIn: Client ID público, Client Secret segredo.
    @Value("${social.linkedin.client-id:}")
    private String linkedinClientId;

    @Value("${social.linkedin.client-secret:}")
    private String linkedinClientSecret;

    // Tem que ser IGUAL ao endereço registrado no app do LinkedIn.
    @Value("${social.linkedin.redirect-uri:}")
    private String linkedinRedirectUri;

    public SocialAuthService(AuthService authService, RestTemplate rest) {
        this.authService = authService;
        this.rest = rest;
    }

    // --- O que o front-end precisa saber (só os IDs públicos) ---
    public String googleClientId() { return googleClientId; }
    public String facebookAppId() { return facebookAppId; }
    public String linkedinClientId() { return linkedinClientId; }
    public String linkedinRedirectUri() { return linkedinRedirectUri; }

    /** True quando o LinkedIn tem tudo o que precisa para funcionar. */
    public boolean linkedinConfigured() {
        return !linkedinClientId.isBlank() && !linkedinClientSecret.isBlank() && !linkedinRedirectUri.isBlank();
    }

    // ============================================================
    // GOOGLE — valida o ID token com o tokeninfo do Google
    // ============================================================
    /** Confere o ID token que o botão "Entrar com o Google" devolveu e entra na conta. */
    public AuthResponse loginWithGoogle(String idToken) {
        if (googleClientId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Login com Google ainda não configurado.");
        }
        Map<String, Object> info = getJson(
                "https://oauth2.googleapis.com/tokeninfo?id_token=" + encode(idToken),
                "Não consegui confirmar o login com o Google. Tente de novo.");
        // "aud" = para qual Client ID esse token foi emitido. Tem que ser o nosso.
        if (!googleClientId.equals(str(info.get("aud")))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Este login do Google não é deste site.");
        }
        // O Google só confirma o e-mail se ele já foi verificado por lá.
        if (!"true".equals(str(info.get("email_verified")))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Confirme o seu e-mail no Google antes de entrar.");
        }
        String email = str(info.get("email"));
        String name = str(info.get("name"));
        String sub = str(info.get("sub")); // id da pessoa no Google
        if (email.isBlank() || sub.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "O Google não devolveu o e-mail da conta.");
        }
        return authService.loginSocial("GOOGLE", sub, email, name.isBlank() ? email : name);
    }

    // ============================================================
    // FACEBOOK — valida o token de acesso com o Graph API
    // ============================================================
    /** Confere o token de acesso que o login do Facebook devolveu e entra na conta. */
    public AuthResponse loginWithFacebook(String accessToken) {
        if (facebookAppId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Login com Facebook ainda não configurado.");
        }
        Map<String, Object> me = getJson(
                "https://graph.facebook.com/me?fields=id,name,email&access_token=" + encode(accessToken),
                "Não consegui confirmar o login com o Facebook. Tente de novo.");
        // Se o segredo do app estiver configurado, confere se o token
        // é mesmo DESTE app (e não de outro aplicativo qualquer).
        if (!facebookAppSecret.isBlank()) {
            Map<String, Object> debug = getJson(
                    "https://graph.facebook.com/debug_token?input_token=" + encode(accessToken)
                            + "&access_token=" + facebookAppId + "%7C" + facebookAppSecret,
                    "Não consegui confirmar o login com o Facebook. Tente de novo.");
            @SuppressWarnings("unchecked")
            Map<String, Object> data = (Map<String, Object>) debug.get("data");
            if (data == null || !Boolean.TRUE.equals(data.get("is_valid"))
                    || !facebookAppId.equals(str(data.get("app_id")))) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Este login do Facebook não é deste site.");
            }
        }
        String id = str(me.get("id"));
        String email = str(me.get("email"));
        String name = str(me.get("name"));
        if (id.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "O Facebook não confirmou o login.");
        }
        if (email.isBlank()) {
            // A pessoa não liberou o e-mail no Facebook. Sem e-mail
            // não dá para criar a conta (o e-mail é o login do site).
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O Facebook não liberou o seu e-mail. Permita o acesso ao e-mail e tente de novo.");
        }
        return authService.loginSocial("FACEBOOK", id, email, name.isBlank() ? email : name);
    }

    // ============================================================
    // LINKEDIN — fluxo com "code" (redirecionamento)
    // ============================================================
    /** Monta o endereço para onde o navegador vai pedir o login do LinkedIn. */
    public String linkedinAuthorizeUrl() {
        if (!linkedinConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Login com LinkedIn ainda não configurado.");
        }
        return UriComponentsBuilder.fromHttpUrl("https://www.linkedin.com/oauth/v2/authorization")
                .queryParam("response_type", "code")
                .queryParam("client_id", linkedinClientId)
                .queryParam("redirect_uri", linkedinRedirectUri)
                .queryParam("scope", "openid profile email")
                // encode(): os valores (ex.: o endereço de volta e os
                // espaços do "scope") vão codificados na URL.
                .build().encode()
                .toUriString();
    }

    /**
     * Troca o "code" que o LinkedIn devolveu na volta (callback) pelo
     * perfil da pessoa e entra na conta.
     */
    public AuthResponse loginWithLinkedInCode(String code) {
        if (!linkedinConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Login com LinkedIn ainda não configurado.");
        }
        // 1) Troca o código por um token de acesso (com o segredo do app).
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("client_id", linkedinClientId);
        form.add("client_secret", linkedinClientSecret);
        form.add("redirect_uri", linkedinRedirectUri);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        Map<String, Object> token;
        try {
            token = rest.postForObject("https://www.linkedin.com/oauth/v2/accessToken",
                    new HttpEntity<>(form, headers), Map.class);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Não consegui confirmar o login com o LinkedIn. Tente de novo.");
        }
        String accessToken = str(token == null ? null : token.get("access_token"));
        if (accessToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "O LinkedIn não devolveu o acesso.");
        }
        // 2) Com o token, busca quem é a pessoa (OpenID Connect).
        HttpHeaders auth = new HttpHeaders();
        auth.setBearerAuth(accessToken);
        Map<String, Object> me;
        try {
            me = rest.exchange("https://api.linkedin.com/v2/userinfo",
                    HttpMethod.GET, new HttpEntity<>(auth), Map.class).getBody();
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Não consegui confirmar o login com o LinkedIn. Tente de novo.");
        }
        String sub = str(me == null ? null : me.get("sub"));
        String email = str(me == null ? null : me.get("email"));
        String name = str(me == null ? null : me.get("name"));
        if (sub.isBlank() || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O LinkedIn não liberou o seu e-mail. Permita o acesso ao e-mail e tente de novo.");
        }
        return authService.loginSocial("LINKEDIN", sub, email, name.isBlank() ? email : name);
    }

    // --- Ajudantes (para o código acima ficar legível) ---

    /** Busca um JSON numa URL (GET) e devolve como mapa. Se falhar, joga o erro informado. */
    @SuppressWarnings("unchecked")
    private Map<String, Object> getJson(String url, String erroMensagem) {
        try {
            Map<String, Object> body = rest.getForObject(url, Map.class);
            if (body == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, erroMensagem);
            }
            return body;
        } catch (ResponseStatusException e) {
            throw e;
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, erroMensagem);
        }
    }

    /** Transforma null em "" e qualquer valor em texto, sem estourar erro. */
    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    /** Codifica um valor para colocar dentro de uma URL. */
    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
