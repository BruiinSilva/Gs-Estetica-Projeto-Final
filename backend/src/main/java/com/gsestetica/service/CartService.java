package com.gsestetica.service;

import com.gsestetica.dto.Dtos.CartItemResponse;
import com.gsestetica.dto.Dtos.CartResponse;
import com.gsestetica.model.CartItem;
import com.gsestetica.model.Product;
import com.gsestetica.model.User;
import com.gsestetica.repository.CartItemRepository;
import com.gsestetica.repository.ProductRepository;
import com.gsestetica.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * CART SERVICE — O CARRINHO SALVO NO BANCO
 * =========================================
 * O carrinho do site antigo vivia só na memória do navegador e
 * sumia ao recarregar a página. Aqui cada item é uma linha na
 * tabela cart_items, ligada ao usuário logado.
 *
 * Regra de desconto do site (igual ao app.js original):
 * desconto de 10% sobre o subtotal. Ex.: subtotal R$ 249 -> R$ 24,90 off.
 */
@Service
public class CartService {

    // 10% de desconto — a mesma regra do JavaScript original.
    private static final BigDecimal DISCOUNT_RATE = new BigDecimal("0.10");

    private final CartItemRepository cartItems;
    private final ProductRepository products;
    private final UserRepository users;

    public CartService(CartItemRepository cartItems, ProductRepository products, UserRepository users) {
        this.cartItems = cartItems;
        this.products = products;
        this.users = users;
    }

    /** Mostra o carrinho com subtotal, desconto e total. */
    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {
        User user = findUser(userId);
        return toResponse(cartItems.findByUser(user));
    }

    /** Adiciona um produto (se já estiver no carrinho, soma a quantidade). */
    @Transactional
    public CartResponse add(Long userId, Long productId, int quantity) {
        User user = findUser(userId);
        Product product = products.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado."));
        if (!product.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este produto não está mais à venda.");
        }
        CartItem item = cartItems.findByUserAndProduct(user, product)
                .orElseGet(() -> {
                    CartItem novo = new CartItem();
                    novo.setUser(user);
                    novo.setProduct(product);
                    novo.setQuantity(0);
                    return novo;
                });
        item.setQuantity(item.getQuantity() + quantity);
        cartItems.save(item);
        return toResponse(cartItems.findByUser(user));
    }

    /** Muda a quantidade de um item (0 = tira do carrinho). */
    @Transactional
    public CartResponse updateQuantity(Long userId, Long itemId, int quantity) {
        CartItem item = findItemOfUser(userId, itemId);
        if (quantity <= 0) {
            cartItems.delete(item);
        } else {
            item.setQuantity(quantity);
            cartItems.save(item);
        }
        return toResponse(cartItems.findByUser(item.getUser()));
    }

    /** Remove um item do carrinho. */
    @Transactional
    public CartResponse remove(Long userId, Long itemId) {
        CartItem item = findItemOfUser(userId, itemId);
        cartItems.delete(item);
        return toResponse(cartItems.findByUser(item.getUser()));
    }

    /** Esvazia o carrinho (usado depois que o pedido é criado). */
    @Transactional
    public void clear(Long userId) {
        cartItems.deleteByUser(findUser(userId));
    }

    // --- Métodos de apoio (usados também pelo OrderService) ---

    /** Itens do carrinho, já com produto carregado. */
    @Transactional(readOnly = true)
    public List<CartItem> listItems(Long userId) {
        return cartItems.findByUser(findUser(userId));
    }

    /** Calcula os valores do carrinho (reaproveita a regra do site). */
    public CartResponse toResponse(List<CartItem> items) {
        List<CartItemResponse> lines = items.stream().map(item -> {
            BigDecimal lineTotal = item.getProduct().getPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()));
            return new CartItemResponse(
                    item.getId(),
                    item.getProduct().getId(),
                    item.getProduct().getName(),
                    item.getProduct().getPrice(),
                    item.getQuantity(),
                    lineTotal.setScale(2, RoundingMode.HALF_UP));
        }).toList();

        BigDecimal subtotal = lines.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = subtotal.multiply(DISCOUNT_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        return new CartResponse(lines, subtotal, discount, total);
    }

    private User findUser(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
    }

    // Garante que o item pertence ao usuário logado (não dá para
    // mexer no carrinho de outra pessoa adivinhando o id).
    private CartItem findItemOfUser(Long userId, Long itemId) {
        CartItem item = cartItems.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item não encontrado no carrinho."));
        if (!item.getUser().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Este item não pertence ao seu carrinho.");
        }
        return item;
    }
}
