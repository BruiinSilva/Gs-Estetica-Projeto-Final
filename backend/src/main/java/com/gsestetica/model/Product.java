package com.gsestetica.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * PRODUTO — UM SERVIÇO À VENDA NO SITE
 * ======================================
 * Massagens e pacotes (Day Ayer, Day Romântico, Day Thai...).
 * Os produtos já vêm cadastrados quando o servidor liga
 * (veja a classe DataSeeder). O preço usa BigDecimal — nunca
 * use double/float para dinheiro, porque eles arredondam errado.
 */
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    // Texto que aparece no cartão do produto (descrição curta).
    @Column(length = 2000)
    private String description;

    // Preço em reais. Ex.: 249.00
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    // Duração em minutos (25, 50, 80, 110...) — pode ser nula.
    private Integer durationMinutes;

    // "MASSAGEM" ou "PACOTE" — só para organizar a vitrine.
    private String category;

    // Caminho da imagem, igual ao do site. Ex.: img/massagem/1.jpg
    private String imageUrl;

    // Se false, o produto some da vitrine sem ser apagado.
    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
