<div align="center">

# 🎧 Helpdesk API

**API REST de chamados de suporte: clientes abrem, técnicos atendem e administradores acompanham tudo.**

[![CI](https://github.com/takezo-code/helpdesk-api/actions/workflows/ci.yml/badge.svg)](https://github.com/takezo-code/helpdesk-api/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot-4-6DB33F?logo=springboot&logoColor=white)
![Spring Security + JWT](https://img.shields.io/badge/Spring%20Security-JWT-6DB33F?logo=springsecurity&logoColor=white)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![Testcontainers](https://img.shields.io/badge/tested%20with-Testcontainers-2496ED?logo=docker&logoColor=white)

[Sobre](#-sobre-o-projeto) ·
[Funcionalidades](#-funcionalidades) ·
[Como rodar](#-como-rodar) ·
[API](#-explorando-a-api) ·
[Arquitetura](#-arquitetura) ·
[Decisões](#-decisões-técnicas) ·
[Testes](#-testes)

<img src="docs/screenshot.png" alt="Swagger UI da Helpdesk API: endpoints de chamados, comentários, autenticação e usuários" width="720">

</div>

---

## 📌 Sobre o projeto

Todo time de suporte precisa responder às mesmas perguntas: **quem abriu este chamado?**, **quem está
cuidando dele?**, **em que pé ele está?** e **quanto tempo levou para resolver?**

A Helpdesk API responde a essas perguntas. O cliente abre um chamado com título, descrição e
prioridade. Um técnico assume, conversa com o cliente por comentários e conduz o chamado até o fim.
Cada mudança de status fica registrada num histórico (de, para, quem e quando), e ao fechar a API
calcula o tempo total de atendimento.

O foco do projeto é **regra de negócio e segurança bem feitas**:

- um **ciclo de vida com transições validadas** (`OPEN → IN_PROGRESS → RESOLVED → CLOSED`, com reabertura), protegido dentro da própria entidade;
- **autenticação JWT** e **autorização por perfil**: cada perfil só faz o que pode e só enxerga os chamados que são seus;
- erros padronizados em todos os endpoints, inclusive os de segurança (401 e 403);
- schema versionado com Flyway, filtros com Specifications e listagem sem N+1;
- **120 testes** em quatro níveis, incluindo integração contra um PostgreSQL real;
- cada decisão importante registrada num [ADR](docs/adr/).

Roda inteiro com **um único comando** (`docker compose up`) e já sobe com um usuário de cada perfil para testar.

## ✨ Funcionalidades

| Módulo | O que faz | Regras de negócio |
|---|---|---|
| **Autenticação** | Cadastro e login com JWT; `GET /api/users/me` devolve o usuário logado | Senha com BCrypt. O cadastro público **sempre** cria um cliente, então ninguém vira admin pelo cadastro. Login errado responde a mesma mensagem para e-mail inexistente e senha errada |
| **Chamados** | CRUD com listagem paginada e filtros por status e prioridade | Só o **cliente** abre chamado; todo chamado nasce `OPEN` e sem técnico |
| **Status** | Muda o status do chamado | Só transições válidas: `OPEN → IN_PROGRESS → RESOLVED → CLOSED` e `RESOLVED → IN_PROGRESS` (reabertura). Qualquer outra responde `422` |
| **Atribuição** | Define o técnico responsável | Só usuários com perfil **técnico** podem ser atribuídos |
| **Comentários** | Conversa entre cliente e técnico dentro do chamado | Em ordem cronológica, com o autor de cada mensagem |
| **Histórico** | Linha do tempo das mudanças de status | Gravado automaticamente a cada mudança, na mesma transação |
| **Fechamento** | Encerra o chamado | Registra `closedAt` e calcula o **tempo total de atendimento**. Chamado fechado não aceita mais edição, status, atribuição nem comentários |
| **Perfis** | Cliente, técnico e admin | Cliente vê só os próprios chamados; técnico vê os atribuídos a ele e os sem técnico; admin vê tudo. Só técnico e admin mudam status e atribuem; só admin exclui |

## 🚀 Como rodar

### Pré-requisitos

| Para... | Você precisa de |
|---|---|
| Só **rodar** a aplicação | [Git](https://git-scm.com/) e [Docker](https://www.docker.com/products/docker-desktop/) |
| **Desenvolver** e rodar os testes | Os itens acima + **Java 21** e **Maven 3.9+** |

Não é preciso instalar Java nem PostgreSQL para rodar: o Docker compila o projeto e sobe o banco.

### 1. Clonar

```bash
git clone https://github.com/takezo-code/helpdesk-api.git
cd helpdesk-api
```

### 2. Subir tudo

```bash
docker compose up --build
```

Na primeira vez demora alguns minutos (o Maven baixa as dependências dentro do Docker). Quando aparecer
`Started HelpdeskApplication`, está pronto:

| O quê | Endereço |
|---|---|
| Documentação interativa (Swagger) | http://localhost:8080/swagger-ui.html |
| Health check | http://localhost:8080/actuator/health |

### 3. Usuários de exemplo

O banco já sobe com um usuário de cada perfil. A senha de todos é **`password123`**:

| E-mail | Perfil | O que pode fazer |
|---|---|---|
| `customer@helpdesk.com` | `CUSTOMER` | Abrir chamados, acompanhar e comentar os seus |
| `technician@helpdesk.com` | `TECHNICIAN` | Assumir chamados, mudar status, comentar |
| `admin@helpdesk.com` | `ADMIN` | Tudo, inclusive excluir chamados |

### Parar e recomeçar do zero

```bash
docker compose down      # para os containers e mantém os dados
docker compose down -v   # para e APAGA o banco: na próxima subida, os usuários de exemplo voltam
```

### Rodando pela IDE (para desenvolver)

```bash
docker compose up postgres   # sobe só o banco
```

Depois rode a classe `HelpdeskApplication` na IDE, ou `mvn spring-boot:run` no terminal.
Sem variáveis de ambiente, a aplicação conecta no PostgreSQL de `localhost:5433`. A porta é 5433
para não brigar com outro PostgreSQL local na 5432.

### Variáveis de ambiente

Nenhuma senha fica fixa no código: tudo vem de variáveis de ambiente, com um padrão para rodar localmente.

| Variável | Padrão | Para que serve |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5433/helpdesk` | Endereço do banco |
| `DB_USERNAME` | `helpdesk` | Usuário do banco |
| `DB_PASSWORD` | `helpdesk` | Senha do banco |
| `JWT_SECRET` | segredo de desenvolvimento | Chave que assina os tokens (mínimo de 32 caracteres). **Troque em produção** |
| `JWT_EXPIRATION` | `2h` | Validade do token |

## 🔌 Explorando a API

A forma mais fácil é o **Swagger** (http://localhost:8080/swagger-ui.html), onde dá para testar cada
endpoint no navegador. Como quase tudo exige login, o primeiro passo é sempre pegar um token.

### Passo a passo no Swagger: o ciclo completo de um chamado

**1. Login como cliente.** Em `POST /api/auth/login`, clique em *Try it out* e envie:

```json
{ "email": "customer@helpdesk.com", "password": "password123" }
```

Copie o `token` da resposta, clique no botão **Authorize** 🔒 no topo da página e cole o token.
A partir daí o Swagger envia `Authorization: Bearer <token>` em todas as chamadas.

**2. Abrir um chamado.** Em `POST /api/tickets`:

```json
{
  "title": "VPN não conecta",
  "description": "Desde hoje cedo a VPN recusa minha senha.",
  "priority": "HIGH"
}
```

A resposta é `201 Created`, com o chamado em `OPEN` e `"technician": null`.

**3. Trocar para o técnico.** Faça login com `technician@helpdesk.com`, clique em **Authorize → Logout**
e cole o novo token. Em `GET /api/tickets?status=OPEN` o chamado aparece, porque ainda não tem técnico.

**4. Assumir e atender.** Em sequência:

| Endpoint | Corpo |
|---|---|
| `PATCH /api/tickets/1/technician` | `{ "technicianId": 2 }` |
| `PATCH /api/tickets/1/status` | `{ "status": "IN_PROGRESS" }` |
| `POST /api/tickets/1/comments` | `{ "text": "Resetei sua senha da VPN, pode testar?" }` |
| `PATCH /api/tickets/1/status` | `{ "status": "RESOLVED" }` |
| `PATCH /api/tickets/1/status` | `{ "status": "CLOSED" }` |

**5. Ver o resultado.** O fechamento devolve o tempo de atendimento, e `GET /api/tickets/1/history`
mostra a linha do tempo:

```json
[
  { "fromStatus": "OPEN",        "toStatus": "IN_PROGRESS", "changedBy": { "id": 2, "name": "Technician Demo" }, "changedAt": "2026-12-04T04:11:31.834829" },
  { "fromStatus": "IN_PROGRESS", "toStatus": "RESOLVED",    "changedBy": { "id": 2, "name": "Technician Demo" }, "changedAt": "2026-12-04T04:11:32.016928" },
  { "fromStatus": "RESOLVED",    "toStatus": "CLOSED",      "changedBy": { "id": 2, "name": "Technician Demo" }, "changedAt": "2026-12-04T04:11:32.099036" }
]
```

**6. Ver as regras funcionando.** Tente fazer o que não pode:

| Tente... | Resposta |
|---|---|
| Comentar no chamado fechado | `422` *Ticket 1 is closed and cannot be changed* |
| Logado como cliente, mudar o status | `403` *Access denied* |
| Mudar um chamado `OPEN` direto para `CLOSED` | `422` *Invalid status transition: OPEN -> CLOSED* |
| Logado como outro cliente, abrir `GET /api/tickets/1` | `404` *Ticket not found: 1* |
| Chamar qualquer endpoint sem token | `401` *Authentication required* |

### Endpoints

| Recurso | Endpoints | Quem pode |
|---|---|---|
| Autenticação | `POST /api/auth/register` · `POST /api/auth/login` | Público |
| Usuário logado | `GET /api/users/me` | Todos |
| Chamados | `POST /api/tickets` | Cliente |
| | `GET /api/tickets` · `GET` `PUT /api/tickets/{id}` | Todos ¹ |
| | `DELETE /api/tickets/{id}` | Admin |
| Status e atribuição | `PATCH /api/tickets/{id}/status` · `PATCH /api/tickets/{id}/technician` | Técnico e admin ¹ |
| Comentários | `GET` `POST /api/tickets/{id}/comments` | Todos ¹ |
| Histórico | `GET /api/tickets/{id}/history` | Todos ¹ |

¹ Só nos chamados que o usuário **enxerga**: o cliente, os que ele abriu; o técnico, os atribuídos a
ele e os sem técnico; o admin, todos. Um chamado que o usuário não enxerga responde `404`, igual a um
que não existe, para não revelar que aquele id existe ([ADR 0005](docs/adr/0005-autorizacao-em-duas-camadas.md)).

A listagem é paginada, ordenável e filtrável:
`GET /api/tickets?status=OPEN&priority=HIGH&page=0&size=20&sort=createdAt,desc` (máximo de 50 por página).

```json
{
  "content": [
    {
      "id": 1,
      "title": "VPN não conecta",
      "description": "Desde hoje cedo a VPN recusa minha senha.",
      "priority": "HIGH",
      "status": "OPEN",
      "customer": { "id": 3, "name": "Customer Demo" },
      "technician": null,
      "createdAt": "2026-12-04T04:11:31.397661",
      "updatedAt": "2026-12-04T04:11:31.397661",
      "closedAt": null,
      "totalServiceMinutes": null
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

### Erros

Todos os erros seguem o mesmo formato, inclusive os 401 e 403 do Spring Security. Assim qualquer
cliente trata erro de um jeito só ([ADR 0008](docs/adr/0008-formato-padrao-de-erro.md)):

```json
// 400: campos inválidos, com a mensagem de cada campo
{
  "timestamp": "2026-12-04T04:11:32.676Z",
  "status": 400,
  "message": "Validation failed",
  "path": "/api/tickets",
  "fieldErrors": [{ "field": "title", "message": "must not be blank" }]
}

// 422: regra de negócio violada
{
  "timestamp": "2026-12-04T04:11:32.508Z",
  "status": 422,
  "message": "Invalid status transition: OPEN -> CLOSED",
  "path": "/api/tickets/2/status",
  "fieldErrors": []
}
```

| Status | Quando |
|---|---|
| `200 OK` / `201 Created` / `204 No Content` | Leitura, criação (com header `Location`) e exclusão |
| `400 Bad Request` | Campo inválido, JSON malformado, valor de enum, filtro ou ordenação inválidos |
| `401 Unauthorized` | Sem token, token inválido ou expirado, e-mail ou senha errados |
| `403 Forbidden` | O perfil não pode fazer aquela ação |
| `404 Not Found` | Recurso inexistente, ou chamado que o usuário não enxerga |
| `409 Conflict` | E-mail já cadastrado |
| `422 Unprocessable Content` | Regra de negócio: transição inválida, chamado fechado, atribuição a quem não é técnico |

## 🧱 Arquitetura

**Monolito em camadas** ([ADR 0001](docs/adr/0001-monolito-em-camadas.md)). Para o tamanho deste
domínio é a arquitetura mais simples que resolve bem; microsserviços só trariam custo (rede, deploy,
consistência) sem benefício.

```
                Swagger  ·  curl  ·  qualquer cliente HTTP
                             │  HTTP + JSON + Bearer token
                             ▼
┌───────────────────────────────────────────────────────────────────┐
│ Security     JwtAuthenticationFilter identifica o usuário;        │
│              SecurityConfig confere o perfil (401 / 403).         │
├───────────────────────────────────────────────────────────────────┤
│ Controller   recebe a requisição, valida o formato (@Valid),      │
│              devolve o status HTTP certo. Trabalha só com DTOs.   │
├───────────────────────────────────────────────────────────────────┤
│ Service      casos de uso e @Transactional: busca, confere a      │
│              visibilidade (404), chama a regra, grava o histórico.│
├───────────────────────────────────────────────────────────────────┤
│ Domain       Ticket e TicketStatus guardam as regras:             │
│              transições, chamado fechado, atribuição (422).       │
├───────────────────────────────────────────────────────────────────┤
│ Repository   Spring Data JPA, Specifications para filtros e       │
│              visibilidade, @EntityGraph contra N+1.               │
└───────────────────────────────┬───────────────────────────────────┘
                                ▼
              PostgreSQL 17  ←  schema versionado pelo Flyway
```

Erros de qualquer camada, inclusive da segurança, viram o mesmo JSON num único lugar: o `GlobalExceptionHandler`.

### Modelo de dados

```mermaid
erDiagram
    USERS ||--o{ TICKETS : "abre (customer)"
    USERS |o--o{ TICKETS : "atende (technician)"
    TICKETS ||--o{ STATUS_HISTORY : "registra"
    TICKETS ||--o{ COMMENTS : "recebe"
    USERS ||--o{ STATUS_HISTORY : "muda"
    USERS ||--o{ COMMENTS : "escreve"

    USERS {
        bigint id PK
        varchar name
        varchar email "único"
        varchar password "hash BCrypt"
        varchar role "CUSTOMER | TECHNICIAN | ADMIN"
    }
    TICKETS {
        bigint id PK
        varchar title
        varchar description
        varchar priority "LOW | MEDIUM | HIGH"
        varchar status "OPEN | IN_PROGRESS | RESOLVED | CLOSED"
        bigint customer_id FK
        bigint technician_id FK "opcional"
        timestamp created_at
        timestamp updated_at
        timestamp closed_at
    }
    STATUS_HISTORY {
        bigint id PK
        bigint ticket_id FK "ON DELETE CASCADE"
        varchar from_status
        varchar to_status
        bigint changed_by_id FK
        timestamp changed_at
    }
    COMMENTS {
        bigint id PK
        bigint ticket_id FK "ON DELETE CASCADE"
        bigint author_id FK
        varchar text
        timestamp created_at
    }
```

Repare no que **não** está nas tabelas: o tempo de atendimento. Ele é calculado a partir de
`created_at` e `closed_at`, para nunca existirem duas versões da mesma informação
([ADR 0007](docs/adr/0007-tempo-de-atendimento-calculado.md)).

### Estrutura de pastas

```
src/main/java/com/portfolio/helpdesk
├── config/        SecurityConfig (todas as regras de acesso num lugar), OpenApiConfig (Swagger)
├── controller/    Auth, User, Ticket e Comment: recebem HTTP e delegam ao service
├── service/       AuthService, TicketService, CommentService: casos de uso e transações
├── domain/        User, Ticket, Comment, StatusHistory e os enums, COM as regras de negócio
├── repository/    Spring Data JPA + TicketSpecifications (filtros e visibilidade)
├── dto/           records de entrada e saída da API
├── exception/     exceções de negócio + GlobalExceptionHandler (formato padrão de erro)
└── security/      JwtService, JwtAuthenticationFilter, JwtProperties

src/main/resources
├── db/migration/  V1 a V5: tabelas e usuários de exemplo (Flyway)
└── application.yml

docs/adr/          as decisões de arquitetura
```

## 🧠 Decisões técnicas

As decisões mais importantes estão registradas como **ADRs** (*Architecture Decision Records*) em
[`docs/adr/`](docs/adr/). Cada um explica o contexto, a decisão e as consequências.

| # | Decisão | Por quê |
|---|---|---|
| [0001](docs/adr/0001-monolito-em-camadas.md) | Monolito em camadas | Simples para o tamanho do domínio e fácil de navegar: cada pacote tem um papel só |
| [0002](docs/adr/0002-flyway-dono-do-schema.md) | Flyway + `ddl-auto: validate` | Schema versionado e igual em todos os ambientes; o Hibernate só confere, não altera |
| [0003](docs/adr/0003-autenticacao-jwt-stateless.md) | JWT stateless com JJWT; cadastro só cria cliente | Sem sessão no servidor, fluxo visível em poucas classes, e ninguém vira admin pelo cadastro |
| [0004](docs/adr/0004-regras-no-dominio.md) | Regras do chamado na entidade; violação vira `422` | É impossível deixar um chamado num estado inválido, venha a chamada de onde vier |
| [0005](docs/adr/0005-autorizacao-em-duas-camadas.md) | Perfil no `SecurityConfig`, visibilidade no domínio; invisível vira `404` | Cada regra fica onde faz sentido, e a API não revela que um chamado de outra pessoa existe |
| [0006](docs/adr/0006-listagem-com-specifications.md) | Specifications, `PageResponse` próprio e `@EntityGraph` | Filtros combináveis, JSON de paginação estável e 2 consultas por página em vez de 41 |
| [0007](docs/adr/0007-tempo-de-atendimento-calculado.md) | Tempo de atendimento calculado, não armazenado | Uma única fonte da verdade: nunca fica inconsistente com as datas |
| [0008](docs/adr/0008-formato-padrao-de-erro.md) | Formato de erro próprio, inclusive para 401 e 403 | Todo erro sai igual, até os que o Spring Security gera antes do controller |
| [0009](docs/adr/0009-testes-com-postgres-real.md) | Testes de integração com PostgreSQL real | `CHECK`, `UNIQUE`, `ON DELETE CASCADE` e o SQL das Specifications só são confiáveis no banco de verdade |
| [0010](docs/adr/0010-nomes-em-ingles.md) | Código em inglês, documentação em português | Padrão de mercado no código; documentação na língua de quem estuda |

Outras escolhas que valem destacar:

| Escolha | Por quê |
|---|---|
| Entidades sem setters públicos | O chamado só muda por métodos com significado (`changeStatus`, `assignTechnician`), nunca campo a campo |
| Histórico gravado na mesma transação da mudança | Ou o status muda e o histórico é gravado, ou nenhum dos dois |
| A regra de visibilidade existe em Java e em SQL | `isVisibleTo` para um chamado; `visibleTo` na listagem, para a paginação contar só o que o usuário vê. Os dois lados são testados |
| Os erros 401 e 403 passam pelo mesmo handler | O `SecurityConfig` repassa ao `GlobalExceptionHandler`, sem JSON escrito à mão |
| DTOs com `record`, separados das entidades | O contrato da API não muda quando a tabela muda, e o hash da senha nunca sai do servidor |
| `open-in-view: false` | Nenhuma consulta escondida acontecendo na camada web |
| Segredo do JWT por variável de ambiente | O valor do código serve só para desenvolvimento |
| Dockerfile multi-stage, usuário sem root | Imagem final só com o JRE (menor) e mais segura |

## 🧪 Testes

Requer **Java 21**, **Maven** e o **Docker rodando** (os testes de integração sobem um PostgreSQL de verdade).

```bash
mvn verify                       # todos os testes
mvn test -Dtest='*ServiceTest'   # só um grupo
```

São **120 testes**, e cada regra é testada em mais de um nível:

| Nível | Classes | O que garante | Precisa de |
|---|---|---|---|
| Unitário puro | `TicketStatusTest`, `TicketTest` | As 16 combinações de status, chamado fechado, atribuição e tempo de atendimento, sem Spring nem mocks | nada |
| Unitário | `TicketServiceTest`, `CommentServiceTest`, `AuthServiceTest`, `JwtServiceTest` | Todas as transições inválidas, visibilidade por perfil, histórico, login e token, com o repository simulado (Mockito) | nada |
| Repository | `TicketRepositoryTest`, `UserRepositoryTest` | O SQL das Specifications, paginação, `@EntityGraph` sem N+1, `ON DELETE CASCADE` e e-mail único, contra um **PostgreSQL real** | Docker |
| Autorização | `TicketAuthorizationIntegrationTest` | O que cada perfil pode fazer (`403`) e enxergar (`404`), com os filtros de segurança reais | Docker |
| Integração | `TicketWorkflowIntegrationTest`, `TicketControllerIntegrationTest`, `AuthControllerIntegrationTest` | A aplicação inteira via HTTP (MockMvc): ciclo completo do chamado, erros padronizados e autenticação | Docker |

O **GitHub Actions** roda o build e todos os testes a cada push e pull request ([workflow](.github/workflows/ci.yml)).

## 🛠️ Tecnologias

| Camada | Tecnologias |
|---|---|
| Linguagem e framework | Java 21, Spring Boot 4 (Web MVC, Data JPA, Validation, Actuator) |
| Segurança | Spring Security, JWT (JJWT), BCrypt |
| Banco de dados | PostgreSQL 17, Flyway, Hibernate |
| Documentação da API | springdoc-openapi (Swagger UI) |
| Testes | JUnit 5, Mockito, AssertJ, MockMvc, Testcontainers |
| Infraestrutura | Docker (multi-stage), Docker Compose, GitHub Actions |

## 🔭 O que eu mudaria se este projeto crescesse?

Hoje o projeto atende **um time de suporte pequeno** e **alguns milhares de chamados**. As escolhas acima
foram conscientes para esse tamanho; é isto que eu mudaria se ele crescesse:

| Se crescesse para... | Problema que apareceria | O que eu faria |
|---|---|---|
| **Vários times e empresas** | Todo técnico enxerga todo chamado sem dono, de qualquer cliente | Coluna `team_id` / `organization_id` nos chamados e usuários, e a visibilidade filtrando também por time |
| **Sessões longas** | O JWT não pode ser revogado antes de expirar: um token vazado vale até o fim ([ADR 0003](docs/adr/0003-autenticacao-jwt-stateless.md)) | Token de acesso curto + refresh token guardado no banco, com logout que invalida o refresh |
| **Gestão de pessoas** | Técnicos e admins só existem pelo seed da migration | Endpoints de administração de usuários (criar técnico, trocar perfil, desativar) e troca de senha |
| **Prazos de atendimento (SLA)** | Não há meta de tempo nem alerta de chamado parado | Prazo por prioridade, campo de vencimento e um job agendado que sinaliza os atrasados |
| **Métricas de verdade** | O tempo de atendimento conta também o tempo esperando o cliente ([ADR 0007](docs/adr/0007-tempo-de-atendimento-calculado.md)) | Status "aguardando cliente" que pausa o relógio, somando os intervalos do histórico |
| **Edição simultânea** | Dois técnicos mudando o mesmo chamado: a última gravação vence sem aviso | Optimistic locking com `@Version` e resposta `409 Conflict` |
| **Listas muito grandes** | Paginação por `OFFSET` fica lenta nas últimas páginas | Paginação por cursor (keyset) e índice composto `(status, created_at)` |
| **Avisos ao cliente** | O cliente precisa abrir a API para saber se o chamado andou | Notificação por e-mail a cada comentário ou mudança de status, fora da transação principal |
| **Produção de verdade** | Sem visibilidade do que acontece depois do deploy | Logs estruturados, métricas com Micrometer + Prometheus (o Actuator já está no projeto) e alertas |

## 👤 Autor

Feito por **Thales Ribeiro**, desenvolvido com o apoio do Claude Code como forma de estudar a estrutura de um projeto Spring Boot completo. Revisei e estudo cada decisão registrada nos ADRs.

[![GitHub](https://img.shields.io/badge/GitHub-takezo--code-181717?logo=github)](https://github.com/takezo-code)
