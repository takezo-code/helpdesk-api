# ADR 0004 — Regras do chamado ficam na entidade; violações viram 422

**Status:** aceito

## Contexto

O chamado tem regras: transições de status válidas, chamado fechado imutável e atribuição só para técnicos. Se essas regras ficassem espalhadas nos services, seria fácil algum caminho do código esquecer uma validação.

## Decisão

- O enum `TicketStatus` sabe para onde cada status pode ir (`canTransitionTo`):
  `OPEN → IN_PROGRESS → RESOLVED → CLOSED` e `RESOLVED → IN_PROGRESS` (reabertura).
- A entidade `Ticket` não tem setters públicos. Ela só muda por métodos com significado de negócio (`changeStatus`, `assignTechnician`, `updateDetails`), e todos chamam `ensureNotClosed()`.
- O construtor de `Comment` também verifica se o chamado está fechado.
- O service apenas coordena: busca a entidade, chama o método de negócio e grava o histórico na mesma transação.
- Toda violação estende `BusinessRuleException` e vira **HTTP 422** (*Unprocessable Content*). O **400** fica reservado para dados mal formados (validação, JSON inválido).

## Consequências

- É impossível colocar um chamado num estado inválido, venha a chamada de onde vier.
- As regras são testadas em Java puro (`TicketTest`, `TicketStatusTest`), sem Spring nem mocks.
- O cliente da API distingue "mandei errado" (400) de "a regra não deixa" (422).
- A entidade depende das classes de exceção. Foi aceito para manter o código simples.
