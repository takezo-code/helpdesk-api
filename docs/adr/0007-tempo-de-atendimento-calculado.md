# ADR 0007 — Tempo de atendimento é calculado, não armazenado

**Status:** aceito

## Contexto

Ao fechar um chamado é preciso informar o tempo total de atendimento. Ele poderia virar uma coluna nova, preenchida no fechamento, ou ser derivado das datas que já existem.

## Decisão

- Ao fechar, o chamado grava `closedAt`.
- O tempo total é **calculado** por `Ticket.totalServiceTime()` como `closedAt - createdAt` e devolvido na API em minutos (`totalServiceMinutes`). Enquanto o chamado não está fechado, o valor é `null`.
- O tempo conta da abertura ao fechamento, incluindo períodos de reabertura.

## Consequências

- Não existe como o valor ficar inconsistente com as datas, porque ele não é guardado.
- Não é preciso migration nem lógica extra no fechamento.
- Relatórios que ordenem por tempo de atendimento precisariam calcular no SQL (`closed_at - created_at`). Isso é aceitável para o escopo atual.
- Excluir pausas (por exemplo, tempo esperando o cliente) exigiria outra modelagem, como somar intervalos do histórico de status.
