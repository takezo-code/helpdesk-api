# ADR 0008 — Formato padrão de erro próprio com @RestControllerAdvice

**Status:** aceito

## Contexto

Os clientes da API precisam tratar erros de forma previsível. Sem padronização, cada tipo de erro sairia num formato diferente. Os 401 e 403 do Spring Security, por exemplo, nem passam pelos controllers.

## Decisão

- Todo erro usa o record `ApiError`: `timestamp`, `status`, `message`, `path` e `fieldErrors`, este último preenchido só em erros de validação.
- O `GlobalExceptionHandler` (`@RestControllerAdvice`) é o único lugar que decide status e mensagem:

  | Situação | Status |
  |----------|--------|
  | Validação, JSON inválido, parâmetro ou ordenação inválidos | 400 |
  | Sem token, token inválido ou credenciais erradas | 401 |
  | Perfil sem permissão | 403 |
  | Recurso inexistente ou invisível | 404 |
  | E-mail já cadastrado | 409 |
  | Regra de negócio violada | 422 |
  | Erro inesperado (logado, sem detalhes internos) | 500 |

- Os 401 e 403 do Spring Security são **repassados ao mesmo handler** pelo `HandlerExceptionResolver`, configurado no `SecurityConfig`. Assim não há JSON escrito à mão.
- Foi escolhido um formato próprio em vez do `ProblemDetail` (RFC 9457), porque o prompt pedia exatamente esses campos.

## Consequências

- Os erros saem todos no mesmo formato, inclusive os de segurança.
- Para adicionar um erro novo, basta criar a exceção e um método no handler.
- Se um dia for preciso seguir a RFC 9457, a mudança fica concentrada numa única classe.
