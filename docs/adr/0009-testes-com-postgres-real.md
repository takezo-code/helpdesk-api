# ADR 0009 — Testes de integração com PostgreSQL real (Testcontainers)

**Status:** aceito

## Contexto

Bancos em memória como o H2 são rápidos, mas não se comportam igual ao PostgreSQL. As diferenças aparecem em tipos, `CHECK`, `ON DELETE CASCADE` e no SQL gerado. Um teste que passa no H2 pode falhar em produção.

## Decisão

Os testes são organizados em quatro níveis:

| Nível | Ferramentas | Banco |
|-------|-------------|-------|
| Domínio | JUnit 5 + AssertJ | nenhum |
| Service | JUnit 5 + Mockito | nenhum (repositories mockados) |
| Repository | `@DataJpaTest` + Testcontainers | PostgreSQL real |
| Controller | `@SpringBootTest` + MockMvc + Testcontainers | PostgreSQL real |

- O `TestcontainersConfiguration` sobe um `postgres:17-alpine`, a mesma imagem do Docker Compose. O `@ServiceConnection` aponta o datasource para ele automaticamente.
- O Flyway roda as migrations reais em todos os testes de integração.
- Os testes de integração usam `@Transactional` para desfazer o que gravaram, então um teste não interfere no outro.
- O GitHub Actions roda `mvn -B verify`. O runner do GitHub já tem Docker.

## Consequências

- Migrations, constraints e consultas são testadas exatamente como rodam em produção.
- Rodar os testes exige Docker ligado, e a primeira execução baixa a imagem.
- Os testes de integração levam alguns segundos a mais. A maioria das regras fica nos testes unitários, que são instantâneos.
- Não foi adicionada ferramenta de cobertura, porque o prompt pede para não incluir tecnologias fora da lista. A cobertura vem do desenho dos testes: todas as transições e regras têm caso explícito.
