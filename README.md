# 💼 HubConnectApp

## 🧪 Teste Técnico: Desenvolvimento de API REST com Integração Segura ao HubSpot via OAuth 2.0 e Webhooks

Este projeto implementa uma aplicação Java com Spring Boot que realiza a integração com a **API do HubSpot**, utilizando o fluxo de **OAuth 2.0 (Authorization Code Flow)** e recebimento de **webhooks** para eventos de criação de contatos.

---

## ✅ Funcionalidades Implementadas

- 🔐 Gerar URL de autorização OAuth 2.0  
- 🔁 Tratar callback e realizar troca do token por access token  
- 📇 Criar contatos no CRM HubSpot via API  
- 📬 Receber Webhooks de criação de contatos   

---

## ⚙️ Tecnologias Utilizadas

- ☕ Java 17  
- 🌱 Spring Boot 3.4.4  
- 🔒 Spring Security  
- 🌐 Spring Web  
- 🧰 Maven  

---

## 🛠️ Ferramentas Utilizadas

- 🧪 Postman (para testes de API)  
- 💻 Spring Tools Suite (IDE)  
- 🧑‍💻 Conta de Desenvolvedor HubSpot  
- 🧪 Conta padrão HubSpot (para testes práticos)  
- 🌐 Cloudflare Tunnel (para expor o servidor local e testar webhooks)

---

## 📡 Endpoints da API

Com a aplicação rodando, a documentação interativa (Swagger UI) fica em `http://localhost:8080/swagger-ui.html` e a especificação OpenAPI em `http://localhost:8080/v3/api-docs`.

### 🔗 1. Gerar URL de Autorização
```http
GET /auth/url
```
Gera a URL para iniciar o fluxo OAuth com o HubSpot.

---

### 🔁 2. OAuth Callback
```http
GET /auth/callback
```
Este endpoint trata o redirecionamento do HubSpot após a autenticação e realiza a troca do código de autorização (`code`) por um `access_token`.

---

### 🧾 3️⃣ Criar Contato
```http
POST /contatos/criar
```

📨 Exemplo de Payload (JSON):

```json
{
  "firstname": "Felipe",
  "lastname": "Oliveira",
  "email": "felipe@example.com"
}
```

Cria um novo contato no HubSpot utilizando o token salvo.

---

### 📬 4️⃣ Recebimento de Webhook para Criação de Contatos
```http
POST /webhook/contato
```

Este endpoint recebe eventos enviados automaticamente pelo HubSpot quando um contato é criado, desde que o webhook esteja configurado corretamente em um fluxo de trabalho.

---

## ⚙️ Como Executar

### 1️⃣ Clonar o Projeto

```bash
git clone https://github.com/epilldev/HubConnectApp.git
```

---

### 2️⃣ Configurar as credenciais

O Client ID e o Client Secret do app (conta de desenvolvedor HubSpot) são lidos das variáveis de ambiente `HUBSPOT_CLIENT_ID` e `HUBSPOT_CLIENT_SECRET` — não os coloque no código nem no repositório. Os demais valores ficam em `src/main/resources/application.properties`:

```properties
hubspot.redirect.uri=http://localhost:8080/auth/callback
hubspot.scope=crm.objects.contacts.read crm.objects.contacts.write
```

A `redirect.uri` e os escopos precisam ser os mesmos cadastrados no app do HubSpot.

---

### 3️⃣ Rodar a Aplicação

Pela IDE (STS), definindo as variáveis de ambiente na configuração de execução, ou pelo terminal:

```bash
export HUBSPOT_CLIENT_ID=seu-client-id
export HUBSPOT_CLIENT_SECRET=seu-client-secret
./mvnw spring-boot:run
```

A aplicação rodará em `http://localhost:8080`.

---

### 4️⃣ Autenticar com OAuth

Acesse no navegador:

```
http://localhost:8080/auth/url
```

Faça login e autorize o app. O `access_token` será salvo em memória e renovado automaticamente com o `refresh_token` quando expirar. Ao reiniciar a aplicação, é preciso autenticar de novo.

---

### 5️⃣ Criar um Contato

Envie um `POST` para `/contatos/criar` com o seguinte JSON:

```json
{
  "firstname": "Felipe",
  "lastname": "Oliveira",
  "email": "felipe@example.com"
}
```

Se autorizado, o contato será criado diretamente no HubSpot.

---

### 6️⃣ Configurar o Webhook no HubSpot

1. Acesse o menu **Automação > Fluxos de trabalho** em sua conta HubSpot padrão.
2. Clique em “Criar fluxo de trabalho do zero”.
3. Selecione o tipo **Contato**.
```
Foi concluído: Valor de propriedade alterado
```

5. Como ação do fluxo, escolha “Enviar um webhook” e configure a URL com seu endpoint público, como:

```
https://endpoint-gerado/webhook/contato - Gereado pelo CloudFLare Tunnel posteriormente 
```

> 💡 Use o **Cloudflare Tunnel** ou **Ngrok** para expor sua aplicação local:

```bash
cloudflared tunnel --url http://localhost:8080
```

6. Clique em **Revisar e Publicar** no topo direito para ativar o fluxo.

---

### 7️⃣ Testar o Webhook

Crie um novo contato que atenda ao critério do gatilho. O HubSpot enviará um webhook automaticamente para seu endpoint `/webhook/contato`.

---

## 🧪 Logs e Diagnóstico

- Se o webhook não for disparado corretamente:
  - Certifique-se de que o fluxo está **ativado**.
  - Verifique os critérios de disparo.
  - Vá até o fluxo > “Analisar” > “Histórico” para verificar se a ação foi registrada.
  - Veja os logs do seu servidor para confirmar se o endpoint recebeu a requisição.

---

## 📌 Status do Projeto

- ✅ Autenticação OAuth 2.0 funcional
- ✅ Criação de contatos via API
- ✅ Recebimento de webhooks integrado com HubSpot
- 🚀 Pronto para testes completos

---

## ✉️ Contato

Em caso de dúvidas técnicas, entre em contato com aqui diretamente ou consulte a [documentação oficial do HubSpot para Webhooks](https://developers.hubspot.com/docs/api/webhooks).
