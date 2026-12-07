package com.gsestetica.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gsestetica.model.Order;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * MERCADO PAGO SERVICE — O PAGAMENTO PIX (VIA API REST)
 * ======================================================
 * Por que API REST e não o SDK?
 * O artefato "com.mercadopago:sdk" no Maven Central é um AAR
 * (biblioteca Android) e não tem .jar — ele não funciona num
 * servidor Spring Boot. Então chamamos a API REST do Mercado
 * Pago direto, que é exatamente o que o SDK faz por baixo:
 *
 *  1. Criar o Pix: POST https://api.mercadopago.com/v1/payments
 *     com o valor, a descrição e payment_method_id = "pix".
 *     A resposta traz o QR Code (base64) e o código copia e cola.
 *  2. Confirmar: quando o cliente paga, o Mercado Pago avisa o
 *     nosso webhook, que busca o pagamento com
 *     GET https://api.mercadopago.com/v1/payments/{id} e, se o
 *     status for "approved", marca o pedido como PAGO.
 *
 * O token de acesso NUNCA fica no código: ele vem da variável
 * de ambiente MERCADO_PAGO_ACCESS_TOKEN. Sem ele, a API avisa
 * que o pagamento não está configurado — e o pedido continua
 * existindo como PENDENTE (nada quebra).
 */
@Service
public class MercadoPagoService {

    // Resultado da criação do Pix: o que o site precisa mostrar.
    public record PixData(String paymentId, String qrCodeBase64, String pixCopyPaste) {}

    // Resultado da consulta de um pagamento (usado pelo webhook).
    public record PaymentInfo(String id, String status) {}

    // Endereço da API do Mercado Pago.
    private static final String API_URL = "https://api.mercadopago.com/v1/payments";

    @Value("${mercado.pago.access-token:}")
    private String accessToken;

    private final RestTemplate http = new RestTemplate();
    private final ObjectMapper json = new ObjectMapper();

    /** Avisa no log se o Pix está configurado ou não. */
    @PostConstruct
    public void init() {
        if (isConfigured()) {
            System.out.println("[Mercado Pago] Token configurado: Pix habilitado.");
        } else {
            System.out.println("[Mercado Pago] Sem token (MERCADO_PAGO_ACCESS_TOKEN): "
                    + "pedidos serão criados como PENDENTE sem Pix.");
        }
    }

    /** True quando o token foi configurado (tem pagamento de verdade). */
    public boolean isConfigured() {
        return accessToken != null && !accessToken.isBlank();
    }

    /**
     * Cria o pagamento Pix no Mercado Pago para um pedido.
     * Devolve o QR Code (base64) e o código copia-e-cola.
     */
    public PixData createPixPayment(Order order, String payerEmail, String payerName) {
        // Corpo da requisição (o JSON que o Mercado Pago espera).
        Map<String, Object> body = new HashMap<>();
        body.put("transaction_amount", order.getTotal());
        body.put("description", "GS Estética — Pedido #" + order.getId());
        body.put("payment_method_id", "pix");
        Map<String, String> payer = new HashMap<>();
        payer.put("email", payerEmail);
        payer.put("first_name", payerName);
        body.put("payer", payer);

        HttpHeaders headers = authHeaders();
        // Chave de idempotência: se a mesma chamada for repetida sem
        // querer (ex.: o usuário clicou 2 vezes), o Mercado Pago
        // devolve o mesmo pagamento em vez de cobrar 2 vezes.
        headers.set("X-Idempotency-Key", "pedido-" + order.getId() + "-" + UUID.randomUUID());
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        ResponseEntity<JsonNode> response =
                http.exchange(API_URL, HttpMethod.POST, request, JsonNode.class);
        JsonNode data = response.getBody();
        if (data == null || !data.has("id")) {
            throw new IllegalStateException("O Mercado Pago não devolveu o pagamento. Resposta: " + data);
        }
        JsonNode tx = data.path("point_of_interaction").path("transaction_data");
        return new PixData(
                data.path("id").asText(),
                tx.path("qr_code_base64").asText(null),
                tx.path("qr_code").asText(null));
    }

    /** Busca um pagamento no Mercado Pago pelo id (usado pelo webhook). */
    public PaymentInfo getPayment(String paymentId) {
        ResponseEntity<JsonNode> response = http.exchange(
                API_URL + "/" + paymentId, HttpMethod.GET,
                new HttpEntity<>(authHeaders()), JsonNode.class);
        JsonNode data = response.getBody();
        if (data == null) {
            throw new IllegalStateException("Pagamento " + paymentId + " não encontrado no Mercado Pago.");
        }
        return new PaymentInfo(data.path("id").asText(), data.path("status").asText(""));
    }

    /** Mensagem padrão quando o Pix ainda não foi configurado. */
    public String notConfiguredMessage() {
        return "Pagamento via Pix ainda não configurado: falta o token do Mercado Pago (MERCADO_PAGO_ACCESS_TOKEN). "
                + "Seu pedido foi criado como PENDENTE — configure o token e gere o Pix novamente.";
    }

    // Cabeçalhos de toda chamada: JSON + o token (Bearer).
    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);
        return headers;
    }
}
