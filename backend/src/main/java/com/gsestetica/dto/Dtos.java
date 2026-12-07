package com.gsestetica.dto;

import com.gsestetica.model.OrderStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTOs — OS "FORMULÁRIOS" QUE VIAJAM ENTRE SITE E API
 * =====================================================
 * DTO = Data Transfer Object. São as caixinhas que entram e saem
 * nos endpoints. As anotações @NotBlank, @Email e @Size fazem a
 * API recusar sozinha dados inválidos (ex.: e-mail sem @).
 *
 * Por que não mandar a entidade User direto? Porque a entidade
 * tem o hash da senha — e a gente nunca devolve isso ao navegador.
 */
public class Dtos {

    // ---------- Entrada: cadastro ----------
    public record RegisterRequest(
            @NotBlank(message = "Informe o nome") String name,
            @NotBlank(message = "Informe o e-mail") @Email(message = "E-mail inválido") String email,
            @NotBlank(message = "Informe a senha") @Size(min = 6, message = "A senha precisa de ao menos 6 caracteres") String password
    ) {}

    // ---------- Entrada: login ----------
    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    // ---------- Entrada: login social (Google / Facebook) ----------
    // O "token" aqui é o que o provedor devolve no navegador:
    // no Google, o ID token; no Facebook, o token de acesso.
    // O backend confere esse token direto com o provedor antes
    // de deixar entrar — nunca confia só no que o navegador diz.
    public record SocialTokenRequest(
            @NotBlank(message = "Faltou o token do provedor") String token
    ) {}

    // ---------- Saída: usuário logado (sem senha!) ----------
    public record UserResponse(Long id, String name, String email) {}

    // ---------- Saída: resposta do login/cadastro (token + quem é) ----------
    public record AuthResponse(String token, UserResponse user) {}

    // ---------- Entrada: adicionar ao carrinho ----------
    public record CartAddRequest(
            Long productId,
            @Min(value = 1, message = "A quantidade mínima é 1") int quantity
    ) {}

    // ---------- Entrada: mudar a quantidade de um item ----------
    public record CartUpdateRequest(
            @Min(value = 0, message = "A quantidade não pode ser negativa") int quantity
    ) {}

    // ---------- Saída: um item do carrinho ----------
    public record CartItemResponse(
            Long itemId, Long productId, String productName,
            BigDecimal price, int quantity, BigDecimal lineTotal
    ) {}

    // ---------- Saída: o carrinho inteiro (com o desconto de 10%) ----------
    public record CartResponse(
            List<CartItemResponse> items,
            BigDecimal subtotal, BigDecimal discount, BigDecimal total
    ) {}

    // ---------- Saída: um item dentro de um pedido ----------
    public record OrderItemResponse(
            String productName, BigDecimal price, int quantity, BigDecimal lineTotal
    ) {}

    // ---------- Saída: um pedido ----------
    public record OrderResponse(
            Long id, OrderStatus status,
            BigDecimal subtotal, BigDecimal discount, BigDecimal total,
            List<OrderItemResponse> items, String createdAt,
            // Pix (só vem preenchido depois de criar o pagamento):
            String pixQrCodeBase64, String pixCopyPaste
    ) {}

    // ---------- Saída: resposta do checkout ----------
    public record CheckoutResponse(
            OrderResponse order,
            // Aviso em português quando o Pix não está configurado:
            String paymentMessage
    ) {}
}
