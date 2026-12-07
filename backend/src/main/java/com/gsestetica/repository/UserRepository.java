package com.gsestetica.repository;

import com.gsestetica.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * REPOSITÓRIO DE USUÁRIOS
 * ========================
 * O Spring Data JPA cria sozinho o código que fala com o banco:
 * basta declarar o método com o nome certo (findByEmail) que ele
 * entende "procure um usuário com este e-mail".
 */
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    // Acha a conta ligada a um provedor social (ex.: GOOGLE + "sub" do Google).
    Optional<User> findByProviderAndProviderId(String provider, String providerId);
}
