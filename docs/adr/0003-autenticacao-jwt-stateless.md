# ADR 0003 — Autenticação JWT stateless com JJWT

**Status:** aceito

## Contexto

A API não tem front-end próprio e precisa autenticar clientes, técnicos e admins. Sessão em servidor exigiria guardar estado. O Spring Security tem um módulo completo de OAuth2 Resource Server, mas a configuração dele esconde boa parte do que acontece.

## Decisão

- Login com e-mail e senha devolve um **JWT** assinado com HS256 pela biblioteca **JJWT**. O token leva o e-mail (`subject`) e o perfil e expira em 2 h, valor configurável.
- Um filtro próprio (`JwtAuthenticationFilter`) lê o `Authorization: Bearer`, valida o token e coloca o usuário no `SecurityContext`.
- A API é stateless: sem sessão. O CSRF fica desligado, porque não há cookies.
- Senhas são guardadas com **BCrypt**.
- O cadastro público (`/api/auth/register`) **sempre cria `CUSTOMER`**. Técnicos e admins vêm do seed.
- O login responde a mesma mensagem para "e-mail não existe" e "senha errada".
- O segredo vem da variável `JWT_SECRET`. O valor padrão serve só para desenvolvimento.

## Consequências

- O fluxo inteiro fica visível em poucas classes (`JwtService`, `JwtAuthenticationFilter`, `SecurityConfig`), o que é bom para estudar.
- Não há como revogar um token antes de expirar; a expiração curta reduz esse risco. Refresh token e logout ficaram fora do escopo.
- Ninguém consegue se promover a admin pelo cadastro.
