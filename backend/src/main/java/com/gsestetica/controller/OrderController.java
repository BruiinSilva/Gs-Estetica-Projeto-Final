package com.gsestetica.controller;

import com.gsestetica.dto.Dtos.CheckoutResponse;
import com.gsestetica.dto.Dtos.OrderResponse;
import com.gsestetica.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ORDER CONTROLLER — PEDIDOS E CHECKOUT (precisa estar logado)
 * =============================================================
 *  POST /api/orders/checkout      -> transforma o carrinho em pedido.
 *  GET  /api/orders               -> meus pedidos.
 *  GET  /api/orders/{id}          -> detalhe de um pedido meu.
 *  POST /api/orders/{id}/pay      -> gera o Pix (QR Code + copia e cola).
 *  POST /api/orders/{id}/cancel   -> cancela um pedido PENDENTE.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/checkout")
    public CheckoutResponse checkout(HttpServletRequest request) {
        return orderService.checkout(userId(request));
    }

    @GetMapping
    public List<OrderResponse> list(HttpServletRequest request) {
        return orderService.listMine(userId(request));
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id, HttpServletRequest request) {
        return orderService.getMine(userId(request), id);
    }

    @PostMapping("/{id}/pay")
    public OrderResponse pay(@PathVariable Long id, HttpServletRequest request) {
        return orderService.pay(userId(request), id);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id, HttpServletRequest request) {
        return orderService.cancel(userId(request), id);
    }

    private Long userId(HttpServletRequest request) {
        return (Long) request.getAttribute("authUserId");
    }
}
