package com.gsestetica.model;

/**
 * STATUS DO PEDIDO — EM QUE PÉ ESTÁ A COMPRA
 * ===========================================
 *  PENDENTE  -> pedido criado, aguardando pagamento.
 *  PAGO      -> Pix confirmado (pelo webhook do Mercado Pago).
 *  CANCELADO -> cliente (ou a loja) cancelou antes de pagar.
 */
public enum OrderStatus {
    PENDENTE,
    PAGO,
    CANCELADO
}
