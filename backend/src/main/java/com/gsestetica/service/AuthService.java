package com.gsestetica.service;

import com.gsestetica.dto.Dtos.AuthResponse;
import com.gsestetica.dto.Dtos.LoginRequest;
import com.gsestetica.dto.Dtos.RegisterRequest;
import com.gsestetica.dto.Dtos.UserResponse;
import com.gsestetica.model.User;
import com.gsestetica.repository.UserRepository;
import com.gsestetica.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

/**
 * AUTH SERVICE — CADASTRO, LOGIN E "QUEM SOU EU"
 * ===============================================
 *  Cadastro: confere se o e-mail já existe, transforma a senha
 *            em hash com BCrypt, salva e já devolve o token
 *            (o usuário sai do cadastro direto logado).
 *  Login:    busca o e-mail, compara a senha com o hash guardado
 *            e, se bater, devolve o token JWT.
 *  Erro de login: devolvemos sempre a mesma mensagem genérica
 *  ("E-mail ou senha inválidos") — de propósito, para não revelar
 *  se o e-mail existe ou não.
 */
@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /** Cadastra um usuário novo e já devolve o token de login. */
    public AuthResponse register(RegisterRequest req) {
        if (users.existsByEmail(req.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado. Tente fazer login.");
        }
        User user = new User();
        user.setName(req.name());
        user.setEmail(req.email());
        // Aqui a senha vira hash: o texto original nunca é guardado.
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        users.save(user);
        return toAuthResponse(user);
    }

    /** Valida e-mail + senha e devolve o token de login. */
    public AuthResponse login(LoginRequest req) {
        User user = users.findByEmail(req.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos."));
        // matches(): compara a senha digitada com o hash guardado.
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos.");
        }
        return toAuthResponse(user);
    }

    /** Busca o usuário pelo id que veio dentro do token. */
    public UserResponse me(Long userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }

    /**
     * LOGIN SOCIAL — entra (ou cria a conta) com Google/Facebook/LinkedIn.
     * ======================================================================
     * O SocialAuthService já conferiu o token direto com o provedor
     * antes de chamar aqui — então o e-mail e o nome já são confiáveis.
     *
     *  - Se já existe conta com este e-mail (criada com senha ou por
     *    outro provedor), a pessoa entra nela. Se a conta ainda não
     *    estava ligada a este provedor, ligamos agora.
     *  - Se não existe, criamos a conta com o nome e o e-mail do
     *    provedor. A senha fica um hash aleatório que ninguém
     *    conhece: essa conta só entra pelo provedor, nunca por senha.
     */
    public AuthResponse loginSocial(String provider, String providerId, String email, String name) {
        Optional<User> byProvider = users.findByProviderAndProviderId(provider, providerId);
        if (byProvider.isPresent()) {
            return toAuthResponse(byProvider.get());
        }
        Optional<User> byEmail = users.findByEmail(email);
        if (byEmail.isPresent()) {
            User user = byEmail.get();
            if (user.getProviderId() == null) {
                user.setProvider(provider);
                user.setProviderId(providerId);
                users.save(user);
            }
            return toAuthResponse(user);
        }
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setProvider(provider);
        user.setProviderId(providerId);
        // Hash aleatório: a conta social não tem senha utilizável.
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        users.save(user);
        return toAuthResponse(user);
    }

    // Monta a resposta padrão: token + dados do usuário (sem senha).
    private AuthResponse toAuthResponse(User user) {
        String token = jwtService.generateToken(user.getEmail(), user.getId());
        return new AuthResponse(token, new UserResponse(user.getId(), user.getName(), user.getEmail()));
    }
}
