# 💼 HubConnectApp

## 🧪 Teste Técnico: Desenvolvimento de API REST com Integração Segura ao HubSpot via OAuth 2.0 e Webhooks

Este projeto implementa uma aplicação Java com Spring Boot que realiza a integração com a **API do HubSpot**, utilizando o fluxo de **OAuth 2.0 (Authorization Code Flow)**.

---

## ✅ Funcionalidades Implementadas

- 🔐 Gerar URL de autorização OAuth 2.0  
- 🔁 Tratar callback e realizar troca do token por access token  
- 📇 Criar contatos no CRM HubSpot via API  
- 📬 Receber Webhooks de criação de contatos **(em desenvolvimento)**  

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

---

## 📡 Endpoints da API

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
POST /contatos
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
