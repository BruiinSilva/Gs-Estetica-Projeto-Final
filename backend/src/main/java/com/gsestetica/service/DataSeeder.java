package com.gsestetica.service;

import com.gsestetica.model.Product;
import com.gsestetica.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * DATA SEEDER — CADASTRA OS PRODUTOS QUANDO O SERVIDOR LIGA
 * ==========================================================
 * Na primeira vez que a API sobe, a tabela de produtos está
 * vazia — então este componente cadastra os serviços reais do
 * site (os mesmos do js/app.js e da página inicial):
 *  - 8 massagens (preços de R$ 99 a R$ 349)
 *  - 3 pacotes Day (R$ 590, R$ 649 e R$ 769)
 * Nas próximas vezes ele não duplica nada: só cadastra se a
 * tabela estiver vazia.
 *
 * Obs.: no app.js original havia dois produtos com o mesmo id 7
 * (um erro do projeto antigo). Aqui cada produto tem seu próprio id.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final ProductRepository products;

    public DataSeeder(ProductRepository products) {
        this.products = products;
    }

    @Override
    public void run(String... args) {
        if (products.count() > 0) {
            return; // já tem produtos: não cadastra de novo.
        }
        List<Product> catalog = List.of(
                massagem("Massagem Express Localizada (Costas, Pés, Pernas ou Cabeça — 1 região à escolha)",
                        "Relaxamento e alívio instantâneo na região onde você sente mais tensão. Dura só 25 minutos.",
                        "99.00", 25, "img/massagem/1.jpg"),
                massagem("Massagem Profunda – Deep Tissue Massage",
                        "Alivia o stress e as dores musculares e promove a boa saúde e o bem-estar.",
                        "249.00", 50, "img/massagem/3.png"),
                massagem("Massagem a 4 Mãos",
                        "Dois massoterapeutas ao mesmo tempo, um de cada lado do corpo, para relaxamento em dobro.",
                        "349.00", 50, "img/massagem/4.png"),
                massagem("Massagem Abhyanga",
                        "Massagem relaxante e terapêutica que trabalha o corpo nos quatro níveis: psíquico, energético, fisiológico e estrutural.",
                        "249.00", 50, "img/massagem/5.png"),
                massagem("Massagem c/ Pedras Quentes",
                        "Pedras aquecidas a 42 °C colocadas sobre os músculos, com manobras e óleos específicos para o bem-estar.",
                        "249.00", 50, "img/massagem/4(1).png"),
                massagem("Massagem para Gestantes",
                        "Movimentos suaves e drenantes que estimulam a circulação e aliviam as tensões da gravidez.",
                        "249.99", 50, "img/massagem/6.png"),
                massagem("Reflexologia Tailandesa",
                        "Massagem e tratamento energético pelos pés e pernas, que restaura o fluxo de energia vital do corpo.",
                        "198.00", 50, "img/massagem/7.png"),
                massagem("Massagem Ayurvédica Terapêutica (no tatame)",
                        "Baseada na Medicina Ayurveda: alongamentos e manobras com óleo vegetal 100% puro, na maca ou no tatame.",
                        "249.00", 50, "img/massagem/8.jpg"),
                pacote("Day Ayer",
                        "Óleo de massagem com aromas exclusivos, massagem ayurvédica, calor e ervas aromáticas. Relaxamento profundo.",
                        "590.00", 150, "img/pacote1.png"),
                pacote("Day Romântico",
                        "Experiência romântica a dois: decoração exclusiva, escalda-pés, massagem com velas aromáticas, banho de imersão, espumante e fondue de chocolate com frutas.",
                        "649.00", 120, "img/pacote2.jpg"),
                pacote("Day Thai",
                        "Esfoliação com gengibre, envolvimento com leite de arroz e jasmim, banho de imersão floral e massagem tradicional tailandesa.",
                        "769.00", 150, "img/pacote3.jpg")
        );
        products.saveAll(catalog);
    }

    private Product massagem(String name, String desc, String price, int minutes, String img) {
        return product(name, desc, price, minutes, img, "MASSAGEM");
    }

    private Product pacote(String name, String desc, String price, int minutes, String img) {
        return product(name, desc, price, minutes, img, "PACOTE");
    }

    private Product product(String name, String desc, String price, int minutes, String img, String category) {
        Product p = new Product();
        p.setName(name);
        p.setDescription(desc);
        p.setPrice(new BigDecimal(price));
        p.setDurationMinutes(minutes);
        p.setImageUrl(img);
        p.setCategory(category);
        p.setActive(true);
        return p;
    }
}
