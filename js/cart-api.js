/**
 * GS ESTÉTICA — cart-api.js (VERSÃO COM BACKEND)
 * ================================================
 * Substitui o js/u.js original do site (o carrinho).
 *
 * O QUE MUDOU:
 *  - Antes: o carrinho vivia só na memória (let cart = []) e
 *    sumia ao recarregar a página. O botão "Finalizar a compra"
 *    não fazia nada (não tinha nenhum código para ele).
 *  - Agora: LOGADO -> o carrinho fica salvo no BANCO, pela API
 *    (GET/POST/PUT/DELETE /api/cart). DESLOGADO -> o carrinho
 *    fica salvo no localStorage do navegador (não some mais
 *    ao recarregar). O botão "Finalizar a compra" cria o pedido
 *    (POST /api/orders/checkout) e mostra o Pix (QR Code + o
 *    código copia e cola) quando o pagamento está configurado.
 *
 * COMO INSTALAR:
 *  1. Salve como js/cart-api.js e TROQUE a tag <script> do u.js
 *     por ela no massagens.html. NÃO carregue u.js e cart-api.js
 *     juntos: os dois declaram "let cart" e a página quebra.
 *     (O carrossel não morava no u.js — ele está no scripit.js,
 *     que continua na index.html. Nada do carrossel muda.)
 *  2. Carregue o api.js ANTES deste arquivo no massagens.html:
 *       <script src="js/app.js"></script>
 *       <script src="js/api.js"></script>
 *       <script src="js/cart-api.js"></script>
 *  3. Confira o endereço em js/api.js (API_BASE_URL).
 *
 * O QUE NÃO MUDOU: a vitrine, o modal do produto, os botões de
 * quantidade e o desenho do carrinho (aside) continuam iguais.
 * O catálogo (prodJson) continua vindo do js/app.js.
 */

let cart = [];      // carrinho na tela (igual ao original)
let modalQT = 1;    // quantidade escolhida no modal
let modalKey = 0;   // índice do produto aberto no modal

// "c" e "cs" são atalhos para achar elementos na página.
const c = (el) => document.querySelector(el);
const cs = (el) => document.querySelectorAll(el);

// ============================================================
// 1) DESCOBRIR SE ESTAMOS LOGADOS
//    É uma FUNÇÃO, checada na hora de usar — e não uma variável
//    lida uma vez quando o arquivo carrega. Assim, se o login
//    mudar sem recarregar a página (ex.: sair da conta), o
//    carrinho acompanha. Também não quebra se o api.js ainda
//    não terminou de carregar quando este arquivo começa.
// ============================================================
function estaLogado() {
  return (typeof isLoggedIn === "function") && isLoggedIn();
}

// Mapa: id do produto NA API -> posição dele no prodJson local.
// O catálogo local (app.js) e o da API têm os mesmos produtos,
// mas os ids da API são 1..11 e o app.js antigo repetia o id 7.
// Por isso casamos por ÍNDICE (a ordem é a mesma nos dois).
function apiIdParaIndice(apiId) {
  return apiId - 1; // API: 1=Express, 2=Profunda... 8=Ayurvédica
}
function indiceParaApiId(indice) {
  return indice + 1;
}

// ============================================================
// 2) CARRINHO DE VISITANTE (localStorage)
//    Só usado quando NÃO está logado: salva no navegador para
//    o carrinho não sumir ao recarregar a página.
// ============================================================
const LOCAL_CART_KEY = "gs_cart_local";

function saveLocalCart() {
  if (!estaLogado()) localStorage.setItem(LOCAL_CART_KEY, JSON.stringify(cart));
}

function loadLocalCart() {
  try {
    cart = JSON.parse(localStorage.getItem(LOCAL_CART_KEY) || "[]");
  } catch (e) {
    cart = [];
  }
}

// ============================================================
// 3) CARRINHO LOGADO (API) — baixa o carrinho do servidor
//    e transforma no formato que a tela já conhece.
// ============================================================
async function loadCartFromApi() {
  try {
    const data = await apiGetCart();
    cart = data.items.map((item) => ({
      itemId: item.itemId,                 // id do item LÁ no servidor
      identifier: "api-" + item.productId, // chave única na tela
      id: item.productId,
      index: item.productId - 1,           // posição no prodJson local
      size: 2,                             // duração padrão (50 min)
      qt: item.quantity,
    }));
  } catch (err) {
    console.warn("Não consegui carregar o carrinho da API:", err.message);
    cart = [];
  }
}

// ============================================================
// 4) VITRINE — igual ao original: clona o modelo e mostra
//    os produtos do prodJson (js/app.js) na página.
// ============================================================
prodJson.map((item, index) => {
    let productItem = c('.models .prod-item').cloneNode(true);

    productItem.setAttribute('data-key', index);
    productItem.querySelector('.prod-item--img img').src = item.img;
    productItem.querySelector('.prod-item--price').innerHTML = `R$ ${item.price.toFixed(2)}`;
    productItem.querySelector('.prod-item--name').innerHTML = item.name;
    productItem.querySelector('.prod-item--desc').innerHTML = item.description;

    // MODAL — abre a janela do produto ao clicar nele.
    productItem.querySelector('a').addEventListener('click', (e) => {
        e.preventDefault();
        let key = e.target.closest('.prod-item').getAttribute('data-key');
        modalQT = 1;
        modalKey = key;

        productItem.addEventListener('keyup', (e) => {
            if (e.keyCode === 27) {
                closeMOdal();
            }
        });

        c('.prodBig img').src = prodJson[key].img;
        c('.prodInfo h1').innerHTML = prodJson[key].name;
        c('.prodInfo--desc').innerHTML = prodJson[key].description;
        c('.prodInfo--size.selected').classList.remove('selected');
        c('.prodInfo--actualPrice').innerHTML = `R$ ${prodJson[key].price.toFixed(2)}`;
        cs('.prodInfo--size').forEach((size, index) => {
            if (index === 2) {
                size.classList.add('selected');
            }
        });

        c('.prodInfo--qt').innerHTML = modalQT;

        c('.prodWindowArea').style.opacity = 0;
        c('.prodWindowArea').style.display = 'flex';
        setTimeout(() => {
            c('.prodWindowArea').style.opacity = 1;
        }, 200)
    });

    c('.prod-area').append(productItem);
});

// ============================================================
// 5) MODAL — fechar, + / - quantidade, escolher a duração
//    (tudo igual ao original)
// ============================================================
function closeMOdal() {
    c('.prodWindowArea').style.opacity = 0;
    setTimeout(() => {
        c('.prodWindowArea').style.display = 'none';
    }, 300);
}

c('.prodInfo--cancelButton').addEventListener('click', closeMOdal);
c('.prodInfo--cancelMobileButton').addEventListener('click', closeMOdal);

c('.prodInfo--qtmais').addEventListener('click', () => {
    modalQT++;
    c('.prodInfo--qt').innerHTML = modalQT;
});

c('.prodInfo--qtmenos').addEventListener('click', () => {
    if (modalQT > 1) {
        modalQT--;
        c('.prodInfo--qt').innerHTML = modalQT;
    }
});

cs('.prodInfo--size').forEach((size, index) => {
    size.addEventListener('click', (e) => {
        c('.prodInfo--size.selected').classList.remove('selected');
        size.classList.add('selected');
    });
});

// ============================================================
// 6) ADICIONAR AO CARRINHO
//    LOGADO: manda para a API e recarrega o carrinho de lá.
//    VISITANTE: soma no carrinho local e salva no navegador.
// ============================================================
c('.prodInfo--addButton').addEventListener('click', async () => {
    let size = parseInt(c('.prodInfo--size.selected').getAttribute('data-key'));
    let productId = prodJson[modalKey].id;
    let identifier = productId + '@' + size;

    if (estaLogado()) {
        // O preço é por produto (a duração não muda o preço),
        // então a API recebe só o id do produto e a quantidade.
        try {
            await apiAddToCart(indiceParaApiId(parseInt(modalKey)), modalQT);
            await loadCartFromApi();
        } catch (err) {
            alert("Não consegui adicionar ao carrinho: " + err.message);
        }
    } else {
        let key = cart.findIndex((item) => item.identifier == identifier);
        if (key > -1) {
            cart[key].qt += modalQT;
        } else {
            // Guardamos também o ÍNDICE no prodJson: o catálogo
            // antigo repete o id 7 em dois produtos, então só o
            // id não basta para saber qual produto é.
            cart.push({ identifier, id: productId, index: modalKey, size, qt: modalQT });
        }
        saveLocalCart();
    }
    updateCart();
    closeMOdal();
});

// Abrir / fechar a gaveta do carrinho (igual ao original).
c('.menu-openner').addEventListener('click', () => {
    if (cart.length > 0) {
        c('aside').style.left = "0";
    }
});

c('.menu-closer').addEventListener('click', () => {
    c('aside').style.left = '100vw';
});

// ============================================================
// 7) DESENHAR O CARRINHO NA TELA
//    Mesma aparência do original (subtotal, desconto de 10%,
//    total). Os botões + / - agora falam com a API quando
//    está logado, ou mexem no carrinho local quando não está.
// ============================================================
function updateCart() {
    c('.menu-openner span').innerHTML = cart.length;

    if (cart.length > 0) {
        c('aside').classList.add('show');
        c('.cart').innerHTML = '';

        let subtotal = 0;
        let desconto = 0;
        let total = 0;

        for (let i in cart) {
            // Acha o produto no catálogo local (para foto e preço).
            // Se o item guarda o índice, usamos ele: é o único jeito
            // certo, porque o catálogo repete o id 7 em dois produtos.
            let productItem = (typeof cart[i].index === "number" && prodJson[cart[i].index])
                ? prodJson[cart[i].index]
                : (prodJson[apiIdParaIndice(cart[i].id)] || prodJson.find((item) => item.id == cart[i].id));
            if (!productItem) continue;
            subtotal += productItem.price * cart[i].qt;

            let cartItem = c('.models .cart--item').cloneNode(true);

            let prodSizeName;
            switch (cart[i].size) {
                case 0: prodSizeName = '25 minutos'; break;
                case 1: prodSizeName = '80 minutos'; break;
                case 2: prodSizeName = '50 minutos'; break;
                case 3: prodSizeName = '110 minutos'; break;
                default: prodSizeName = '';
            }
            let prodName = prodSizeName ? `${productItem.name} (${prodSizeName})` : productItem.name;

            cartItem.querySelector(' img').src = productItem.img;
            cartItem.querySelector('.cart--item-nome').innerHTML = prodName;
            cartItem.querySelector('.cart--item--qt').innerHTML = cart[i].qt;

            // Botão "-" : tira 1, ou remove o item se era o último.
            cartItem.querySelector('.cart--item-qtmenos').addEventListener('click', async () => {
                if (estaLogado()) {
                    try {
                        if (cart[i].qt > 1) await apiUpdateCartItem(cart[i].itemId, cart[i].qt - 1);
                        else await apiRemoveCartItem(cart[i].itemId);
                        await loadCartFromApi();
                    } catch (err) { alert(err.message); }
                } else {
                    if (cart[i].qt > 1) cart[i].qt--;
                    else cart.splice(i, 1);
                    saveLocalCart();
                }
                updateCart();
            });

            // Botão "+" : soma 1.
            cartItem.querySelector('.cart--item-qtmais').addEventListener('click', async () => {
                if (estaLogado()) {
                    try {
                        await apiUpdateCartItem(cart[i].itemId, cart[i].qt + 1);
                        await loadCartFromApi();
                    } catch (err) { alert(err.message); }
                } else {
                    cart[i].qt++;
                    saveLocalCart();
                }
                updateCart();
            });

            c('.cart').append(cartItem);
        }

        desconto = subtotal * 0.1; // os mesmos 10% do site original
        total = subtotal - desconto;

        c('.subtotal span:last-child').innerHTML = `R$ ${subtotal.toFixed(2)}`;
        c('.desconto span:last-child').innerHTML = `R$ ${desconto.toFixed(2)}`;
        c('.total span:last-child').innerHTML = `R$ ${total.toFixed(2)}`;

    } else {
        c('aside').classList.remove('show');
        c('aside').style.left = '0';
    }
}

// ============================================================
// 8) FINALIZAR A COMPRA — O BOTÃO QUE ANTES NÃO FAZIA NADA
//    1. Sem login -> pede para entrar na conta.
//    2. Logado   -> cria o pedido (checkout) e pede o Pix.
//    3. Mostra o QR Code e o código copia e cola na tela.
// ============================================================
const finalizarBtn = c('.cart--finalizar');
if (finalizarBtn) {
  finalizarBtn.addEventListener('click', async (e) => {
    e.preventDefault(); // o botão é type="submit": impede recarregar a página
    if (cart.length === 0) {
      alert("Seu carrinho está vazio.");
      return;
    }
    if (!estaLogado()) {
      alert("Faça login (ou crie sua conta) para finalizar a compra.");
      window.location.href = "login.html";
      return;
    }

    finalizarBtn.disabled = true;
    finalizarBtn.textContent = "Criando pedido...";
    try {
      // Passo 1: o carrinho vira pedido.
      const checkout = await apiCheckout();
      const order = checkout.order;

      // Passo 2: tenta gerar o Pix do pedido.
      let pix = null;
      try {
        pix = await apiPayOrder(order.id);
      } catch (err) {
        // Sem token do Mercado Pago a API avisa; o pedido existe,
        // só falta configurar o pagamento (ver README do backend).
        showPixPanel(order, null, checkout.paymentMessage);
        return;
      }
      showPixPanel(order, pix, checkout.paymentMessage);
    } catch (err) {
      alert("Não consegui finalizar: " + err.message);
    } finally {
      finalizarBtn.disabled = false;
      finalizarBtn.textContent = "Finalizar a compra";
    }
  });
}

/**
 * Mostra o resultado do checkout dentro do carrinho:
 * número do pedido, total, QR Code do Pix e o código copia e cola.
 * Se o Pix não estiver configurado, mostra só a mensagem da API.
 */
function showPixPanel(order, pix, paymentMessage) {
  // Apaga o painel anterior, se houver.
  const old = document.querySelector("#pix-area");
  if (old) old.remove();

  const box = document.createElement("div");
  box.id = "pix-area";
  box.style.cssText = "margin-top:15px;padding:15px;border:1px solid #ccc;border-radius:8px;text-align:center;background:#fff;";

  let html = `<h3>Pedido #${order.id} criado!</h3>
    <p>Status: <strong>${order.status}</strong></p>
    <p>Total: <strong>R$ ${Number(order.total).toFixed(2)}</strong></p>`;

  if (pix && pix.pixQrCodeBase64) {
    html += `<p>Escaneie o QR Code com o app do seu banco:</p>
      <img src="data:image/png;base64,${pix.pixQrCodeBase64}" alt="QR Code Pix" style="max-width:220px;">
      <p>Ou copie o código Pix:</p>
      <input id="pix-code" readonly value="${pix.pixCopyPaste || ""}" style="width:100%;padding:8px;">
      <button id="pix-copy" style="margin-top:8px;padding:8px 14px;">Copiar código Pix</button>`;
  } else {
    html += `<p>${paymentMessage || "Pagamento via Pix ainda não configurado."}</p>`;
  }
  box.innerHTML = html;

  const aside = c("aside");
  aside.appendChild(box);
  aside.style.left = "0";

  // Botão "Copiar código Pix".
  const copyBtn = box.querySelector("#pix-copy");
  if (copyBtn) {
    copyBtn.addEventListener("click", () => {
      const input = box.querySelector("#pix-code");
      input.select();
      navigator.clipboard.writeText(input.value);
      copyBtn.textContent = "Copiado!";
    });
  }

  // Carrinho esvaziado: o pedido já foi criado.
  cart = [];
  updateCart();
  // updateCart() esconde a gaveta quando o carrinho fica vazio;
  // aqui a gente reabre, para o cliente ver o Pix.
  c('aside').classList.add('show');
  c('aside').style.left = '0';
}

// ============================================================
// 9) INÍCIO — carrega o carrinho certo e desenha a tela
// ============================================================
(async function initCart() {
  if (estaLogado()) await loadCartFromApi();
  else loadLocalCart();
  updateCart();
})();
