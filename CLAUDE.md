# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Visão geral

API REST em Spring Boot 3.4.4 / Java 17 (teste técnico) que se integra ao HubSpot: fluxo OAuth 2.0 Authorization Code, criação de contatos no CRM e recebimento de webhooks de criação de contato. Código, logs e mensagens de erro estão em português — mantenha esse padrão.

## Comandos

Use o Maven Wrapper da raiz (no Windows, `mvnw.cmd`):

```bash
./mvnw spring-boot:run                     # sobe a app em http://localhost:8080
./mvnw clean package                       # build do jar
./mvnw test                                # todos os testes
./mvnw test -Dtest=EndpointsTest                            # uma classe
./mvnw test -Dtest=EndpointsTest#webhookAceitaArrayDeEventos # um método
```

As credenciais vêm das variáveis de ambiente `HUBSPOT_CLIENT_ID` e `HUBSPOT_CLIENT_SECRET` (mapeadas em `application.properties`); nunca as coloque no código. Os testes passam os valores via `@SpringBootTest(properties = ...)`.

Não há linter configurado. Para testar webhooks localmente, exponha a porta com `cloudflared tunnel --url http://localhost:8080` (ou ngrok) e aponte a ação "Enviar um webhook" de um fluxo de trabalho do HubSpot para `https://<tunnel>/webhook/contato`.

O diretório `bin/` é uma cópia antiga gerada pela IDE (STS/Eclipse), com `.class` e um `pom.xml` duplicado — não é o projeto real; edite apenas o que está na raiz e em `src/`.

`application.properties` está em ISO-8859-1 (não UTF-8): edite-o com ferramentas que preservem a codificação, ou use só ASCII nas linhas novas.

## Arquitetura

Pacote base `com.felipe.hubConnectApp`, com subpacotes em PascalCase (`Controller`, `Service`, `Repository`, `DTO`, `Config`). Injeção de dependência por construtor.

- **OAuth** (`AuthController` → `HubSpotOAuthService`): `GET /auth/url` monta a URL de autorização com `UriComponentsBuilder` (os escopos ficam separados por espaço no properties; a codificação é feita no código). `GET /auth/callback` troca o `code` por tokens. Toda a configuração do HubSpot (`hubspot.*`) é lida via `@Value` no `HubSpotOAuthService`.
- **`TokenStorage`** (pacote `Repository`, mas é um `@Component` em memória, sem banco): guarda access/refresh token; os tokens se perdem a cada reinício. `isTokenExpirado()` aplica uma margem de 60 s.
- **Token válido**: quem chama a API do HubSpot deve usar `HubSpotOAuthService.obterTokenValido()`, que renova automaticamente com o refresh token e lança `IllegalStateException` se a app ainda não foi autorizada (o controller converte em 401).
- **Contatos** (`ContatoController`, `POST /contatos/criar`): envia só os campos preenchidos do `ContatoDTO` para `crm/v3/objects/contacts`; erros HTTP do HubSpot (400, 409, 429…) são repassados com o status original.
- **Webhook** (`WebhookController` → `WebhookService`, `POST /webhook/contato`): recebe `JsonNode` porque o HubSpot envia dois formatos — array de eventos (`WebhookContatoCriadoDTO`, assinaturas do app; só `contact.creation` é tratado) ou objeto único com os dados do contato (ação "Enviar um webhook" de fluxo de trabalho). Hoje os eventos só são registrados em log; não há validação da assinatura `X-HubSpot-Signature`.
- **Segurança** (`SecurityConfig`): não há login de usuário. `/auth/**`, `/contatos/**`, `/webhook/**`, `/error` e as rotas do Swagger são públicos; qualquer outra rota é negada. Ao criar um endpoint novo, inclua-o no `permitAll`, senão ele responde 403.
- **Swagger / OpenAPI** (springdoc, `OpenApiConfig`): UI em `/swagger-ui.html`, spec em `/v3/api-docs`. Endpoints e DTOs são documentados com anotações `@Tag`/`@Operation`/`@ApiResponse`/`@Schema` — mantenha-as ao criar ou alterar endpoints. A versão do springdoc está fixada em 2.8.6 por compatibilidade com o Boot 3.4.4 (ver comentário no `pom.xml`).
