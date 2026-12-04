# ADR 0006 — Listagem com Specifications, PageResponse próprio e EntityGraph

**Status:** aceito

## Contexto

A listagem de chamados tem filtros opcionais (status, prioridade), paginação e a regra de visibilidade por perfil. Uma `@Query` com `(:status IS NULL OR ...)` funciona, mas fica difícil de ler e de estender a cada novo filtro.

## Decisão

- O `TicketRepository` estende `JpaSpecificationExecutor`. Cada condição é um método pequeno em `TicketSpecifications` (`hasStatus`, `hasPriority`, `visibleTo`), e o service junta só as necessárias com `.and()`.
- A resposta paginada usa um record próprio, `PageResponse` (`content, page, size, totalElements, totalPages`), em vez de serializar o `Page` do Spring, cujo formato JSON é detalhe interno e pode mudar.
- `@EntityGraph(attributePaths = {"customer", "technician"})` carrega os usuários na mesma consulta, evitando o problema N+1.
- O tamanho máximo de página é 50 (`spring.data.web.pageable.max-page-size`). O padrão é 20 itens, ordenados por `createdAt` decrescente.

## Consequências

- Um filtro novo é um método novo, sem reescrever consultas.
- O contrato JSON da paginação é estável e documentado.
- Uma página de 20 chamados custa 2 consultas (dados + contagem), não 41.
- Ordenar por campo inexistente (`?sort=foo`) ou mandar enum inválido (`?status=DONE`) vira **400** no formato padrão.
