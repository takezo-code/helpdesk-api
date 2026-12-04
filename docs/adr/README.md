# Architecture Decision Records (ADRs)

Um ADR registra **uma decisão importante**: o contexto, o que foi decidido e as consequências. Quando havia mais de um caminho razoável, ficou registrado por que o mais simples foi escolhido.

| ADR | Decisão |
|-----|---------|
| [0001](0001-monolito-em-camadas.md) | Monolito organizado em camadas |
| [0002](0002-flyway-dono-do-schema.md) | Flyway é o único dono do schema |
| [0003](0003-autenticacao-jwt-stateless.md) | Autenticação JWT stateless com JJWT |
| [0004](0004-regras-no-dominio.md) | Regras do chamado na entidade; violações viram 422 |
| [0005](0005-autorizacao-em-duas-camadas.md) | Autorização em duas camadas; chamado invisível responde 404 |
| [0006](0006-listagem-com-specifications.md) | Listagem com Specifications, PageResponse próprio e EntityGraph |
| [0007](0007-tempo-de-atendimento-calculado.md) | Tempo de atendimento calculado, não armazenado |
| [0008](0008-formato-padrao-de-erro.md) | Formato padrão de erro próprio com @RestControllerAdvice |
| [0009](0009-testes-com-postgres-real.md) | Testes de integração com PostgreSQL real (Testcontainers) |
| [0010](0010-nomes-em-ingles.md) | Código em inglês, documentação em português |
