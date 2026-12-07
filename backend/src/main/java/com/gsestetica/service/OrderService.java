package com.gsestetica.service;

import com.gsestetica.dto.Dtos.CheckoutResponse;
import com.gsestetica.dto.Dtos.OrderItemResponse;
import com.gsestetica.dto.Dtos.OrderResponse;
import com.gsestetica.model.CartItem;
import com.gsestetica.model.Order;
import com.gsestetica.model.OrderItem;
import com.gsestetica.model.OrderStatus;
import com.gsestetica.model.User;
import com.gsestetica.repository.OrderRepository;
import com.gsestetica.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * ORDER SERVICE — CHECKOUT, PEDIDOS E PIX
 * ========================================
 *  Checkout: pega o carrinho, copia os itens para um pedido novo
 *            (com preço congelado), aplica o desconto de 10%,
 *            esvazia o carrinho e deixa o pedido PENDENTE.
 *  Pagar:    cria o Pix no Mercado Pago e guarda o QR Code no
 *            pedido. Se o Pix não estiver configurado, devolve
 *            uma mensagem explicando — sem quebrar nada.
 *  Webhook:  quando o Mercado Pago confirma o pagamento, marca
 *            o pedido como PAGO (ver PaymentWebhookController).
 */
@Service
public class OrderService {

    private final OrderRepository orders;
    private final UserRepository users;
    private final CartService cartService;
    private final MercadoPagoService mercadoPago;

    public OrderService(OrderRepository orders, UserRepository users,
                        CartService cartService, MercadoPagoService mercadoPago) {
        this.orders = orders;
        this.users = users;
        this.cartService = cartService;
        this.mercadoPago = mercadoPago;
    }

    /** Cria o pedido a partir do carrinho (o checkout). */
    @Transactional
    public CheckoutResponse checkout(Long userId) {
        User user = findUser(userId);
        List<CartItem> cart = cartService.listItems(userId);
        if (cart.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seu carrinho está vazio.");
        }

        // Reaproveita o cálculo do carrinho (subtotal/desconto/total).
        var totals = cartService.toResponse(cart);

        Order order = new Order();
        order.setUser(user);
        order.setStatus(OrderStatus.PENDENTE);
        order.setSubtotal(totals.subtotal());
        order.setDiscount(totals.discount());
        order.setTotal(totals.total());

        // Copia cada item do carrinho para dentro do pedido.
        for (CartItem item : cart) {
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setProduct(item.getProduct());
            oi.setProductName(item.getProduct().getName());
            oi.setPrice(item.getProduct().getPrice());
            oi.setQuantity(item.getQuantity());
            order.getItems().add(oi);
        }
        orders.save(order);
        cartService.clear(userId); // carrinho esvaziado: virou pedido.

        String message = mercadoPago.isConfigured()
                ? "Pedido criado! Gere o Pix para pagar."
                : mercadoPago.notConfiguredMessage();
        return new CheckoutResponse(toResponse(order), message);
    }

    /** Lista os pedidos do usuário (mais recentes primeiro). */
    @Transactional(readOnly = true)
    public List<OrderResponse> listMine(Long userId) {
        return orders.findByUserOrderByCreatedAtDesc(findUser(userId))
                .stream().map(this::toResponse).toList();
    }

    /** Detalhe de um pedido (só o dono pode ver). */
    @Transactional(readOnly = true)
    public OrderResponse getMine(Long userId, Long orderId) {
        return toResponse(findMine(userId, orderId));
    }

    /** Gera (ou regera) o Pix de um pedido PENDENTE. */
    @Transactional
    public OrderResponse pay(Long userId, Long orderId) {
        Order order = findMine(userId, orderId);
        if (order.getStatus() != OrderStatus.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Só é possível pagar um pedido PENDENTE. Status atual: " + order.getStatus());
        }
        if (!mercadoPago.isConfigured()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mercadoPago.notConfiguredMessage());
        }
        try {
            var pix = mercadoPago.createPixPayment(order, order.getUser().getEmail(), order.getUser().getName());
            order.setPaymentId(pix.paymentId());
            order.setPixQrCodeBase64(pix.qrCodeBase64());
            order.setPixCopyPaste(pix.pixCopyPaste());
            orders.save(order);
            return toResponse(order);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Não consegui criar o pagamento Pix no Mercado Pago: " + e.getMessage());
        }
    }

    /** Cancela um pedido PENDENTE. */
    @Transactional
    public OrderResponse cancel(Long userId, Long orderId) {
        Order order = findMine(userId, orderId);
        if (order.getStatus() != OrderStatus.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Só dá para cancelar um pedido PENDENTE.");
        }
        order.setStatus(OrderStatus.CANCELADO);
        orders.save(order);
        return toResponse(order);
    }

    /** Marca o pedido como PAGO (chamado pelo webhook do Mercado Pago). */
    @Transactional
    public void markAsPaid(String paymentId) {
        orders.findByPaymentId(paymentId).ifPresent(order -> {
            if (order.getStatus() == OrderStatus.PENDENTE) {
                order.setStatus(OrderStatus.PAGO);
                orders.save(order);
            }
        });
    }

    // --- Apoio ---

    private User findUser(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
    }

    // Busca o pedido e confere se ele é do usuário logado.
    private Order findMine(Long userId, Long orderId) {
        Order order = orders.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
        if (!order.getUser().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Este pedido não é seu.");
        }
        return order;
    }

    /** Converte a entidade Order para a resposta JSON (sem expor o User). */
    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(oi -> new OrderItemResponse(
                        oi.getProductName(),
                        oi.getPrice(),
                        oi.getQuantity(),
                        oi.getPrice().multiply(BigDecimal.valueOf(oi.getQuantity()))
                                .setScale(2, RoundingMode.HALF_UP)))
                .toList();
        return new OrderResponse(
                order.getId(), order.getStatus(),
                order.getSubtotal(), order.getDiscount(), order.getTotal(),
                items, order.getCreatedAt().toString(),
                order.getPixQrCodeBase64(), order.getPixCopyPaste());
    }
}
