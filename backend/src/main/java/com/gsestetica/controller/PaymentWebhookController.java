package com.gsestetica.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gsestetica.service.MercadoPagoService;
import com.gsestetica.service.OrderService;
import org.springframework.web.bind.annotation.*;

/**
 * WEBHOOK DO MERCADO PAGO — O AVISO DE "PAGAMENTO CONFIRMADO"
 * ============================================================
 * Quando o cliente paga o Pix no banco dele, o Mercado Pago
 * chama este endereço sozinho (POST /api/payments/webhook) com
 * um JSON dizendo qual pagamento foi aprovado. A API então
 * procura o pedido daquele pagamento e marca como PAGO.
 *
 * Por isso este endpoint é público (não pede token): quem chama
 * é o Mercado Pago, não o navegador. Para funcionar de verdade,
 * a URL precisa estar pública na internet (por isso só vale
 * depois de hospedar) e cadastrada no painel do Mercado Pago.
 *
 * Exemplo do JSON que chega:
 *   { "type": "payment", "data": { "id": "123456789" } }
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentWebhookController {

    private final OrderService orderService;
    private final MercadoPagoService mercadoPago;
    private final ObjectMapper json = new ObjectMapper();

    public PaymentWebhookController(OrderService orderService, MercadoPagoService mercadoPago) {
        this.orderService = orderService;
        this.mercadoPago = mercadoPago;
    }

    @PostMapping("/webhook")
    public String webhook(@RequestBody String body) {
        try {
            JsonNode root = json.readTree(body);
            String type = root.path("type").asText("");
            String paymentId = root.path("data").path("id").asText("");

            // Só nos interessa a notificação de pagamento.
            if ("payment".equals(type) && !paymentId.isBlank() && mercadoPago.isConfigured()) {
                var payment = mercadoPago.getPayment(paymentId);
                // "approved" = o dinheiro caiu. Aí o pedido vira PAGO.
                if ("approved".equalsIgnoreCase(payment.status())) {
                    orderService.markAsPaid(paymentId);
                }
            }
        } catch (Exception e) {
            // Webhook nunca devolve erro para o Mercado Pago: só ignora
            // a notificação estranha e segue. (Em produção, registre o erro.)
            System.out.println("[webhook] Notificação ignorada: " + e.getMessage());
        }
        return "ok";
    }
}
