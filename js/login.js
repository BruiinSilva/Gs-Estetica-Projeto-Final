/**
 * GS ESTÉTICA — login.js (VERSÃO COM BACKEND)
 * ============================================
 * Substitui o js/login.js original do site.
 *
 * O QUE MUDOU:
 *  - Antes: os botões "Entre" / "registre-se" só trocavam a
 *    aparência da página (mudavam a classe do <body>). Nenhuma
 *    conta era criada de verdade.
 *  - Agora: o formulário de cadastro chama a API
 *    (POST /api/auth/register) e o de login chama
 *    (POST /api/auth/login). O token fica guardado e o nome
 *    do usuário aparece no menu ("Olá, <nome>").
 *
 * COMO INSTALAR:
 *  1. Copie este arquivo para js/login.js no repositório.
 *  2. Em TODAS as páginas, carregue o api.js ANTES do login.js:
 *       <script src="js/api.js"></script>
 *       <script src="js/login.js"></script>
 *  3. Confira o endereço em js/api.js (API_BASE_URL).
 */

// ============================================================
// 1) A PARTE ANTIGA CONTINUA: alternar entre "entrar" e "cadastrar"
//    (só troca a classe do <body>, que muda o painel visível)
// ============================================================
var btnSignin = document.querySelector("#signin");
var btnSignup = document.querySelector("#signup");
var body = document.querySelector("body");

if (btnSignin) {
  btnSignin.addEventListener("click", function () {
    body.className = "sign-in-js";
  });
}

if (btnSignup) {
  btnSignup.addEventListener("click", function () {
    body.className = "sign-up-js";
  });
}

// ============================================================
// 2) MENSAGENS PARA O USUÁRIO (erro ou sucesso)
//    Cria uma caixinha de aviso no topo da página, se não existir.
// ============================================================
function showAuthMessage(text, isError) {
  var box = document.querySelector("#auth-message");
  if (!box) {
    box = document.createElement("p");
    box.id = "auth-message";
    box.style.cssText = "text-align:center;padding:10px;font-weight:bold;";
    document.body.prepend(box);
  }
  box.textContent = text;
  box.style.color = isError ? "#c0392b" : "#27ae60";
}

// ============================================================
// 3) LIGAR OS FORMULÁRIOS À API
//    O login.html tem dois <form class="form">:
//      - botão "enviar"  -> CADASTRO (tem campo Nome)
//      - botão "entrar"  -> LOGIN   (só E-mail e Senha)
//    Achamos cada um pelo texto do botão.
// ============================================================
document.querySelectorAll("form.form").forEach(function (form) {
  var button = form.querySelector("button");
  if (!button) return;
  var label = (button.textContent || "").trim().toLowerCase();

  // ---------- CADASTRO ----------
  if (label === "enviar") {
    form.addEventListener("submit", async function (e) {
      e.preventDefault(); // não recarrega a página
      var name = form.querySelector('input[type="text"]').value.trim();
      var email = form.querySelector('input[type="email"]').value.trim();
      var password = form.querySelector('input[type="password"]').value;
      try {
        var data = await apiRegister(name, email, password);
        showAuthMessage("Conta criada! Bem-vinda(o), " + data.user.name + ".", false);
        updateHeaderUser(); // atualiza o menu
        setTimeout(function () { window.location.href = "index.html"; }, 1200);
      } catch (err) {
        showAuthMessage(err.message, true); // ex.: "E-mail já cadastrado"
      }
    });
  }

  // ---------- LOGIN ----------
  if (label === "entrar") {
    form.addEventListener("submit", async function (e) {
      e.preventDefault();
      var email = form.querySelector('input[type="email"]').value.trim();
      var password = form.querySelector('input[type="password"]').value;
      try {
        var data = await apiLogin(email, password);
        showAuthMessage("Login feito! Olá, " + data.user.name + ".", false);
        updateHeaderUser();
        setTimeout(function () { window.location.href = "index.html"; }, 1200);
      } catch (err) {
        showAuthMessage(err.message, true); // ex.: "E-mail ou senha inválidos"
      }
    });
  }
});

// ============================================================
// 4) MOSTRAR QUEM ESTÁ LOGADO NO MENU DO SITE
//    O link "ENTRAR / LOGIN" (classe .lo) vira "Olá, <nome> (Sair)".
//    Se a pessoa clicar em "Sair", o token é apagado.
// ============================================================
async function updateHeaderUser() {
  var link = document.querySelector("a.lo");
  if (!link) return; // esta página não tem o link de login no menu

  if (!isLoggedIn()) {
    link.textContent = "ENTRAR / LOGIN";
    link.href = "login.html";
    return;
  }

  try {
    var me = await apiMe(); // pergunta à API quem está logado
    link.textContent = "Olá, " + me.name.split(" ")[0] + " (Sair)";
    link.href = "#";
    link.onclick = function (e) {
      e.preventDefault();
      apiLogout();
      window.location.reload(); // recarrega como visitante
    };
  } catch (err) {
    // Token vencido ou inválido: volta a ser visitante.
    clearToken();
    link.textContent = "ENTRAR / LOGIN";
    link.href = "login.html";
  }
}

// Roda quando a página termina de carregar. Se o DOM já estiver
// pronto (script carregou depois do evento), roda na hora.
if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", updateHeaderUser);
} else {
  updateHeaderUser();
}

// ============================================================
// 5) LOGIN SOCIAL — Google, Facebook e LinkedIn
//    Os ícones da página têm data-provider="google|facebook|
//    linkedin" (um em cada painel) e agora chamam o login de
//    verdade. Cada provedor só funciona depois que o Client ID
//    dele estiver configurado no backend (o site pergunta em
//    /api/auth/social-config). Sem configuração, o botão avisa
//    que ainda não está pronto — nunca finge que entrou.
// ============================================================

// Volta do LinkedIn: o backend devolve #token=<jwt> no endereço
// (ou #social=erro&mensagem=... se deu errado ou cancelou).
(function handleSocialReturn() {
  var hash = window.location.hash || "";
  var params = new URLSearchParams(hash.replace(/^#/, ""));
  var token = params.get("token");
  if (token) {
    saveToken(token);
    // Limpa o token do endereço (ele já está guardado).
    history.replaceState(null, "", window.location.pathname);
    showAuthMessage("Login feito! Redirecionando...", false);
    updateHeaderUser();
    setTimeout(function () { window.location.href = "index.html"; }, 800);
    return;
  }
  if (params.get("social") === "erro" && params.get("mensagem")) {
    showAuthMessage(decodeURIComponent(params.get("mensagem")), true);
    history.replaceState(null, "", window.location.pathname);
  }
})();

// Carrega um script externo uma só vez e avisa quando estiver pronto.
function loadScriptOnce(src) {
  return new Promise(function (resolve, reject) {
    if (document.querySelector('script[src="' + src + '"]')) return resolve();
    var s = document.createElement("script");
    s.src = src; s.async = true; s.defer = true;
    s.onload = resolve;
    s.onerror = function () { reject(new Error("Não consegui carregar " + src)); };
    document.head.appendChild(s);
  });
}

// Pergunta ao backend quais provedores estão configurados (uma só vez).
var socialConfigPromise = null;
function getSocialConfig() {
  if (!socialConfigPromise) {
    socialConfigPromise = apiSocialConfig().catch(function () {
      return { googleClientId: "", facebookAppId: "", linkedinClientId: "" };
    });
  }
  return socialConfigPromise;
}

function socialLoginDone(data) {
  showAuthMessage("Login feito! Olá, " + data.user.name + ".", false);
  updateHeaderUser();
  setTimeout(function () { window.location.href = "index.html"; }, 800);
}

// ---------- GOOGLE ----------
// Abre a janelinha "Entrar com o Google" (Google Identity Services).
// O Google devolve um ID token, que mandamos ao backend validar.
async function loginWithGoogle() {
  var cfg = await getSocialConfig();
  if (!cfg.googleClientId) {
    showAuthMessage("Login com Google ainda não configurado. Use o e-mail e a senha.", true);
    return;
  }
  try {
    await loadScriptOnce("https://accounts.google.com/gsi/client");
    google.accounts.id.initialize({
      client_id: cfg.googleClientId,
      callback: function (resp) {
        apiGoogleLogin(resp.credential)
          .then(socialLoginDone)
          .catch(function (err) { showAuthMessage(err.message, true); });
      },
    });
    google.accounts.id.prompt();
  } catch (err) {
    showAuthMessage("Não consegui abrir o login do Google. Tente de novo.", true);
  }
}

// ---------- FACEBOOK ----------
// Abre o login do Facebook (SDK oficial) pedindo o e-mail.
async function loginWithFacebook() {
  var cfg = await getSocialConfig();
  if (!cfg.facebookAppId) {
    showAuthMessage("Login com Facebook ainda não configurado. Use o e-mail e a senha.", true);
    return;
  }
  try {
    await loadScriptOnce("https://connect.facebook.net/pt_BR/sdk.js");
    FB.init({ appId: cfg.facebookAppId, cookie: false, xfbml: false, version: "v21.0" });
    FB.login(function (resp) {
      if (!resp.authResponse) {
        showAuthMessage("Login com Facebook cancelado.", true);
        return;
      }
      apiFacebookLogin(resp.authResponse.accessToken)
        .then(socialLoginDone)
        .catch(function (err) { showAuthMessage(err.message, true); });
    }, { scope: "email" });
  } catch (err) {
    showAuthMessage("Não consegui abrir o login do Facebook. Tente de novo.", true);
  }
}

// ---------- LINKEDIN ----------
// O LinkedIn usa redirecionamento: o backend manda o navegador
// ao LinkedIn e depois volta para cá com #token= no endereço.
async function loginWithLinkedIn() {
  var cfg = await getSocialConfig();
  if (!cfg.linkedinClientId) {
    showAuthMessage("Login com LinkedIn ainda não configurado. Use o e-mail e a senha.", true);
    return;
  }
  window.location.href = API_BASE_URL + "/api/auth/linkedin";
}

// Liga os ícones da página (existem dois de cada: um em cada painel).
document.querySelectorAll("[data-provider]").forEach(function (el) {
  el.addEventListener("click", function (e) {
    e.preventDefault(); // o link é "#": não deixa a página pular para o topo
    var provider = el.getAttribute("data-provider");
    if (provider === "google") loginWithGoogle();
    else if (provider === "facebook") loginWithFacebook();
    else if (provider === "linkedin") loginWithLinkedIn();
  });
});
