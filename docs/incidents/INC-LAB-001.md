# INC-LAB-001 — Registro do operador

## Checklist de investigação

- [x] Identifiquei os alertas disparados
- [x] Avaliei os SLIs e o Burn Rate
- [x] Identifiquei o serviço ou endpoint afetado
- [x] Consultei os logs correspondentes
- [x] Investiguei um trace real
- [x] Identifiquei a causa provável
- [x] Executei a mitigação
- [x] Confirmei a recuperação

## Metadados do incidente

- **Identificador:** INC-LAB-001
- **Severidade experimental:** SEV-2
- **Serviço afetado:** orders-api
- **Timestamp inicial:** 2026-11-29T21:27:34-03:00
- **Timestamp do primeiro alerta (Alertmanager):** 2026-11-29T21:28:15-03:00 (`OrdersApiHighErrorBudgetBurn`)
- **Timestamp de reconhecimento pelo operador:** 2026-11-29T21:28:53-03:00
- **Timestamp de mitigação (interrupção da falha):** 2026-11-29T21:29:24-03:00 (`stop-incident.ps1`)
- **Timestamp de recuperação funcional validada:** 2026-11-29T21:30:39-03:00 (`k6` 326 reqs, 0% falhas, `Success SLI = 1`)
- **Tempo observado até o primeiro alerta:** 41 segundos
- **Tempo observado até o reconhecimento pelo operador:** 79 segundos
- **Tempo observado até a interrupção da falha:** 110 segundos
- **Tempo observado até a recuperação funcional validada:** 185 segundos

> Nota: esses tempos referem-se exclusivamente a um experimento controlado em laboratório local, não a métricas de operação em produção.

## Impacto observado

- `Success SLI (1m)` caiu para **64,52%** (`0.645`) durante o pico de falhas.
- `Burn Rate (5m experimental)` atingiu **346,82x** (taxa de consumo na janela experimental de 5 minutos em relação ao orçamento de erro de 0,1% de um SLO de 99,9%).
- `Latency <=500ms SLI (1m)` permaneceu em **100%** (`p95 = 42,67 ms` em `/pedidos/{id}/disponibilidade`).
- `up` (`orders-api` e `inventory-api`) e Blackbox `probe_success` (`/pedidos/1001`) permaneceram em `1` (`UP`).

## Alertas associados

- `OrdersApiHighErrorRate` (`severity=critical`, `Value=35.48%`, `StartsAt=2026-11-30T00:28:20.011Z`)
- `OrdersApiHighErrorBudgetBurn` (`severity=critical`, `Value=346.82x`, `StartsAt=2026-11-30T00:28:15.011Z`)

## Hipóteses iniciais

1. Erro interno na própria `orders-api` em rotas de pedidos.
2. Erro HTTP ou indisponibilidade retornada pela dependência `inventory-api` na rota `/pedidos/{id}/disponibilidade`.

## Evidências e consultas realizadas

- **Alertmanager:** `GET http://127.0.0.1:9093/api/v2/alerts` → 2 alertas ativos.
- **PromQL (isolamento de rota e status):**
  `sum by (uri, status) (rate(http_server_requests_seconds_count{job="orders-api", uri=~"/pedidos/.*"}[1m]))`
  → `/pedidos/{id}` `200`: `1.67 req/s`; `/pedidos/{id}/disponibilidade` `200`: `1.24 req/s` e `502`: **`1.62 req/s`**.
- **TraceQL (Tempo):** `{ status = error }` → 5 traces retornados em `/pedidos/{id}/disponibilidade` (duração entre 26 ms e 95 ms).
- **Loki (LogQL):** `{service_name=~"orders-api|inventory-api"} | json | trace_id="2c22a6a161a0cf1e5b30cc09e3deaa9a"`
  → `inventory-api` registrou `[LAB-ONLY] Erro intencional simulado na inventory-api para pedidoId=1001` (`status=500`, `duration_ms=3`), e `orders-api` registrou `HttpServerErrorException$InternalServerError: 500` retornando `HTTP 502` (`duration_ms=23`).

## Trace IDs investigados

- `2c22a6a161a0cf1e5b30cc09e3deaa9a` (`orders-api` `26.28 ms` → `GET` `10.05 ms` → `inventory-api` `GET /estoque/{pedidoId}` `7.01 ms`).
- `2b0d391c32b2c6efcec74aed4b641295`, `2a643b231a147b0661b1ff61887f5a1b`, `d564650cb39028224b8be0505992dd3`, `65f570fc1dc6223d6188be9115a44d7`.

## Causa raiz identificada

Falhas HTTP 500 originadas na dependência `inventory-api` (`GET /estoque/{pedidoId}`) propagadas para a rota `/pedidos/{id}/disponibilidade` da `orders-api` como `HTTP 502 Bad Gateway` (confirmado pela saída original de `reveal-incident.ps1` em `docs/evidence/phase-08/04-inc-lab-001-recovery-and-reveal.txt`: cenário `dependency-errors`).

## Mitigação e recuperação

- **Mitigação:** executado `.\tests\gameday\stop-incident.ps1` às `21:29:23-03:00` (carga de falha encerrada às `21:29:24-03:00`).
- **Recuperação funcional:** validada com `k6` (`recuperacao`, 65s @ 5 req/s): `326` requisições, `0,00%` de falhas, `652` checks aprovados, `p95 = 13,6 ms`, `Success SLI (1m) = 1`.
- **Resolução dos alertas:** `OrdersApiHighErrorRate` resolveu logo após a recuperação da janela de `1m`; o alerta residual `OrdersApiHighErrorBudgetBurn` (janela de `5m`) foi confirmado como resolvido posteriormente (`Alertmanager active alerts: 0`).

## Lições aprendidas

- Correlação via `Alertmanager → PromQL por rota → Tempo TraceQL → Loki por trace_id` permitiu isolar a dependência causadora rapidamente após o reconhecimento.
- É essencial distinguir mitigação (parar o gatilho), recuperação funcional (SLIs normalizados) e resolução de alertas (especialmente em janelas de `5m`).

## Ações preventivas

- Adicionar sondagem Blackbox para o fluxo composto `/pedidos/1001/disponibilidade`.
- Avaliar regras multi-window (janela curta + janela longa) para equilibrar detecção rápida, menor taxa de falsos positivos e resolução ágil após mitigação.
- Manter runbooks vinculados às annotations dos alertas.
