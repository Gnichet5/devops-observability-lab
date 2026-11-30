# Post-Mortem Blameless — INC-LAB-001

> Este post-mortem segue uma abordagem **blameless**, focada em sistemas, processos e lacunas de observabilidade — nunca em culpabilização individual. Trata-se de um exercício controlado em laboratório local.

## 1. Resumo executivo

Em **29/11/2026 às 21:27:34-03:00**, o exercício controlado de Game Day (`INC-LAB-001`) induziu falhas HTTP 500 na dependência `inventory-api` (`dependency-errors`), degradando a rota `/pedidos/{id}/disponibilidade` da `orders-api` (`HTTP 502`). O primeiro alerta disparou em **41 segundos**, o reconhecimento pelo operador ocorreu em **79 segundos**, a falha foi interrompida em **110 segundos** e a recuperação funcional foi validada em **185 segundos** (`326` requisições, `0%` de falhas, `652` checks aprovados no k6, `p95 = 13,6 ms`).

## 2. Impacto (SLIs, Error Budget e usuários)

- **Success SLI (1m):** caiu de 100% para **64,52%** durante o incidente.
- **Burn Rate (5m experimental):** atingiu **346,82x** em relação ao orçamento de erro de 0,1% (SLO experimental de 99,9%), refletindo a velocidade de consumo na janela curta de 5 minutos do laboratório.
- **Latency SLI (≤ 500ms):** permaneceu em **100%** (respostas de erro falharam rápido, em ~26–95 ms).
- **Endpoints não dependentes (`/pedidos/{id}`):** permaneceram operando normalmente (`200 OK`).

## 3. Linha do tempo (Local -03:00)

| Horário | Evento |
| :--- | :--- |
| `21:27:34` | Início do incidente (`start-incident.ps1`, cenário oculto `dependency-errors`, 5 req/s) |
| `21:28:15` | Primeiro alerta (`OrdersApiHighErrorBudgetBurn`) entra em `firing` no Alertmanager (+41s) |
| `21:28:20` | `OrdersApiHighErrorRate` entra em `firing` no Alertmanager (+46s) |
| `21:28:53` | Reconhecimento pelo operador e início da triagem (+79s) |
| `21:29:05` | Trace `2c22a6a161a0cf1e5b30cc09e3deaa9a` e logs no Loki confirmam HTTP 500 na `inventory-api` |
| `21:29:24` | Mitigação aplicada via `stop-incident.ps1` (+110s) |
| `21:30:39` | Recuperação funcional validada com `k6` (`326` reqs, `0%` falhas, `p95 = 13,6 ms`, `Success SLI = 1`) (+185s) |
| Pós-janela 5m | Alerta residual `OrdersApiHighErrorBudgetBurn` resolvido (`Alertmanager active alerts: 0`) |

## 4. Causa raiz

Respostas HTTP 500 retornadas pela `inventory-api` em `/estoque/{pedidoId}`, propagadas pela `orders-api` como `HTTP 502 Bad Gateway` em `/pedidos/{id}/disponibilidade` (confirmado em [04-inc-lab-001-recovery-and-reveal.txt](../evidence/phase-08/04-inc-lab-001-recovery-and-reveal.txt)).

## 5. Fatores contribuintes

- Acoplamento síncrono sem fallback para consultas de disponibilidade quando a `inventory-api` retorna erro 5xx.
- A sondagem Blackbox monitorava apenas `/pedidos/1001`, permanecendo `UP` durante a degradação de `/pedidos/1001/disponibilidade`.

## 6. O que funcionou bem

- Detecção rápida via `OrdersApiHighErrorBudgetBurn` (41s) e `OrdersApiHighErrorRate` (46s).
- PromQL por `uri, status` isolou imediatamente a rota afetada.
- Navegação Tempo (`{ status = error }`) → Loki (`trace_id`) apontou a origem exata do erro na `inventory-api`.

## 7. O que não funcionou / oportunidades de melhoria

- **Mitigação vs. recuperação vs. resolução:** embora a falha tenha sido interrompida em 110s e a recuperação funcional validada em 185s, o alerta de burn rate (janela `5m`) permaneceu ativo até o decaimento da janela.
- Cobertura parcial do Blackbox Exporter (apenas rota simples `/pedidos/1001`).

## 8. Ações corretivas e preventivas

| Ação | Tipo | Responsável | Critério de validação |
| :--- | :--- | :--- | :--- |
| Adicionar sondagem Blackbox para o fluxo composto `/pedidos/1001/disponibilidade` | Preventiva | SRE Lab | Novo target `blackbox` monitorando o fluxo composto |
| Avaliar regras multi-window (janela curta + longa) para equilibrar detecção rápida, menos falsos positivos e resolução ágil | Preventiva | SRE Lab | Alerta limpa rapidamente após normalização sustentada |
| Manter runbook `high-error-rate.md` vinculado às annotations dos alertas | Preventiva | SRE Lab | Runbook referenciado e validado em Game Days |
| Avaliar fallback/circuit breaker em futuras evoluções da arquitetura | Corretiva | Engenharia | Redução de HTTP 502 em falhas parciais da dependência |
