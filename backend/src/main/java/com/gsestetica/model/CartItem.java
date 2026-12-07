package com.gsestetica.model;

import jakarta.persistence.*;

/**
 * ITEM DO CARRINHO — UM PRODUTO NA SACOLA DE UM USUÁRIO
 * ======================================================
 * Diferente do site antigo, que guardava o carrinho só na
 * memória do navegador (e perdia tudo ao recarregar a página),
 * aqui o carrinho fica salvo no BANCO, ligado ao usuário.
 * Assim o cliente pode fechar a página e o carrinho continua lá.
 */
@Entity
@Table(name = "cart_items",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "product_id"}))
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // De quem é este carrinho.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Qual produto está na sacola.
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    // Quantidade (ex.: 2 massagens iguais).
    @Column(nullable = false)
    private int quantity;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
