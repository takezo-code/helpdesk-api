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

| Método | Rota                  | Acesso      | O que faz                       |
|--------|-----------------------|-------------|---------------------------------|
| POST   | `/api/auth/register`  | Público     | Cria uma conta de cliente       |
| POST   | `/api/auth/login`     | Público     | Devolve o JWT                   |
| GET    | `/api/users/me`       | Autenticado | Dados do usuário logado         |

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

Os testes usam **Testcontainers**: um PostgreSQL de verdade é criado no Docker durante os testes, então o Docker precisa estar rodando.

## Banco de dados

O esquema é controlado **só pelo Flyway** (`src/main/resources/db/migration`). O Hibernate está em `ddl-auto: validate`: ele apenas confere se as entidades batem com o banco, nunca altera tabelas.

| Migration | O que faz                 |
|-----------|---------------------------|
| `V1`      | Cria a tabela `users`     |
| `V2`      | Insere os usuários de demonstração |

> Os nomes no código e no banco estão em inglês. Os perfis `CLIENTE`, `TECNICO` e `ADMIN` viram `CUSTOMER`, `TECHNICIAN` e `ADMIN`.

## Roadmap

- [x] Fase 1 — Esqueleto (projeto, Docker Compose, Flyway, health, README)
- [x] Fase 2 — Usuário e autenticação JWT
- [ ] Fase 3 — CRUD de chamados (DTOs, validação, paginação, erros padronizados)
- [ ] Fase 4 — Status, atribuição, comentários e histórico
- [ ] Fase 5 — Autorização por perfil
- [ ] Fase 6 — Testes completos e GitHub Actions
- [ ] Fase 7 — README final e ADRs
