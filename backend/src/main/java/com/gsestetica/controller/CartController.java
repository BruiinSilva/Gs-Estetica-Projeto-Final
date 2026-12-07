package com.gsestetica.controller;

import com.gsestetica.dto.Dtos.CartAddRequest;
import com.gsestetica.dto.Dtos.CartResponse;
import com.gsestetica.dto.Dtos.CartUpdateRequest;
import com.gsestetica.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * CART CONTROLLER — O CARRINHO (precisa estar logado)
 * ====================================================
 *  GET    /api/cart              -> ver o carrinho.
 *  POST   /api/cart              -> adicionar produto {productId, quantity}.
 *  PUT    /api/cart/{itemId}     -> mudar a quantidade {quantity} (0 remove).
 *  DELETE /api/cart/{itemId}     -> tirar um item.
 *  DELETE /api/cart              -> esvaziar o carrinho.
 *
 * O id do usuário vem do token (o filtro já anotou na requisição),
 * então ninguém consegue ver ou mexer no carrinho de outra pessoa.
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartResponse get(HttpServletRequest request) {
        return cartService.getCart(userId(request));
    }

    @PostMapping
    public CartResponse add(@Valid @RequestBody CartAddRequest req, HttpServletRequest request) {
        return cartService.add(userId(request), req.productId(), req.quantity());
    }

    @PutMapping("/{itemId}")
    public CartResponse update(@PathVariable Long itemId,
                               @Valid @RequestBody CartUpdateRequest req,
                               HttpServletRequest request) {
        return cartService.updateQuantity(userId(request), itemId, req.quantity());
    }

    @DeleteMapping("/{itemId}")
    public CartResponse remove(@PathVariable Long itemId, HttpServletRequest request) {
        return cartService.remove(userId(request), itemId);
    }

    @DeleteMapping
    public CartResponse clear(HttpServletRequest request) {
        cartService.clear(userId(request));
        return cartService.getCart(userId(request));
    }

    // Lê o id que o filtro JwtAuthFilter anotou na requisição.
    private Long userId(HttpServletRequest request) {
        return (Long) request.getAttribute("authUserId");
    }
}
