# Helpdesk API

[![CI](https://github.com/takezo-code/helpdesk-api/actions/workflows/ci.yml/badge.svg)](https://github.com/takezo-code/helpdesk-api/actions/workflows/ci.yml)

API REST de um sistema de chamados (helpdesk). **Clientes** abrem chamados, **técnicos** atendem e **administradores** acompanham tudo. O sistema controla o ciclo de vida do chamado, a atribuição de técnicos, os comentários, o histórico de status e o tempo total de atendimento.

Projeto de portfólio focado em **código limpo e fácil de estudar**: arquitetura em camadas, regras de negócio no domínio, autenticação JWT, autorização por perfil, migrations versionadas e 120 testes rodando contra um PostgreSQL real.

## Sumário

- [Stack](#stack)
- [Como rodar](#como-rodar)
- [Usando pelo Swagger (passo a passo)](#usando-pelo-swagger-passo-a-passo)
- [Endpoints e permissões](#endpoints-e-permissões)
- [Regras de negócio](#regras-de-negócio)
- [Listagem com filtros e paginação](#listagem-com-filtros-e-paginação)
- [Erros](#erros)
- [Estrutura do projeto](#estrutura-do-projeto)
- [Banco de dados](#banco-de-dados)
- [Testes e CI](#testes-e-ci)
- [Decisões de arquitetura](#decisões-de-arquitetura)

## Stack

| Área | Tecnologia |
|------|------------|
| Linguagem e build | Java 21, Maven |
| Framework | Spring Boot 4.2 (Web MVC, Data JPA, Validation, Actuator) |
| Segurança | Spring Security, JWT (JJWT), BCrypt |
| Banco | PostgreSQL 17, Flyway |
| Documentação | springdoc-openapi (Swagger UI) |
| Infra | Docker, Docker Compose, GitHub Actions |
| Testes | JUnit 5, Mockito, AssertJ, MockMvc, Testcontainers |

## Como rodar

Pré-requisito: apenas **Docker** instalado. Não é preciso ter Java nem Maven, porque a API é compilada dentro do Docker.

```bash
docker compose up --build
```

| Serviço    | Porta no seu PC | O que é |
|------------|-----------------|---------|
| `postgres` | 5433            | PostgreSQL 17 |
| `app`      | 8080            | A API |

Depois de subir:

- **Swagger UI:** <http://localhost:8080/swagger-ui.html>
- **Health check:** <http://localhost:8080/actuator/health> → `{"status":"UP"}`

Para parar: `docker compose down`. Para apagar também os dados: `docker compose down -v`.

### Usuários de demonstração

Criados pela migration `V2`. A senha de todos é `password123`.

| E-mail                    | Perfil       |
|---------------------------|--------------|
| `customer@helpdesk.com`   | `CUSTOMER`   |
| `technician@helpdesk.com` | `TECHNICIAN` |
| `admin@helpdesk.com`      | `ADMIN`      |

O cadastro público (`POST /api/auth/register`) sempre cria um `CUSTOMER`.

### Rodando pela IDE

Suba só o banco e rode a aplicação localmente (precisa de JDK 21):

```bash
docker compose up -d postgres
mvn spring-boot:run
```

### Variáveis de ambiente

| Variável | Padrão (só para desenvolvimento) |
|----------|----------------------------------|
| `DB_URL` | `jdbc:postgresql://localhost:5433/helpdesk` |
| `DB_USERNAME` / `DB_PASSWORD` | `helpdesk` / `helpdesk` |
| `JWT_SECRET` | segredo de desenvolvimento (mínimo de 32 caracteres) |
| `JWT_EXPIRATION` | `2h` |

## Usando pelo Swagger (passo a passo)

O roteiro abaixo percorre o ciclo completo de um chamado. As respostas mostradas são de uma execução real (alguns campos foram omitidos com `…`).

Para usar outro usuário no meio do roteiro, faça um novo login, clique em **Authorize → Logout** e cole o novo token.

### 1. Login como cliente

Em **Authentication → `POST /api/auth/login`**, clique em *Try it out* e envie:

```json
{ "email": "customer@helpdesk.com", "password": "password123" }
```

Copie o `token` da resposta, clique no botão **Authorize** (cadeado, no topo da página) e cole o token. A partir daí o Swagger envia `Authorization: Bearer <token>` em todas as chamadas.

### 2. Abrir um chamado

Em **Tickets → `POST /api/tickets`**:

```json
{
  "title": "VPN não conecta",
  "description": "Desde hoje cedo a VPN recusa minha senha.",
  "priority": "HIGH"
}
```

Resposta **201 Created**:

```json
{
  "id": 1,
  "title": "VPN não conecta",
  "priority": "HIGH",
  "status": "OPEN",
  "customer": { "id": 3, "name": "Customer Demo" },
  "technician": null,
  "closedAt": null,
  "totalServiceMinutes": null,
  "…": "…"
}
```

### 3. Login como técnico e listar os chamados abertos

Faça login com `technician@helpdesk.com`, troque o token no **Authorize** e chame `GET /api/tickets` com `status = OPEN`. O chamado 1 aparece porque ainda não tem técnico.

### 4. Atribuir o técnico e começar o atendimento

`PATCH /api/tickets/1/technician`:

```json
{ "technicianId": 2 }
```

`PATCH /api/tickets/1/status`:

```json
{ "status": "IN_PROGRESS" }
```

### 5. Comentar

`POST /api/tickets/1/comments`:

```json
{ "text": "Resetei sua senha da VPN, pode testar?" }
```

### 6. Resolver e fechar

Chame `PATCH /api/tickets/1/status` duas vezes, com `RESOLVED` e depois `CLOSED`. A resposta do fechamento traz o tempo de atendimento:

```json
{
  "id": 1,
  "status": "CLOSED",
  "technician": { "id": 2, "name": "Technician Demo" },
  "closedAt": "2026-12-04T04:11:32.099017514",
  "totalServiceMinutes": 0,
  "…": "…"
}
```

### 7. Ver o histórico

`GET /api/tickets/1/history`:

```json
[
  { "fromStatus": "OPEN",        "toStatus": "IN_PROGRESS", "changedBy": { "id": 2, "name": "Technician Demo" }, "changedAt": "…" },
  { "fromStatus": "IN_PROGRESS", "toStatus": "RESOLVED",    "changedBy": { "id": 2, "name": "Technician Demo" }, "changedAt": "…" },
  { "fromStatus": "RESOLVED",    "toStatus": "CLOSED",      "changedBy": { "id": 2, "name": "Technician Demo" }, "changedAt": "…" }
]
```

### 8. Ver as regras em ação

| Tente… | Resultado |
|--------|-----------|
| Comentar no chamado 1 (fechado) | **422** `Ticket 1 is closed and cannot be changed` |
| Como cliente, chamar `PATCH /api/tickets/1/status` | **403** `Access denied` |
| Como admin, mudar um chamado `OPEN` direto para `CLOSED` | **422** `Invalid status transition: OPEN -> CLOSED` |
| Criar chamado com `"title": ""` | **400** com `fieldErrors: [{ "field": "title", "message": "must not be blank" }]` |
| Chamar qualquer endpoint sem token | **401** `Authentication required` |

## Endpoints e permissões

| Método | Rota                           | Perfis                    | O que faz |
|--------|--------------------------------|---------------------------|-----------|
| POST   | `/api/auth/register`           | Público                   | Cria uma conta de cliente |
| POST   | `/api/auth/login`              | Público                   | Devolve o JWT |
| GET    | `/api/users/me`                | Todos                     | Dados do usuário logado |
| POST   | `/api/tickets`                 | `CUSTOMER`                | Abre um chamado (status `OPEN`) |
| GET    | `/api/tickets`                 | Todos ¹                   | Lista paginada, com filtros |
| GET    | `/api/tickets/{id}`            | Todos ¹                   | Detalhe de um chamado |
| PUT    | `/api/tickets/{id}`            | Todos ¹                   | Edita título, descrição e prioridade |
| PATCH  | `/api/tickets/{id}/status`     | `TECHNICIAN`, `ADMIN` ¹   | Muda o status |
| PATCH  | `/api/tickets/{id}/technician` | `TECHNICIAN`, `ADMIN` ¹   | Atribui um técnico |
| GET    | `/api/tickets/{id}/history`    | Todos ¹                   | Histórico de mudanças de status |
| POST   | `/api/tickets/{id}/comments`   | Todos ¹                   | Adiciona um comentário |
| GET    | `/api/tickets/{id}/comments`   | Todos ¹                   | Lista os comentários |
| DELETE | `/api/tickets/{id}`            | `ADMIN`                   | Exclui um chamado (com histórico e comentários) |

¹ Somente nos chamados que o usuário **enxerga**:

| Perfil       | Enxerga |
|--------------|---------|
| `CUSTOMER`   | Só os chamados que ele abriu |
| `TECHNICIAN` | Os atribuídos a ele e os ainda não atribuídos |
| `ADMIN`      | Todos |

- Perfil sem permissão para a ação → **403**.
- Chamado que o usuário não enxerga → **404**, igual a um chamado inexistente, para não revelar que o id existe ([ADR 0005](docs/adr/0005-autorizacao-em-duas-camadas.md)).

## Regras de negócio

```
OPEN ──► IN_PROGRESS ──► RESOLVED ──► CLOSED
              ▲              │
              └──────────────┘  (reabertura)
```

- Qualquer outra transição (ex.: `OPEN → CLOSED`, `CLOSED → OPEN`) é recusada com **422**.
- Chamado `CLOSED` é final: não aceita edição, mudança de status, atribuição nem comentários (**422**).
- Só usuários com perfil `TECHNICIAN` podem ser atribuídos (**422** para outros perfis, **404** se o usuário não existe).
- Toda mudança de status grava um registro no histórico (de, para, quem, quando).
- Ao fechar, o chamado ganha `closedAt` e `totalServiceMinutes`, os minutos entre a abertura e o fechamento ([ADR 0007](docs/adr/0007-tempo-de-atendimento-calculado.md)).

As regras ficam na entidade `Ticket` e no enum `TicketStatus`, não nos services nem nos controllers ([ADR 0004](docs/adr/0004-regras-no-dominio.md)).

## Listagem com filtros e paginação

```
GET /api/tickets?status=OPEN&priority=HIGH&page=0&size=10&sort=createdAt,desc
```

| Parâmetro  | Valores                                     | Padrão |
|------------|---------------------------------------------|--------|
| `status`   | `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED` | todos |
| `priority` | `LOW`, `MEDIUM`, `HIGH`                     | todas |
| `page`     | número da página, começando em 0            | `0` |
| `size`     | itens por página (máximo 50)                | `20` |
| `sort`     | `campo,asc` ou `campo,desc`                 | `createdAt,desc` |

```json
{
  "content": [ { "id": 1, "title": "VPN não conecta", "status": "OPEN", "…": "…" } ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

## Erros

Todo erro usa o mesmo formato ([ADR 0008](docs/adr/0008-formato-padrao-de-erro.md)):

```json
{
  "timestamp": "2026-12-04T04:11:32.676Z",
  "status": 400,
  "message": "Validation failed",
  "path": "/api/tickets",
  "fieldErrors": [{ "field": "title", "message": "must not be blank" }]
}
```

| Status | Quando |
|--------|--------|
| 400 | Validação, JSON inválido (inclusive valor de enum desconhecido no corpo), parâmetro ou ordenação inválidos |
| 401 | Sem token, token inválido ou expirado, e-mail ou senha errados |
| 403 | O perfil não pode executar a ação |
| 404 | Recurso inexistente ou chamado que o usuário não enxerga |
| 409 | E-mail já cadastrado |
| 422 | Regra de negócio violada |
| 500 | Erro inesperado (registrado no log, sem detalhes internos na resposta) |

## Estrutura do projeto

```
helpdesk-api/
├── .github/workflows/ci.yml        # GitHub Actions: mvn -B verify
├── docs/adr/                       # Decisões de arquitetura (ADRs)
├── src/main/java/com/portfolio/helpdesk/
│   ├── HelpdeskApplication.java
│   ├── config/                     # SecurityConfig (regras de acesso), OpenApiConfig (Swagger)
│   ├── controller/                 # Recebem HTTP e delegam ao service (sem regra de negócio)
│   ├── service/                    # Casos de uso: AuthService, TicketService, CommentService
│   ├── domain/                     # Entidades e enums COM as regras (Ticket, TicketStatus…)
│   ├── repository/                 # Spring Data JPA + TicketSpecifications (filtros e visibilidade)
│   ├── dto/                        # Records de entrada e saída da API
│   ├── exception/                  # Exceções + GlobalExceptionHandler (formato padrão de erro)
│   └── security/                   # JwtService, JwtAuthenticationFilter, JwtProperties
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/               # V1…V5 (Flyway)
├── src/test/java/com/portfolio/helpdesk/
│   ├── domain/                     # Regras da entidade em Java puro
│   ├── service/                    # Mockito
│   ├── repository/                 # @DataJpaTest + PostgreSQL real
│   └── controller/                 # MockMvc + PostgreSQL real
├── Dockerfile                      # Build multi-stage (Maven → JRE)
├── docker-compose.yml              # API + PostgreSQL
└── pom.xml
```

O caminho de uma requisição, por exemplo `PATCH /api/tickets/1/status`:

1. O `JwtAuthenticationFilter` lê o token e identifica o usuário.
2. O `SecurityConfig` confere o perfil (`TECHNICIAN` ou `ADMIN`); se não bater, responde 403.
3. O `TicketController` valida o corpo e chama o service.
4. O `TicketService` busca o chamado e confere a visibilidade (404 se o usuário não enxerga).
5. O `Ticket.changeStatus()` valida a transição (422 se for inválida).
6. O `TicketService` grava o `StatusHistory` e devolve o `TicketResponse`.

## Banco de dados

O schema é controlado **só pelo Flyway**. O Hibernate fica em `ddl-auto: validate`: apenas confere se as entidades batem com o banco ([ADR 0002](docs/adr/0002-flyway-dono-do-schema.md)).

| Migration | O que faz |
|-----------|-----------|
| `V1` | Tabela `users` (e-mail único, `CHECK` no perfil) |
| `V2` | Usuários de demonstração |
| `V3` | Tabela `tickets` + índices dos filtros |
| `V4` | Tabela `status_history` (`ON DELETE CASCADE`) |
| `V5` | Tabela `comments` (`ON DELETE CASCADE`) |

```
users 1 ──── * tickets (customer_id)
users 1 ──── * tickets (technician_id, opcional)
tickets 1 ── * status_history ── * 1 users (changed_by_id)
tickets 1 ── * comments ──────── * 1 users (author_id)
```

O código e o banco estão em inglês ([ADR 0010](docs/adr/0010-nomes-em-ingles.md)):

| Especificação | Código |
|---------------|--------|
| `CLIENTE` / `TECNICO` / `ADMIN` | `CUSTOMER` / `TECHNICIAN` / `ADMIN` |
| `ABERTO` / `EM_ATENDIMENTO` / `RESOLVIDO` / `FECHADO` | `OPEN` / `IN_PROGRESS` / `RESOLVED` / `CLOSED` |
| `BAIXA` / `MEDIA` / `ALTA` | `LOW` / `MEDIUM` / `HIGH` |

## Testes e CI

```bash
mvn verify
```

Os testes de integração usam **Testcontainers**: um PostgreSQL de verdade sobe no Docker durante os testes, então o Docker precisa estar rodando ([ADR 0009](docs/adr/0009-testes-com-postgres-real.md)).

São **120 testes** em quatro níveis:

| Nível | Ferramentas | O que cobre |
|-------|-------------|-------------|
| Domínio | JUnit 5, AssertJ | As 16 combinações de status, regras do chamado fechado, atribuição, tempo de atendimento |
| Service | JUnit 5, Mockito | Todas as transições inválidas, visibilidade por perfil, histórico, comentários, login e cadastro |
| Repository | `@DataJpaTest` + Testcontainers | Specifications (visibilidade e filtros), paginação, `@EntityGraph`, ordenação, `ON DELETE CASCADE`, e-mail único |
| Controller | MockMvc + Testcontainers | Autorização por perfil (403/404), ciclo completo do chamado, erros padronizados, autenticação |

O workflow [`.github/workflows/ci.yml`](.github/workflows/ci.yml) roda `mvn -B verify` a cada push na `main` e em cada pull request.

## Decisões de arquitetura

Cada decisão importante tem um ADR curto em [`docs/adr/`](docs/adr/README.md):

| ADR | Decisão |
|-----|---------|
| [0001](docs/adr/0001-monolito-em-camadas.md) | Monolito organizado em camadas |
| [0002](docs/adr/0002-flyway-dono-do-schema.md) | Flyway é o único dono do schema |
| [0003](docs/adr/0003-autenticacao-jwt-stateless.md) | Autenticação JWT stateless com JJWT |
| [0004](docs/adr/0004-regras-no-dominio.md) | Regras do chamado na entidade; violações viram 422 |
| [0005](docs/adr/0005-autorizacao-em-duas-camadas.md) | Autorização em duas camadas; chamado invisível responde 404 |
| [0006](docs/adr/0006-listagem-com-specifications.md) | Listagem com Specifications, PageResponse próprio e EntityGraph |
| [0007](docs/adr/0007-tempo-de-atendimento-calculado.md) | Tempo de atendimento calculado, não armazenado |
| [0008](docs/adr/0008-formato-padrao-de-erro.md) | Formato padrão de erro próprio |
| [0009](docs/adr/0009-testes-com-postgres-real.md) | Testes de integração com PostgreSQL real |
| [0010](docs/adr/0010-nomes-em-ingles.md) | Código em inglês, documentação em português |

### Fora do escopo (próximos passos possíveis)

- Refresh token e logout (revogação de JWT).
- Gestão de usuários pelo admin (criar técnicos pela API, em vez do seed).
- Pausar o tempo de atendimento enquanto o chamado espera o cliente.
- Front-end.
