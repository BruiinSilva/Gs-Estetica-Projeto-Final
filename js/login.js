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
