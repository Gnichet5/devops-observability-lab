# ADR 005: Rastreamento distribuído com OpenTelemetry Java Agent, Alloy e Tempo

- **Status:** Aceito
- **Data:** 2026-11-29

## Contexto

Com Prometheus e Loki operacionais, já correlacionávamos métricas e logs por janela temporal, mas em cenários concorrentes isso não identifica qual requisição específica falhou ou causou lentidão entre serviços.

## Decisão

Adotar **OpenTelemetry Java Agent (`v2.34.0`)** em `orders-api` e `inventory-api` exportando traces via OTLP HTTP/protobuf para o **Grafana Alloy (`v1.22.0`)**, que encaminha os batches para o **Grafana Tempo (`3.1.1`)** em modo monolítico com volume `tempo-data` (retenção `168h`).

## Consequências

### Positivas
- Zero alteração invasiva no código de negócio para propagação `traceparent` e instrumentação HTTP.
- Economia de RAM ao reutilizar o Alloy como receptor OTLP em vez de subir um OTel Collector separado.
- Navegação bidirecional nativa no Grafana entre **Loki ↔ Tempo** via `trace_id`.

### Negativas / Trade-offs
- `always_on` (100% sampling) e backend local não são adequados para produção em alta escala sem ajustes de sampling e object storage.
