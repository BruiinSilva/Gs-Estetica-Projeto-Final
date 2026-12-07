package com.gsestetica.repository;

import com.gsestetica.model.CartItem;
import com.gsestetica.model.Product;
import com.gsestetica.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    /** Todo o carrinho de um usuário. */
    List<CartItem> findByUser(User user);

    /** Acha o item de um produto que já está no carrinho (para somar a quantidade). */
    Optional<CartItem> findByUserAndProduct(User user, Product product);

    /**
     * Esvazia o carrinho (usado depois do checkout).
     * O @Modifying avisa o Spring que este método APAGA dados
     * (sem ele, o Spring reclama na hora de rodar).
     */
    @Modifying
    void deleteByUser(User user);
}
