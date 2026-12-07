package com.gsestetica.repository;

import com.gsestetica.model.Order;
import com.gsestetica.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    /** Pedidos de um usuário, do mais recente para o mais antigo. */
    List<Order> findByUserOrderByCreatedAtDesc(User user);

    /** O webhook usa isto para achar o pedido pelo pagamento do Mercado Pago. */
    Optional<Order> findByPaymentId(String paymentId);
}
