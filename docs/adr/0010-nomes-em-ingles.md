# ADR 0010 — Código em inglês, documentação em português

**Status:** aceito

## Contexto

O domínio foi especificado em português (Usuário, Chamado, ABERTO, CLIENTE…). Código em inglês é o padrão de mercado e facilita a leitura por qualquer time. A documentação, porém, é para estudo do autor.

## Decisão

- Classes, métodos, tabelas, colunas, valores de enum, mensagens da API e commits ficam em **inglês**.
- README e ADRs ficam em **português**.
- Tradução do domínio:

  | Especificação | Código |
  |---------------|--------|
  | Usuario / Chamado / Comentario / HistoricoStatus | `User` / `Ticket` / `Comment` / `StatusHistory` |
  | CLIENTE / TECNICO / ADMIN | `CUSTOMER` / `TECHNICIAN` / `ADMIN` |
  | ABERTO / EM_ATENDIMENTO / RESOLVIDO / FECHADO | `OPEN` / `IN_PROGRESS` / `RESOLVED` / `CLOSED` |
  | BAIXA / MEDIA / ALTA | `LOW` / `MEDIUM` / `HIGH` |

- Os commits seguem Conventional Commits (`feat:`, `fix:`, `test:`, `docs:`, `build:`, `ci:`…), um por entrega lógica.

## Consequências

- Os valores que aparecem no JSON e nos filtros (`?status=OPEN`) estão em inglês. O README traz a tabela de tradução.
- O histórico do Git conta passo a passo como o projeto foi construído.
