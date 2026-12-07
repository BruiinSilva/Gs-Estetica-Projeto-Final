# GS Estética — Backend em Java (Spring Boot)

API em Java para o site **GS Estética** (projeto do GitHub
`Bruiinsilva/Gs-Estetica-Projeto-Final`): contas com login,
carrinho salvo no banco, pedidos com o desconto de 10% do site
e pagamento **Pix via Mercado Pago**.

> ⚠️ **Nada aqui está hospedado nem publicado.** Este projeto é
> para **ver funcionando no seu computador primeiro** e aprender
> como as peças se encaixam. O deploy (Render) só acontece quando
> você pedir. Nenhum arquivo foi enviado ao GitHub.

---

## O que o backend faz (resumo)

| Recurso | Como funciona |
|---|---|
| Cadastro e login | Senha com hash BCrypt + token JWT (válido por 7 dias) |
| Catálogo | 8 massagens + 3 pacotes Day, já cadastrados ao ligar |
| Carrinho | Salvo no banco, por usuário logado (não some ao recarregar) |
| Checkout | Cria o pedido com subtotal, desconto de 10% e total |
| Pagamento Pix | QR Code + código copia e cola (Mercado Pago) |
| Webhook | Quando o Pix é pago, o pedido vira PAGO sozinho |
| Demonstração | Página `demo.html` para clicar e testar tudo |

## Endpoints (a lista completa)

```
# Públicos (sem login)
GET  /api/health              -> {"status":"ok"} (a API está no ar?)
GET  /api/products            -> lista massagens e pacotes
GET  /api/products/{id}       -> detalhe de um produto
POST /api/auth/register       -> cria a conta {name, email, password}
POST /api/auth/login          -> entra {email, password} (devolve o token)
POST /api/payments/webhook    -> aviso do Mercado Pago (pagamento aprovado)

# Precisam de login (cabeçalho: Authorization: Bearer <token>)
GET  /api/auth/me             -> quem está logado
GET  /api/cart                -> ver o carrinho
POST /api/cart                -> adicionar {productId, quantity}
PUT  /api/cart/{itemId}       -> mudar a quantidade {quantity}
DELETE /api/cart/{itemId}     -> tirar um item
DELETE /api/cart              -> esvaziar o carrinho
POST /api/orders/checkout     -> carrinho vira pedido
GET  /api/orders              -> meus pedidos
GET  /api/orders/{id}         -> detalhe de um pedido meu
POST /api/orders/{id}/pay     -> gera o Pix (QR Code + copia e cola)
POST /api/orders/{id}/cancel  -> cancela um pedido PENDENTE
```

## Como testar no seu computador (passo a passo)

Você só precisa do **Java 17** e do **Maven**. Não precisa instalar
banco de dados nenhum (o projeto usa um banco em arquivo, o H2).

### 1. Instalar o Java 17 e o Maven

**No Linux (Ubuntu/Debian):**

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk maven
java -version   # tem que mostrar 17
mvn -version    # tem que mostrar o Maven
```

**No Windows:**

1. Baixe o Java 17 (Temurin) em https://adoptium.net — instale.
2. Baixe o Maven em https://maven.apache.org/download.cgi — descompacte
   (ex.: `C:\maven`) e coloque `C:\maven\bin` no PATH.
3. Feche e reabra o terminal e rode `java -version` e `mvn -version`.

### 2. Rodar o servidor

```bash
cd gs-estetica-backend
mvn spring-boot:run
```

Na primeira vez ele baixa as bibliotecas (demora alguns minutos).
Quando aparecer `Started GsEsteticaApplication`, está no ar.

### 3. Abrir a demonstração e clicar

Abra no navegador:

```
http://localhost:8080/demo.html
```

1. **Crie uma conta** (nome, e-mail e senha com 6+ caracteres).
2. **Adicione produtos** ao carrinho.
3. Clique em **Finalizar compra** e veja o pedido criado.
4. Veja **Meus pedidos** atualizando.

> Sem o token do Mercado Pago, o pedido fica **PENDENTE** e a página
> avisa que o Pix não está configurado — isso é normal, e o resto
> (conta, carrinho e checkout) funciona igual.

### 4. Para parar o servidor

No terminal onde ele está rodando, aperte `Ctrl + C`.

### Testar a API pelo terminal (opcional)

```bash
# A API está no ar?
curl http://localhost:8080/api/health

# Ver o catálogo
curl http://localhost:8080/api/products

# Criar uma conta (guarde o token da resposta)
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Bruno","email":"bruno@teste.com","password":"123456"}'

# Entrar (troque SEU_TOKEN pelo token recebido)
curl http://localhost:8080/api/auth/me \
  -H "Authorization: Bearer SEU_TOKEN"
```

### Espiar o banco (opcional)

Abra http://localhost:8080/h2-console
- JDBC URL: `jdbc:h2:file:./data/gsestetica`
- Usuário: `sa` — Senha: (em branco)

## Como funciona o pagamento Pix

1. O cliente finaliza a compra e o site chama
   `POST /api/orders/{id}/pay`.
2. O backend cria o pagamento no Mercado Pago e devolve o **QR Code**
   (imagem em base64) e o **código copia e cola**.
3. O cliente paga no app do banco dele.
4. O Mercado Pago avisa o **webhook** (`/api/payments/webhook`) e o
   pedido vira **PAGO** automaticamente.

Para o Pix funcionar de verdade, falta só uma coisa: o **token de
acesso do Mercado Pago** (veja "O que ainda falta" abaixo). Sem ele,
nada quebra — o pedido só fica PENDENTE.

## O que ainda falta (para o Bruno)

- [ ] **Token do Mercado Pago** (`MERCADO_PAGO_ACCESS_TOKEN`):
  no painel do Mercado Pago, em "Suas integrações" → "Credenciais",
  copie o *Access Token* de **produção** (começa com `APP_USR-`).
  Para testar sem dinheiro de verdade, use o token de **teste**.
  Nunca cole o token no código — ele vai numa variável de ambiente:
  ```bash
  MERCADO_PAGO_ACCESS_TOKEN=APP_USR-... mvn spring-boot:run
  ```
- [ ] **Conta no Render** (só quando quiser hospedar): ver
  "Como hospedar de graça no Render" abaixo.
- [ ] **Trocar o número de WhatsApp** do site (hoje é um placeholder
  `5599111112222`) e as promoções com datas antigas (`05/09`).
- [ ] **Cadastrar o webhook no Mercado Pago** (só depois de hospedar):
  URL `https://SEU-SITE.onrender.com/api/payments/webhook`, evento
  `payment`.

## Como hospedar de graça no Render (só quando você pedir)

> Não faça isso agora — primeiro teste local. Quando quiser, os passos são:

1. **Suba este projeto para o GitHub** (repositório novo, ex.:
   `Gs-Estetica-Backend`).
2. **Crie uma conta no Render** (https://render.com) e clique em
   **New → PostgreSQL** (plano Free): anote a **Internal Database URL**.
3. Clique em **New → Web Service**, conecte o repositório e configure:
   - **Build Command:** `./mvnw -DskipTests package`
     (ou `mvn -DskipTests package`)
   - **Start Command:**
     `java -jar target/gs-estetica-backend-1.0.0.jar --spring.profiles.active=prod`
   - **Environment Variables:**
     - `SPRING_DATASOURCE_URL` = a Internal Database URL, trocando o
       começo `postgres://` por `jdbc:postgresql://`
     - `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` =
       os dados do banco criado no passo 2
     - `JWT_SECRET` = um texto longo e aleatório só seu
     - `MERCADO_PAGO_ACCESS_TOKEN` = o token do Mercado Pago
4. Clique em **Deploy**. Quando terminar, a API estará em algo como
   `https://gs-estetica-backend.onrender.com`.
5. **Aponte o site para ela:** no `js/api.js` do site, mude para
   `const API_BASE_URL = "https://gs-estetica-backend.onrender.com";`
6. **Cadastre o webhook no Mercado Pago:** URL
   `https://gs-estetica-backend.onrender.com/api/payments/webhook`,
   evento `payment`.
7. **CORS:** o backend já libera `https://bruiinsilva.github.io`.
   Se o endereço do Render for outro, não precisa mudar nada no CORS
   (o CORS é sobre quem *chama* a API, e o site continua o mesmo).

## Estrutura do projeto (para aprender)

```
src/main/java/com/gsestetica/
├── GsEsteticaApplication.java   # liga o servidor
├── config/AppConfig.java        # senha BCrypt + CORS (quem pode chamar a API)
├── security/
│   ├── JwtService.java          # cria e confere o token de login
│   └── JwtAuthFilter.java       # o "porteiro": barra quem não tem token
├── model/                       # as tabelas do banco
│   ├── User.java  Product.java  CartItem.java
│   └── Order.java  OrderItem.java  OrderStatus.java
├── repository/                  # fala com o banco (o Spring cria sozinho)
├── dto/Dtos.java                # os "formulários" que entram e saem da API
├── service/
│   ├── AuthService.java         # cadastro e login
│   ├── CartService.java         # carrinho + desconto de 10%
│   ├── OrderService.java        # checkout, pagar, cancelar
│   ├── MercadoPagoService.java  # Pix no Mercado Pago
│   └── DataSeeder.java          # cadastra os produtos ao ligar
├── controller/                  # as rotas (endpoints) da API
│   ├── AuthController.java  ProductController.java
│   ├── CartController.java  OrderController.java
│   ├── PaymentWebhookController.java  HealthController.java
└── resources/
    ├── application.properties       # configuração local (H2)
    ├── application-prod.properties  # configuração de produção (Postgres)
    └── static/
        ├── demo.html                # página de demonstração
        └── js/api.js                # ponte site <-> API

frontend-patch/                  # arquivos para copiar para o site
├── js/api.js  js/login.js  js/cart-api.js
├── demo.html
└── PATCH-README.md             # como instalar o patch no repositório
```

Cada arquivo tem comentários em português explicando o que cada
trecho faz — o projeto foi feito também para estudar Java e
JavaScript com um exemplo real.
