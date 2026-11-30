# ADR 004: Centralização de logs de containers com Grafana Alloy e Loki

- **Status:** Aceito
- **Data:** 2026-11-29

## Contexto

Com Prometheus e Grafana já em operação, conseguimos detectar aumento de latência e taxa de erros 5xx, mas ainda dependíamos de `docker compose logs` para investigar os eventos detalhados.

## Decisão

Adotar **Grafana Alloy (`v1.22.0`)** como coletor de logs via Docker Engine e **Grafana Loki (`3.7.11`)** em modo *single-binary* (TSDB + schema `v13`, retenção de 7 dias), com logs estruturados nativamente em JSON (`logstash`) pelo Spring Boot `orders-api`.

## Consequências

### Positivas
- Centralização de logs integrada nativamente ao Grafana (`uid: loki`).
- Persistência das posições de leitura do Alloy (`alloy-data`) e dos logs do Loki (`loki-data`).
- Baixo consumo de memória compatível com o ambiente local.

### Negativas / Trade-offs
- Exige montagem do `/var/run/docker.sock:ro` no container do Alloy (concessão exclusiva do laboratório local).
- Loki em *single-binary* sem autenticação (`auth_enabled: false`) não deve ser exposto publicamente.
