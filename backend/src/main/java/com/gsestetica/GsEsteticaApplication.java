package com.gsestetica;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * GS ESTÉTICA — BACKEND EM JAVA
 * ==============================
 * Esta é a porta de entrada da API. Quando você roda
 * "mvn spring-boot:run", é o método main() abaixo que liga o
 * servidor na porta 8080.
 *
 * O que esta API faz (tudo explicado nos controllers e services):
 *  1. Contas: cadastro e login com senha criptografada + token JWT.
 *  2. Catálogo: lista de massagens e pacotes do site.
 *  3. Carrinho: salvo no banco, por usuário logado.
 *  4. Pedidos: checkout com o desconto de 10% do site.
 *  5. Pagamento: Pix via Mercado Pago (quando o token existe).
 *
 * Demonstração (sem hospedar nada): depois de rodar, abra
 * http://localhost:8080/demo.html
 */
@SpringBootApplication
public class GsEsteticaApplication {

    public static void main(String[] args) {
        SpringApplication.run(GsEsteticaApplication.class, args);
    }
}
