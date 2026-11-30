# OpenTelemetry e Distributed Tracing com Alloy e Tempo (Fase 06)

## 1. Fluxo da requisição entre serviços

```text
Cliente ──GET /pedidos/1001/disponibilidade?cenario=...──▶ orders-api (8080)
                                                               │
                                               (propaga header traceparent)
                                                               ▼
                                                        inventory-api (8081)

Ambos exportam spans via OTLP HTTP/protobuf (http://alloy:4318) ──▶ Grafana Alloy
                                                                          │
                                                                          ▼
                                                                   Grafana Tempo (3200 / 4318)
```

## 2. Propagação de contexto e Java Agent

- **Agente:** `opentelemetry-javaagent.jar` (`v2.34.0`, baixado da release oficial com verificação SHA-256 no build Docker).
- **Protocolo e endpoint:** `OTEL_EXPORTER_OTLP_PROTOCOL=http/protobuf` para `http://alloy:4318`.
- **Propagadores:** `tracecontext,baggage` (W3C `traceparent`).
- **Sampling:** `OTEL_TRACES_SAMPLER=always_on` (100% exclusivamente para o laboratório).
- **Sem duplicação de pipelines:** `OTEL_METRICS_EXPORTER=none` e `OTEL_LOGS_EXPORTER=none` preservam Micrometer/Prometheus e Docker stdout/Loki.
- **Correlação logs ↔ traces:** o Java Agent injeta `trace_id`, `span_id` e `trace_flags` no SLF4J MDC, que o Spring Boot serializa automaticamente no JSON Logstash, enquanto o `RequestLoggingFilter` adiciona `method`, `route`, `status` e `duration_ms` como campos independentes.

## 3. Por que reutilizar o Grafana Alloy

O Alloy (`v1.22.0`) já estava em execução para coletar logs do Docker. Ativar `otelcol.receiver.otlp` + `otelcol.processor.batch` + `otelcol.exporter.otlphttp` no mesmo processo elimina a necessidade de um OpenTelemetry Collector separado, economizando memória no notebook.

## 4. Limitações do experimento

- **Sampling 100% (`always_on`):** adequado apenas ao laboratório; em produção de alto volume exige *head/tail sampling* para controlar custos de armazenamento e rede.
- **Armazenamento local:** Tempo em modo monolítico com filesystem local (`/var/tempo`, retenção `168h`) não oferece alta disponibilidade.
- **Readiness de imagens distroless/minimalistas:** Loki (`3.7.11`) e Tempo (`3.1.1`) não possuem shell/`wget` embutidos; o endpoint HTTP `/ready` é validado pela rede `observability-net`.

## 5. Instruções para screenshots do Trace View no Grafana

1. Acesse **http://localhost:3000** → **Explore** → selecione o datasource **Loki**.
2. Execute `{service_name="orders-api"} | json` e expanda uma linha de log com `trace_id` → clique no botão azul **Tempo** (*Derived field `TraceID`*) para abrir o trace completo (**Loki → Tempo**).
3. No **Trace View** do Tempo, observe o span pai (`orders-api`) e o span filho (`inventory-api`) com suas durações; clique em **Logs for this span** para navegar de volta ao Loki (**Tempo → Loki**).
