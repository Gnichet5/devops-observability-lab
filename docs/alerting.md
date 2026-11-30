# Alerting Rules e Alertmanager

## 1. Regras configuradas (`monitoring/prometheus/rules/alerting-rules.yml`)

| Alerta | Condição | `for` | Severidade |
| :--- | :--- | :--- | :--- |
| `OrdersApiDown` | `up{job="orders-api"} == 0` | `15s` | `critical` |
| `InventoryApiDown` | `up{job="inventory-api"} == 0` | `15s` | `critical` |
| `OrdersApiHighErrorRate` | Taxa 5xx > 5% (com tráfego > 0.1 req/s) | `30s` | `critical` |
| `OrdersApiHighLatency` | Proporção ≤ 500ms < 95% (com tráfego > 0.1 req/s) | `30s` | `warning` |
| `OrdersApiHighErrorBudgetBurn` | `sli:orders_api:burn_rate:5m > 14.4` (com tráfego > 0.1 req/s) | `30s` | `critical` |
| `OrdersApiProbeFailed` | `probe_success{job="blackbox-orders-api"} == 0` | `15s` | `critical` |

> Os limites e tempos `for` (`15s`–`30s`) são **didáticos** para o laboratório. Em produção, janelas maiores (`2m`–`5m` / *multi-window burn rate*) reduzem falsos positivos.

## 2. Alertmanager (`monitoring/alertmanager/alertmanager.yml`)

- **Agrupamento:** `group_by: ["service", "alertname"]`
- **Intervalos:** `group_wait: 10s`, `group_interval: 30s`, `repeat_interval: 1h`
- **Receptor:** `local-lab-receiver` (sem canais externos ou credenciais reais; recebimento validado diretamente via `/api/v2/alerts`).
