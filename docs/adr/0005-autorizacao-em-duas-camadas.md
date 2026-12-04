# ADR 0005 — Autorização em duas camadas; chamado invisível responde 404

**Status:** aceito

## Contexto

Existem dois tipos de regra de acesso:

1. **Perfil × ação** (não depende dos dados): só cliente abre chamado, só técnico ou admin muda status e atribui, só admin exclui.
2. **Visibilidade** (depende do chamado): cliente vê só os seus; técnico vê os atribuídos a ele e os não atribuídos; admin vê tudo.

## Decisão

- **Perfil × ação** fica nas regras de URL do `SecurityConfig` (`requestMatchers(...).hasRole(...)`). O mapa inteiro de permissões fica num só arquivo. Sem permissão → **403**.
- **Visibilidade** fica no domínio e no service:
  - `Ticket.isVisibleTo(user)` vale para operações num chamado específico;
  - `TicketSpecifications.visibleTo(user)` aplica a mesma regra como SQL na listagem, para a paginação e o total contarem só o que o usuário pode ver.
- Um chamado que o usuário não enxerga responde **404**, igual a um chamado inexistente.
- Quem enxerga o chamado pode editá-lo e comentar.

## Consequências

- Os controllers não têm nenhuma regra de acesso.
- O 404 não revela que um id existe. Um 403 confirmaria isso para quem tenta adivinhar ids.
- A regra de visibilidade está escrita duas vezes (Java e SQL). O risco de divergência é coberto por testes dos dois lados (`TicketServiceTest`, `TicketRepositoryTest` e `TicketAuthorizationIntegrationTest`).
- Preferimos as regras de URL a `@PreAuthorize` porque uma tabela única é mais fácil de ler. Com muitas regras finas, `@PreAuthorize` passaria a valer mais a pena.
