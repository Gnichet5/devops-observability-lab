# Runbook: OrdersApiHighErrorRate / OrdersApiHighErrorBudgetBurn

1. Abrir **Orders API — Service Overview** e identificar qual `uri` concentra respostas `5xx`.
2. Abrir **Orders API — Logs & Diagnostics** e filtrar `level="ERROR"`.
3. Abrir o `trace_id` correspondente no **Tempo** para verificar se o erro ocorreu na `orders-api` ou na dependência `inventory-api`.
4. Corrigir ou isolar a origem da falha e confirmar queda do burn rate.
