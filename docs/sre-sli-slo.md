# SLI, SLO e Error Budget (Fase 07)

## 1. Fronteira e população de requisições elegíveis

- **Fronteira percebida pelo cliente:** `orders-api` (`uri=~"/pedidos/.*"`).
- **Excluídos dos SLIs:** `/actuator.*` (métricas/health internos) e `/simulacao.*` (endpoints de simulação isolada).
- **Incluídos:** `/pedidos/{id}` e `/pedidos/{id}/disponibilidade` (garantindo que falhas propagadas da `inventory-api` afetem o SLI da `orders-api`).
- **Não somamos** `orders-api` + `inventory-api` diretamente para evitar dupla contagem da mesma requisição do cliente.

## 2. Definição formal dos SLIs e SLOs experimentais

| Indicador | Numerador | Denominador | SLO Experimental |
| :--- | :--- | :--- | :--- |
| **Sucesso** | Requisições elegíveis com `status!~"5.."` (inclui 2xx e 404 esperado) | Total de requisições elegíveis (`uri=~"/pedidos/.*"`) | **99,9%** |
| **Latência** | Requisições elegíveis no bucket `le="0.5"` (≤ 500 ms) | Total de requisições elegíveis | **95,0%** |
| **Disponibilidade** | Sondagens `probe_success{job="blackbox-orders-api"} == 1` | Total de sondagens executadas | **99,9%** |

- **Ausência de tráfego:** quando o denominador é `0`, o denominador (`> 0`) retorna vazio (`NO TRAFFIC` no Grafana), evitando falsos `100%` ou `0%`.
- **Falhas de transporte:** contabilizadas no k6 (`transport_errors`, `status == 0`) e detectadas via `up == 0` / `probe_success == 0`.
- **Janelas:** conceitualmente SLOs usam janelas de **30 dias** (error budget de 0,1% = 43,2 min/mês); no laboratório usamos janelas reduzidas (`1m` e `5m`) apenas para observar burn rate e transições de alerta — **testes de poucos minutos não comprovam um SLO mensal**.

## 3. `up` vs. `probe_success` (Blackbox Exporter)

- `up`: indica apenas que o Prometheus conseguiu raspar `/actuator/prometheus`.
- `probe_success`: valida uma requisição HTTP funcional (`GET /pedidos/1001` esperando `200`).
- **Limitação:** a sondagem interna pela rede `observability-net` não atravessa DNS público, TLS, API Gateway ou Load Balancer externos.
