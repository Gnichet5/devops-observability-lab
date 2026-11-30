# Runbook: OrdersApiDown / InventoryApiDown / OrdersApiProbeFailed

1. Verificar status dos containers: `docker compose ps`
2. Inspecionar logs recentes: `docker compose logs --tail=100 orders-api inventory-api`
3. Testar healthcheck local: `curl.exe -i http://127.0.0.1:8080/actuator/health`
4. Se o container parou, reiniciar: `docker compose up -d orders-api inventory-api`
5. Confirmar retorno de `up == 1` e `probe_success == 1` no Prometheus.
