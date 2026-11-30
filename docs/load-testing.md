# Testes de Carga com k6 (Fase 07)

## 1. Execução via Docker Compose (`profile: loadtest`)

```powershell
# Warmup (30s a 5 req/s)
docker compose run --rm -e SCENARIO=warmup -e RATE=5 -e DURATION=30s k6 run /scripts/orders-load-test.js

# Baseline (60s a 5 req/s)
docker compose run --rm -e SCENARIO=baseline -e RATE=5 -e DURATION=60s k6 run /scripts/orders-load-test.js

# Degradação (60s a 5 req/s acionando lentidão e erro na inventory-api)
docker compose run --rm -e SCENARIO=degradacao -e RATE=5 -e DURATION=60s k6 run /scripts/orders-load-test.js

# Recuperação (60s a 5 req/s)
docker compose run --rm -e SCENARIO=recuperacao -e RATE=5 -e DURATION=60s k6 run /scripts/orders-load-test.js
```

## 2. Observações importantes

- Cada iteração executa **1 requisição HTTP**, mantendo equivalência direta entre iterações/s e `req/s`.
- No cenário `degradacao`, falhas HTTP 502 são esperadas pelo desenho do experimento; os thresholds avaliam `transport_errors == 0`.
- **Sobre `dropped_iterations`:** no cenário `degradacao` da Fase 07 (`5 req/s`, `MAX_VUS=20`), o k6 registrou `2 dropped_iterations` porque requisições lentas de ~2s ocuparam os VUs disponíveis momentaneamente até o próximo agendamento.
- Limite local: o k6 roda na mesma máquina Docker dos serviços monitorados, portanto não representa capacidade máxima de produção.
