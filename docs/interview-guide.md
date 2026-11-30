# Guia de Entrevista Técnica — `devops-observability-lab`

## 1. Qual a diferença entre monitoramento e observabilidade?
- **Monitoramento** verifica sintomas conhecidos (ex.: `up == 0`, `OrdersApiHighErrorRate` em [alerting-rules.yml](../monitoring/prometheus/rules/alerting-rules.yml)).
- **Observabilidade** permite investigar causas desconhecidas correlacionando métricas, logs e traces sem acesso direto ao servidor (como feito no [INC-LAB-001](incidents/INC-LAB-001.md)).

## 2. Como o Prometheus coleta métricas e por que usar `orders-api:8080`?
- Modelo **pull (scraping)** a cada `5s` em `/actuator/prometheus` ([prometheus.yml](../monitoring/prometheus/prometheus.yml), [ADR 002](adr/002-prometheus-pull-monitoring.md)).
- Dentro da rede Docker `observability-net`, `localhost` aponta para o próprio container do Prometheus; o DNS interno resolve os nomes dos serviços (`orders-api:8080`, `inventory-api:8081`).

## 3. Como identificar aumento de erros HTTP 5xx sem confundir ausência de tráfego com sucesso?
- Usando `rate()` sobre `http_server_requests_seconds_count` excluindo `/actuator.*`, tratando numerador ausente apenas quando há tráfego (`total > 0`) e preservando `NO TRAFFIC` quando `total == 0` ([sli-recording-rules.yml](../monitoring/prometheus/rules/sli-recording-rules.yml)).

## 4. Qual a diferença entre latência média e percentil 95 (`p95`)?
- A **média** dilui picos raros na massa de requisições rápidas; o **`p95`** (calculado via `histogram_quantile(0.95, sum by (le, uri) (rate(..._bucket)))`) revela a cauda longa por rota ([promql-queries.md](promql-queries.md)).
- Para SLO de latência (`<= 500ms`), usamos diretamente o bucket `le="0.5"` configurado em [application.properties](../app/src/main/resources/application.properties), sem tirar média de percentis.

## 5. Como correlacionar métricas, logs e traces?
- **Temporalmente:** anomalia nos gráficos RED do Grafana → filtro na mesma janela no Loki.
- **Por requisição:** o OpenTelemetry Java Agent ([Dockerfile](../app/Dockerfile)) propaga `traceparent` entre `orders-api` e `inventory-api` e injeta `trace_id`/`span_id` no MDC JSON; o Grafana liga **Loki → Tempo** via `derivedFields` ([loki.yaml](../monitoring/grafana/provisioning/datasources/loki.yaml)) e **Tempo → Loki** via `tracesToLogsV2` ([tempo.yaml](../monitoring/grafana/provisioning/datasources/tempo.yaml)).

## 6. Como investigar um incidente em produção (fluxo aplicado no `INC-LAB-001`)?
1. Alertmanager → identificar alertas ativos.
2. Dashboard `Orders API — Reliability & SLO` → medir impacto no `Success SLI` e `Burn Rate`.
3. PromQL por `uri, status` → isolar `/pedidos/{id}/disponibilidade` (`502`).
4. Tempo (`{ status = error }`) → identificar span filho lento/com erro em `inventory-api`.
5. Loki (`trace_id`) → confirmar erro 500 raiz na `inventory-api`.
6. Mitigar, validar recuperação funcional (`k6`) e escrever post-mortem *blameless* ([postmortem-INC-LAB-001.md](incidents/postmortem-INC-LAB-001.md)).

## 7. O que acontece quando a própria ferramenta de monitoramento falha?
- Se o Prometheus cair, `up` e os alertas param de ser avaliados; se o Blackbox falhar, `up{job="blackbox-exporter"}` acusa a falha do coletor; se o Alloy parar, o volume `alloy-data` preserva o offset de leitura dos logs para retomar sem duplicação ([loki-alloy.md](loki-alloy.md)).
