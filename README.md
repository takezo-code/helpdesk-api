# Helpdesk API

API REST de um sistema de chamados (helpdesk): clientes abrem chamados, técnicos atendem e administradores acompanham tudo.

> 🚧 Em construção — projeto de portfólio desenvolvido em fases.

## Stack

- Java 21 + Spring Boot 4.2 (Maven)
- Spring Web, Spring Data JPA, Bean Validation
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

> Os nomes no código e no banco estão em inglês. Os perfis `CLIENTE`, `TECNICO` e `ADMIN` viram `CUSTOMER`, `TECHNICIAN` e `ADMIN`.

## Roadmap

- [x] Fase 1 — Esqueleto (projeto, Docker Compose, Flyway, health, README)
- [ ] Fase 2 — Usuário e autenticação JWT
- [ ] Fase 3 — CRUD de chamados (DTOs, validação, paginação, erros padronizados)
- [ ] Fase 4 — Status, atribuição, comentários e histórico
- [ ] Fase 5 — Autorização por perfil
- [ ] Fase 6 — Testes completos e GitHub Actions
- [ ] Fase 7 — README final e ADRs
