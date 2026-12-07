# GS Estética — Como ligar o site no backend Java

Este é o guia para colocar login, carrinho e checkout de verdade no
site publicado no GitHub Pages. **Nada aqui é publicado sozinho**:
você só copia os arquivos para o repositório quando quiser.

## Arquivos desta pasta

| Arquivo | O que é | Para onde vai no repositório |
|---|---|---|
| `js/api.js` | A ponte com o backend (todas as chamadas à API) | `js/api.js` (arquivo novo) |
| `js/login.js` | Login/cadastro de verdade (substitui o original) | `js/login.js` (substitui) |
| `js/cart-api.js` | Carrinho com backend + checkout + Pix (substitui o `u.js`) | `js/u.js` (substitui) — ou salve como `js/cart-api.js` e troque a tag `<script>` |
| `demo.html` | Página de teste (igual à que o backend serve em `/demo.html`) | Não vai para o repositório — é só para testar |

## Passo 1 — Aponte o site para o backend

Abra o `js/api.js` e mude a primeira constante:

```js
// Local (testando no seu computador):
const API_BASE_URL = "";

// Depois de hospedar no Render:
const API_BASE_URL = "https://gs-estetica-backend.onrender.com";
```

Sem isso, o site publicado no GitHub Pages não sabe onde está a API
(o navegador bloqueia chamadas para outro endereço sem motivo).

## Passo 2 — Copie os arquivos para o repositório

1. Copie `js/api.js` para a pasta `js/` do repositório.
2. Substitua `js/login.js` pelo daqui (o original só trocava a
   aparência da tela; este cria a conta e faz login de verdade).
3. Substitua `js/u.js` pelo `js/cart-api.js` daqui (mesmo nome
   `u.js`, ou mude a tag `<script>` no `massagens.html`).

## Passo 3 — Carregue o `api.js` antes dos outros scripts

No `login.html`, no `index.html` e no `massagens.html`, garanta esta
ordem (o `api.js` precisa vir antes, porque os outros usam ele):

```html
<script src="js/app.js"></script>
<script src="js/api.js"></script>
<script src="js/login.js"></script>   <!-- no login.html -->
<script src="js/cart-api.js"></script> <!-- no massagens.html, no lugar do u.js -->
```

## O que muda para quem usa o site

- **Visitante (sem login):** vê o catálogo, monta o carrinho (agora
  ele não some ao recarregar a página — fica no navegador) e, ao
  clicar em "Finalizar a compra", é convidado a entrar ou criar a conta.
- **Logado:** o carrinho fica salvo no banco (vale em qualquer
  aparelho), o checkout cria o pedido com o desconto de 10% e a tela
  mostra o QR Code do Pix e o código copia e cola.
- **Sem token do Mercado Pago:** o pedido é criado como PENDENTE e a
  tela explica que o Pix ainda não foi configurado. Nada quebra.

## Testar antes de publicar

Rode o backend local (`mvn spring-boot:run`) e abra
`http://localhost:8080/demo.html` — é a mesma lógica desta pasta,
mas sem precisar copiar nada para o repositório.
