# ADR 0002 — Flyway é o único dono do schema

**Status:** aceito

## Contexto

O Hibernate consegue criar e alterar tabelas sozinho (`ddl-auto: update`). É prático no começo, mas as mudanças não ficam registradas, não podem ser revisadas e podem fazer coisas inesperadas em produção.

## Decisão

- Todo o schema nasce de **migrations SQL versionadas** em `src/main/resources/db/migration` (`V1`, `V2`…).
- O Hibernate fica em `ddl-auto: validate`: só confere se as entidades batem com as tabelas e falha na inicialização se não baterem.
- Regras simples também ficam no banco: `CHECK` nos enums, `UNIQUE` no e-mail, chaves estrangeiras e `ON DELETE CASCADE` no histórico e nos comentários.
- Os usuários de demonstração (admin, técnico e cliente) entram por uma migration (`V2`), para a API já poder ser testada logo após o `docker compose up`.

## Consequências

- O histórico do banco fica no Git, migration por migration, e é fácil de estudar.
- Uma entidade que diverge da tabela é detectada já no teste de inicialização (`HelpdeskApplicationTests`).
- Migration aplicada não se edita: qualquer mudança é uma nova versão.
- O seed de demonstração também roda em produção. Num sistema real ele seria trocado por um processo de criação de admin fora das migrations.
