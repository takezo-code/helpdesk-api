# Helpdesk API

API REST de um sistema de chamados (helpdesk): clientes abrem chamados, técnicos atendem e administradores acompanham tudo.

> 🚧 Em construção — projeto de portfólio desenvolvido em fases.

## Stack

- Java 21 + Spring Boot 4.2 (Maven)
- Spring Web, Spring Data JPA, Bean Validation
- Spring Security + JWT (biblioteca JJWT), senhas com BCrypt
- PostgreSQL 17 + Flyway (migrations versionadas)
- Spring Boot Actuator e springdoc-openapi (Swagger)
- Docker e Docker Compose
- Testes: JUnit 5 + Testcontainers

## Como rodar

Pré-requisito: apenas **Docker** instalado.

```bash
docker compose up --build
```

Isso sobe dois containers:

| Serviço    | Porta no seu PC | O que é                         |
|------------|-----------------|---------------------------------|
| `postgres` | 5433            | Banco de dados PostgreSQL       |
| `app`      | 8080            | A API (compilada dentro do Docker) |

Depois de subir:

- Health check: <http://localhost:8080/actuator/health> → `{"status":"UP"}`
- Swagger UI: <http://localhost:8080/swagger-ui.html>

## Autenticação

A API usa **JWT** e não guarda sessão: cada requisição precisa enviar o token.

1. Faça login (ou cadastre-se em `POST /api/auth/register`, que sempre cria um `CUSTOMER`):

   ```bash
   curl -X POST http://localhost:8080/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"email": "admin@helpdesk.com", "password": "password123"}'
   ```

2. Envie o `token` da resposta no cabeçalho das próximas chamadas:

   ```bash
   curl http://localhost:8080/api/users/me -H "Authorization: Bearer <token>"
   ```

No Swagger, clique em **Authorize** e cole só o token.

### Usuários de demonstração

Criados pela migration `V2` (senha de todos: `password123`):

| E-mail                    | Perfil       |
|---------------------------|--------------|
| `admin@helpdesk.com`      | `ADMIN`      |
| `technician@helpdesk.com` | `TECHNICIAN` |
| `customer@helpdesk.com`   | `CUSTOMER`   |

### Endpoints

| Método | Rota                           | Perfis                | O que faz                            |
|--------|--------------------------------|-----------------------|--------------------------------------|
| POST   | `/api/auth/register`           | Público               | Cria uma conta de cliente            |
| POST   | `/api/auth/login`              | Público               | Devolve o JWT                        |
| GET    | `/api/users/me`                | Todos                 | Dados do usuário logado              |
| POST   | `/api/tickets`                 | `CUSTOMER`            | Abre um chamado (status `OPEN`)      |
| GET    | `/api/tickets`                 | Todos ¹               | Lista paginada, com filtros          |
| GET    | `/api/tickets/{id}`            | Todos ¹               | Detalhe de um chamado                |
| PUT    | `/api/tickets/{id}`            | Todos ¹               | Edita título, descrição e prioridade |
| PATCH  | `/api/tickets/{id}/status`     | `TECHNICIAN`, `ADMIN` ¹ | Muda o status (transições validadas) |
| PATCH  | `/api/tickets/{id}/technician` | `TECHNICIAN`, `ADMIN` ¹ | Atribui um técnico                 |
| GET    | `/api/tickets/{id}/history`    | Todos ¹               | Histórico de mudanças de status      |
| POST   | `/api/tickets/{id}/comments`   | Todos ¹               | Adiciona um comentário               |
| GET    | `/api/tickets/{id}/comments`   | Todos ¹               | Lista os comentários                 |
| DELETE | `/api/tickets/{id}`            | `ADMIN`               | Exclui um chamado                    |

¹ Somente nos chamados que o usuário **enxerga**:

| Perfil       | Enxerga                                              |
|--------------|------------------------------------------------------|
| `CUSTOMER`   | Só os chamados que ele abriu                         |
| `TECHNICIAN` | Os atribuídos a ele e os ainda não atribuídos        |
| `ADMIN`      | Todos                                                |

- Perfil sem permissão para a ação → **403** (`Access denied`).
- Chamado que o usuário não enxerga → **404**, igual a um chamado inexistente, para não revelar que o id existe.

### Regras do chamado

```
OPEN ──► IN_PROGRESS ──► RESOLVED ──► CLOSED
              ▲              │
              └──────────────┘  (reabertura)
```

- Qualquer outra transição (ex.: `OPEN → CLOSED`) é recusada com **422**.
- Chamado `CLOSED` não aceita edição, mudança de status, atribuição nem comentários (**422**).
- Só usuários com perfil `TECHNICIAN` podem ser atribuídos (**422** para outros perfis, **404** se o usuário não existe).
- Toda mudança de status grava um registro no histórico (de, para, quem, quando).
- Ao fechar, o chamado ganha `closedAt` e `totalServiceMinutes` (minutos entre abertura e fechamento).

### Listagem com filtros e paginação

```
GET /api/tickets?status=OPEN&priority=HIGH&page=0&size=10&sort=createdAt,desc
```

| Parâmetro  | Valores                                        | Padrão           |
|------------|------------------------------------------------|------------------|
| `status`   | `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`    | todos            |
| `priority` | `LOW`, `MEDIUM`, `HIGH`                        | todas            |
| `page`     | número da página, começando em 0               | `0`              |
| `size`     | itens por página (máximo 50)                   | `20`             |
| `sort`     | `campo,asc` ou `campo,desc`                    | `createdAt,desc` |

Resposta:

```json
{
  "content": [ { "id": 1, "title": "VPN fora do ar", "status": "OPEN", "...": "..." } ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1
}
```

### Formato padrão de erro

Todo erro tem o mesmo formato:

```json
{
  "timestamp": "2026-12-04T03:30:38.998Z",
  "status": 400,
  "message": "Validation failed",
  "path": "/api/auth/register",
  "fieldErrors": [{ "field": "email", "message": "must be a well-formed email address" }]
}
```

### Rodando a API pela IDE

Suba só o banco e rode a aplicação localmente (precisa de JDK 21):

```bash
docker compose up -d postgres
mvn spring-boot:run
```

## Testes

```bash
mvn verify
```

Os testes de integração usam **Testcontainers**: um PostgreSQL de verdade é criado no Docker durante os testes, então o Docker precisa estar rodando.

São 120 testes, em quatro níveis:

| Nível | Ferramentas | O que cobre | Classes |
|-------|-------------|-------------|---------|
| Unitário (domínio) | JUnit 5, AssertJ | As 16 combinações de status, regras do chamado fechado, atribuição, tempo de atendimento | `TicketStatusTest`, `TicketTest` |
| Unitário (service) | JUnit 5, Mockito | Todas as regras e transições inválidas, visibilidade por perfil, histórico, login e cadastro | `TicketServiceTest`, `CommentServiceTest`, `AuthServiceTest`, `JwtServiceTest` |
| Repository | `@DataJpaTest` + Testcontainers | Specifications (visibilidade e filtros), paginação, `@EntityGraph`, ordenação, `ON DELETE CASCADE`, e-mail único | `TicketRepositoryTest`, `UserRepositoryTest` |
| Controller | MockMvc + Testcontainers | Autorização por perfil (403/404), fluxo completo do chamado, erros padronizados, autenticação | `TicketAuthorizationIntegrationTest`, `TicketWorkflowIntegrationTest`, `TicketControllerIntegrationTest`, `AuthControllerIntegrationTest` |

### Integração contínua

O workflow [`.github/workflows/ci.yml`](.github/workflows/ci.yml) roda `mvn -B verify` (compilação + todos os testes) a cada push na `main` e em cada pull request.

## Banco de dados

O esquema é controlado **só pelo Flyway** (`src/main/resources/db/migration`). O Hibernate está em `ddl-auto: validate`: ele apenas confere se as entidades batem com o banco, nunca altera tabelas.

| Migration | O que faz                 |
|-----------|---------------------------|
| `V1`      | Cria a tabela `users`     |
| `V2`      | Insere os usuários de demonstração |
| `V3`      | Cria a tabela `tickets` e índices para os filtros |
| `V4`      | Cria a tabela `status_history` |
| `V5`      | Cria a tabela `comments` |

> Os nomes no código e no banco estão em inglês:
> perfis `CLIENTE/TECNICO/ADMIN` → `CUSTOMER/TECHNICIAN/ADMIN`;
> status `ABERTO/EM_ATENDIMENTO/RESOLVIDO/FECHADO` → `OPEN/IN_PROGRESS/RESOLVED/CLOSED`;
> prioridades `BAIXA/MEDIA/ALTA` → `LOW/MEDIUM/HIGH`.

## Roadmap

- [x] Fase 1 — Esqueleto (projeto, Docker Compose, Flyway, health, README)
- [x] Fase 2 — Usuário e autenticação JWT
- [x] Fase 3 — CRUD de chamados (DTOs, validação, paginação, erros padronizados)
- [x] Fase 4 — Status, atribuição, comentários e histórico
- [x] Fase 5 — Autorização por perfil
- [x] Fase 6 — Testes completos e GitHub Actions
- [ ] Fase 7 — README final e ADRs
