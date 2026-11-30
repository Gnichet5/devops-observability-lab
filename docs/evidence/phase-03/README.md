# Evidências Reais — Fase 03 (Auditoria Técnica)

**Data da auditoria:** 2026-11-29  
**Docker Engine:** `29.9.3`

## Arquivos de evidência bruta

1. [01-container-and-prometheus-audit.txt](01-container-and-prometheus-audit.txt) — `docker compose ps`, `docker stats --no-stream`, `id` (`uid=100(appuser)`), `prometheus --version` (`3.16.0`), `promtool check config`, `docker volume inspect prometheus-data`, `/api/v1/targets`.
2. [01b-up-query.json](01b-up-query.json) — Consulta `up{job="orders-api"}` retornando `"1"`.
3. [02-traffic-baseline.txt](02-traffic-baseline.txt) — Cenário `baseline` (`20:07:33` → `20:09:34`, `120.19s`, `450` reqs: `396` HTTP 200, `54` HTTP 404, `0` falhas de transporte).
4. [03-promql-baseline.txt](03-promql-baseline.txt) — Consultas PromQL pós-baseline (`3.38 req/s`, `0%` 5xx, média `2.7 ms`, p95 `5.2 ms`, Heap `29.3 MiB`).
5. [04-traffic-degradacao.txt](04-traffic-degradacao.txt) — Cenário `degradacao` (`20:09:50` → `20:11:52`, `122.1s`, `164` reqs: `110` HTTP 200 sendo `39` lentas, `15` HTTP 404, `39` HTTP 500, `0` falhas de transporte).
6. [05-promql-degradacao.txt](05-promql-degradacao.txt) — Consultas PromQL pós-degradação (`1.30 req/s`, `23.33%` 5xx, média `456 ms`, p95 `/simulacao/lentidao` `2.13 s`, Heap `21.6 MiB`).
7. [06-traffic-recuperacao.txt](06-traffic-recuperacao.txt) — Cenário `recuperacao` (`20:12:09` → `20:14:09`, `120.05s`, `448` reqs: `410` HTTP 200, `38` HTTP 404, `0` falhas de transporte).
8. [07-promql-recuperacao.txt](07-promql-recuperacao.txt) — Consultas PromQL pós-recuperação (`3.40 req/s`, `0%` 5xx, p95 `/pedidos/{id}` `4.5 ms`, `NaN` nos endpoints sem tráfego).
9. [08-unavailability-test.txt](08-unavailability-test.txt) — Teste real de parada e recuperação do `orders-api` (`up: 1` → `0` com `health: down` → `1` com `health: up`) e `docker stats --no-stream` final.
