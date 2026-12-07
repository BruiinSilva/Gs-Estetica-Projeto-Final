package com.gsestetica.controller;

import com.gsestetica.model.Product;
import com.gsestetica.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * PRODUCT CONTROLLER — O CATÁLOGO (público, sem login)
 * =====================================================
 *  GET /api/products     -> lista massagens e pacotes à venda.
 *  GET /api/products/{id} -> detalhe de um produto.
 * Qualquer visitante vê o catálogo; só quem está logado compra.
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductRepository products;

    public ProductController(ProductRepository products) {
        this.products = products;
    }

    @GetMapping
    public List<Product> list() {
        return products.findByActiveTrueOrderByNameAsc();
    }

    @GetMapping("/{id}")
    public Product get(@PathVariable Long id) {
        return products.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado."));
    }
}
