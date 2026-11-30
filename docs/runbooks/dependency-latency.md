# Runbook: OrdersApiHighLatency

1. Verificar no dashboard qual endpoint reduziu a proporção `<= 500ms` (`sli:orders_api:latency_le_500ms_ratio:1m`).
2. Buscar traces lentos no **Tempo** com TraceQL: `{ duration > 1s }`.
3. Inspecionar no **Trace View** se a latência está no span da `orders-api` ou no span filho `inventory-api`.
4. Avaliar timeouts, contenção de threads ou degradação da dependência.
