package com.gsestetica.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * USUÁRIO — UMA CONTA DO SITE
 * ============================
 * Cada linha desta tabela é uma pessoa cadastrada.
 * A senha NUNCA é guardada como texto: guardamos só o hash
 * (resultado do BCrypt). Nem quem olha o banco vê a senha.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Nome que aparece no "Olá, <nome>" do site.
    @Column(nullable = false)
    private String name;

    // E-mail é o login: não pode repetir (unique = true).
    @Column(nullable = false, unique = true)
    private String email;

    // Hash da senha (BCrypt). Nunca a senha original.
    // Contas criadas pelo login social não têm senha: guardamos um
    // hash aleatório que ninguém conhece, só para a coluna (que é
    // obrigatória) não ficar vazia.
    @Column(nullable = false)
    private String passwordHash;

    // De onde veio a conta: EMAIL (cadastro normal), GOOGLE,
    // FACEBOOK ou LINKEDIN. As colunas são opcionais (nullable):
    // as contas antigas, criadas antes do login social, ficam com
    // null aqui — e null significa EMAIL. Isso é de propósito,
    // para o banco antigo aceitar as colunas novas sem quebrar.
    @Column
    private String provider;

    // O id da pessoa no provedor (ex.: o "sub" do Google).
    // Só existe para contas sociais.
    @Column
    private String providerId;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // --- Getters e setters (o Java exige para o JPA ler os campos) ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getProviderId() { return providerId; }
    public void setProviderId(String providerId) { this.providerId = providerId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
