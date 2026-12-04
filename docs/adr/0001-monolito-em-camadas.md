# ADR 0001 — Monolito organizado em camadas

**Status:** aceito

## Contexto

O projeto é uma API de helpdesk para portfólio de um desenvolvedor Java júnior. O objetivo é código simples de ler e estudar, não escala. Microsserviços, filas e cache trariam complexidade operacional sem benefício real aqui.

## Decisão

Uma única aplicação Spring Boot, organizada em camadas por pacote:

| Pacote       | Responsabilidade |
|--------------|------------------|
| `controller` | Recebe HTTP, valida o corpo (`@Valid`) e delega. Nenhuma regra de negócio. |
| `service`    | Casos de uso: busca dados, chama as regras do domínio, controla a transação, converte para DTO. |
| `domain`     | Entidades JPA e enums **com as regras de negócio** (ver [ADR 0004](0004-regras-no-dominio.md)). |
| `repository` | Acesso ao banco (Spring Data JPA) e Specifications. |
| `dto`        | Records de entrada e saída da API. |
| `exception`  | Exceções e o tratamento global de erros. |
| `security`   | JWT: geração, leitura e filtro. |
| `config`     | Configurações do Spring (segurança, Swagger). |

Os DTOs são **records** separados das entidades.

## Consequências

- Fácil de rodar (`docker compose up`) e de navegar: cada pacote tem um papel só.
- Mudanças no banco não quebram o contrato da API, porque a API só expõe DTOs.
- Os pacotes `dto` e `security` não estavam na lista inicial de camadas. Foram criados para não misturar records da API e classes de JWT com o resto.
- Se um dia precisar escalar partes separadamente, as camadas já deixam as fronteiras claras.
