# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Visão geral

API REST em Spring Boot 3.4.4 / Java 17 (teste técnico) que se integra ao HubSpot: fluxo OAuth 2.0 Authorization Code, criação de contatos no CRM e recebimento de webhooks de criação de contato. Código, logs e mensagens de erro estão em português — mantenha esse padrão. Classes e métodos mais complexos levam um comentário Javadoc de **uma linha só** (`/** ... */`).

## Comandos

Use o Maven Wrapper da raiz (no Windows, `mvnw.cmd`):

```bash
./mvnw spring-boot:run                     # sobe a app em http://localhost:8080
./mvnw clean package                       # build do jar
./mvnw test                                # todos os testes
./mvnw test -Dtest=ContatoControllerTest                                       # uma classe
./mvnw test -Dtest=ContatoControllerTest#rateLimitRefazAChamadaEConcluiComSucesso # um método
```

Variáveis de ambiente: `HUBSPOT_CLIENT_ID`, `HUBSPOT_CLIENT_SECRET` (nunca no código) e, atrás de túnel, `HUBSPOT_WEBHOOK_URL_BASE`. Não há linter configurado. Para testar webhooks localmente: `cloudflared tunnel --url http://localhost:8080`.

O diretório `bin/` é uma cópia antiga gerada pela IDE (STS/Eclipse) — não é o projeto real; edite apenas a raiz e `src/`.

`src/main/resources/application.properties` está em ISO-8859-1 (não UTF-8): edite-o preservando a codificação, ou use só ASCII nas linhas novas.

## Arquitetura

Pacote base `com.felipe.hubConnectApp`, subpacotes em PascalCase (`Controller`, `Service`, `Repository`, `DTO`, `Config`, `Exception`). Injeção por construtor. Controllers só tratam HTTP; regras e chamadas ao HubSpot ficam nos services; erros viram respostas no `Exception/ApiExceptionHandler` (lance `RequisicaoInvalidaException` → 400, `NaoAutorizadoException` → 401, `AssinaturaInvalidaException` → 401, `HubSpotApiException` → status/corpo do HubSpot).

- **OAuth** (`AuthController` → `HubSpotOAuthService`): `/auth/login` (302) e `/auth/url` geram um `state` aleatório e o gravam no cookie `hubspot_oauth_state` (HttpOnly, SameSite=Lax, path `/auth`, 10 min); `/auth/callback` exige `state` igual ao cookie, apaga o cookie e troca o `code` por tokens.
- **`TokenStorage`**: `@Component` em memória (perde tokens no restart), margem de 60 s na expiração.
- **Chamadas à API do HubSpot**: sempre via `HubSpotApiClient`, que obtém o token por `HubSpotOAuthService.obterTokenValido()` (renova se expirado), renova e repete uma vez após 401 (`renovarAposRejeicao`) e repete após 429 usando `Retry-After` ou backoff exponencial (`hubspot.api.retry.*`). Todas usam o bean `RestTemplate` de `HttpClientConfig` — não crie `new RestTemplate()`, senão os testes com `MockRestServiceServer` não interceptam.
- **Contatos**: `ContatoController` → `HubSpotContatoService` → `HubSpotApiClient` (`/crm/v3/objects/contacts`, só campos preenchidos).
- **Webhook** (`WebhookController`): recebe o corpo bruto (`byte[]`), valida a assinatura em `HubSpotAssinaturaService` (v3 HMAC-SHA256 + timestamp ≤ 5 min; v1/v2 legadas) e depois `WebhookService` interpreta array de eventos (assinatura do app) ou objeto (ação de fluxo de trabalho). A URI assinada usa `hubspot.webhook.url-base-publica` quando definida. `hubspot.webhook.validar-assinatura=false` desliga a validação (só para testes locais).
- **Segurança** (`SecurityConfig`): sem login de usuário. `/auth/**`, `/contatos/**`, `/webhook/**`, `/error` e rotas do Swagger são públicos; o resto é negado. Endpoint novo precisa entrar no `permitAll`.
- **Swagger / OpenAPI** (springdoc, `OpenApiConfig`): UI em `/swagger-ui.html`, spec em `/v3/api-docs`. Mantenha as anotações `@Tag`/`@Operation`/`@ApiResponse`/`@Schema`. springdoc fixado em 2.8.6 por compatibilidade com o Boot 3.4.4 (ver `pom.xml`).

## Testes

Testes de integração usam `@SpringBootTest` + `@AutoConfigureMockMvc` + `@ActiveProfiles("test")` (`src/test/resources/application-test.properties`: credenciais falsas, client secret `segredo`, esperas de retry de poucos ms). O HubSpot é simulado com `MockRestServiceServer.bindTo(restTemplate)`; chame `tokenStorage.limpar()` no `@BeforeEach`, pois o contexto (e o token) é compartilhado entre testes. Webhooks de teste precisam ser assinados (ver helper `assinarV3` em `WebhookControllerTest`).
