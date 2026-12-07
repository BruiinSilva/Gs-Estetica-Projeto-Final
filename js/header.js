/**
 * GS ESTÉTICA — header.js
 * ========================
 * Só faz UMA coisa: mostra quem está logado no menu do site.
 * O link "ENTRAR / LOGIN" (classe .lo) vira "Olá, <nome> (Sair)".
 *
 * POR QUE UM ARQUIVO SEPARADO (e não o login.js)?
 *  - O login.js também mexe nos formulários da página. Na
 *    index.html existem formulários dos pacotes com botão
 *    "Enviar" — se o login.js fosse carregado lá, ele tentaria
 *    cadastrar o visitante toda vez que ele clicasse em
 *    "Enviar" num pacote. Por isso aqui só vai o menu.
 *
 * COMO INSTALAR:
 *  1. Carregue o api.js ANTES deste arquivo:
 *       <script src="js/api.js"></script>
 *       <script src="js/header.js"></script>
 *  2. Se o backend estiver fora do ar (ex.: site publicado no
 *     GitHub Pages antes da hospedagem), o menu continua
 *     mostrando "ENTRAR / LOGIN" — nada quebra.
 */

// Mostra "Olá, <nome> (Sair)" ou volta para "ENTRAR / LOGIN".
async function updateHeaderUser() {
  var link = document.querySelector("a.lo");
  if (!link) return; // esta página não tem o link de login no menu

  // Sem api.js carregado, não dá para saber quem está logado.
  if (typeof isLoggedIn !== "function" || typeof apiMe !== "function") {
    return;
  }

  if (!isLoggedIn()) {
    link.textContent = "ENTRAR / LOGIN";
    link.href = "login.html";
    link.onclick = null;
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
    // Token vencido, inválido ou backend fora do ar:
    // volta a ser visitante, sem quebrar a página.
    if (typeof clearToken === "function") clearToken();
    link.textContent = "ENTRAR / LOGIN";
    link.href = "login.html";
    link.onclick = null;
  }
}

// Roda quando a página termina de carregar. Se o DOM já estiver
// pronto (script carregou depois do evento), roda na hora.
if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", updateHeaderUser);
} else {
  updateHeaderUser();
}
