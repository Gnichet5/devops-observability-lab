# ADR 003: Provisionamento de Datasources e Dashboards como Código (Dashboards as Code)

- **Status:** Aceito
- **Data:** 2026-11-29

## Contexto

Configurar datasources e dashboards manualmente pela interface web do Grafana gera estado implícito apenas no banco interno (`grafana.db`), dificultando reprodução do ambiente, revisão em code review e versionamento no Git.

## Decisão

Adotar **Provisioning declarativo do Grafana** montado em modo somente leitura (`:ro`):
- `monitoring/grafana/provisioning/datasources/prometheus.yaml` (UID fixo `prometheus`, `url: http://prometheus:9090`).
- `monitoring/grafana/provisioning/dashboards/dashboard-provider.yaml`.
- `monitoring/grafana/dashboards/orders-api-overview.json` (UID fixo `orders-api-overview`).

## Consequências

### Positivas
- Ambiente 100% reproduzível a partir do `git clone` + `docker compose up -d`.
- Alterações de métricas e painéis passam a ser rastreáveis no histórico do Git.
- Sem dependência de plugins externos.

### Negativas / Trade-offs
- Alterações feitas apenas na UI precisam ser exportadas de volta para o JSON versionado para não divergirem do repositório.
