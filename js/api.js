/**
 * GS ESTÉTICA — api.js
 * =====================
 * Este arquivo é a "ponte" entre o site e o backend Java.
 * Todas as chamadas à API passam por aqui.
 *
 * COMO FUNCIONA (para aprender):
 *  - API_BASE_URL: o endereço do backend. Localmente ele é vazio
 *    ("") porque a demonstração roda no mesmo servidor (localhost:8080).
 *    Quando o backend estiver hospedado no Render, troque por:
 *        const API_BASE_URL = "https://gs-estetica-backend.onrender.com";
 *  - O TOKEN: depois do login, o token JWT fica guardado no
 *    localStorage do navegador e é enviado em toda chamada
 *    protegida, no cabeçalho "Authorization: Bearer <token>".
 *  - Cada função abaixo é uma chamada: fetch() manda a requisição
 *    e .json() lê a resposta. Se a API responder erro, mostramos
 *    a mensagem dela (em português).
 */

// ============================================================
// 1) ENDEREÇO DO BACKEND — TROQUE AQUI QUANDO HOSPEDAR
//    Local (demonstração): ""  (mesma origem, localhost:8080)
//    Hospedado (Render):   "https://gs-estetica-backend.onrender.com"
// ============================================================
const API_BASE_URL = "https://gs-estetica-projeto-final-production.up.railway.app";

// Chave usada para guardar o token no navegador.
const TOKEN_KEY = "gs_token";

/** Guarda o token depois do login/cadastro. */
function saveToken(token) {
  localStorage.setItem(TOKEN_KEY, token);
}

/** Lê o token guardado (ou null se não estiver logado). */
function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

/** Apaga o token (logout). */
function clearToken() {
  localStorage.removeItem(TOKEN_KEY);
}

/** True quando existe um token guardado. */
function isLoggedIn() {
  return !!getToken();
}

/**
 * Função base: faz a chamada à API.
 * - path: "/api/products", "/api/cart"...
 * - options: { method: "POST", body: {...} }
 * Se a resposta for erro (ex.: 401), joga a mensagem da API.
 */
async function apiFetch(path, options = {}) {
  const headers = { "Content-Type": "application/json" };
  const token = getToken();
  if (token) {
    headers["Authorization"] = "Bearer " + token; // o "crachá" de login
  }

  const response = await fetch(API_BASE_URL + path, {
    ...options,
    headers,
    body: options.body ? JSON.stringify(options.body) : undefined,
  });

  // A API responde erro com JSON: {"erro": "mensagem"} ou {"message": ...}
  if (!response.ok) {
    let msg = "Erro " + response.status;
    try {
      const data = await response.json();
      msg = data.erro || data.message || msg;
    } catch (e) { /* resposta sem JSON: fica a mensagem padrão */ }
    throw new Error(msg);
  }

  // Resposta vazia (204) não tem JSON para ler.
  if (response.status === 204) return null;
  return response.json();
}

// ============================================================
// 2) CONTAS — cadastro, login, logout, "quem sou eu"
// ============================================================

/** Cria a conta e já deixa logado. Retorna { token, user }. */
async function apiRegister(name, email, password) {
  const data = await apiFetch("/api/auth/register", {
    method: "POST",
    body: { name, email, password },
  });
  saveToken(data.token);
  return data;
}

/** Entra com e-mail e senha. Retorna { token, user }. */
async function apiLogin(email, password) {
  const data = await apiFetch("/api/auth/login", {
    method: "POST",
    body: { email, password },
  });
  saveToken(data.token);
  return data;
}

/** Sai da conta (apaga o token e o carrinho local). */
function apiLogout() {
  clearToken();
  localStorage.removeItem("gs_cart_local"); // carrinho de visitante
}

/** Descobre quem está logado (precisa de token). */
function apiMe() {
  return apiFetch("/api/auth/me");
}

// ============================================================
// 3) CATÁLOGO — não precisa de login
// ============================================================

/** Lista massagens e pacotes. */
function apiListProducts() {
  return apiFetch("/api/products");
}

// ============================================================
// 4) CARRINHO — precisa de login (senão usa o carrinho local)
// ============================================================

function apiGetCart()    { return apiFetch("/api/cart"); }
function apiAddToCart(productId, quantity = 1) {
  return apiFetch("/api/cart", { method: "POST", body: { productId, quantity } });
}
function apiUpdateCartItem(itemId, quantity) {
  return apiFetch("/api/cart/" + itemId, { method: "PUT", body: { quantity } });
}
function apiRemoveCartItem(itemId) {
  return apiFetch("/api/cart/" + itemId, { method: "DELETE" });
}
function apiClearCart() { return apiFetch("/api/cart", { method: "DELETE" }); }

// ============================================================
// 5) PEDIDOS E PAGAMENTO — precisa de login
// ============================================================

/** Transforma o carrinho em pedido (checkout). */
function apiCheckout() {
  return apiFetch("/api/orders/checkout", { method: "POST" });
}

/** Gera o Pix de um pedido (devolve QR Code + copia e cola). */
function apiPayOrder(orderId) {
  return apiFetch("/api/orders/" + orderId + "/pay", { method: "POST" });
}

/** Meus pedidos (mais recentes primeiro). */
function apiListOrders() {
  return apiFetch("/api/orders");
}

/** Cancela um pedido ainda PENDENTE. */
function apiCancelOrder(orderId) {
  return apiFetch("/api/orders/" + orderId + "/cancel", { method: "POST" });
}

/** Teste rápido: a API está no ar? Retorna { status: "ok" }. */
function apiHealth() {
  return apiFetch("/api/health");
}

// ============================================================
// 6) LOGIN SOCIAL — Google, Facebook e LinkedIn
//    Os Client IDs são públicos; o backend diz em
//    /api/auth/social-config quais provedores já estão
//    configurados. O botão só abre o login do provedor
//    quando ele está configurado.
// ============================================================

/** Diz quais provedores estão configurados: { googleClientId, facebookAppId, linkedinClientId }. */
function apiSocialConfig() {
  return apiFetch("/api/auth/social-config");
}

/** Entra com o ID token que o botão do Google devolveu. Retorna { token, user }. */
async function apiGoogleLogin(idToken) {
  const data = await apiFetch("/api/auth/google", {
    method: "POST",
    body: { token: idToken },
  });
  saveToken(data.token);
  return data;
}

/** Entra com o token de acesso que o login do Facebook devolveu. Retorna { token, user }. */
async function apiFacebookLogin(accessToken) {
  const data = await apiFetch("/api/auth/facebook", {
    method: "POST",
    body: { token: accessToken },
  });
  saveToken(data.token);
  return data;
}
