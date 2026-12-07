package com.gsestetica.repository;

import com.gsestetica.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    /** Vitrine: só os produtos ativos, em ordem alfabética. */
    List<Product> findByActiveTrueOrderByNameAsc();
}
