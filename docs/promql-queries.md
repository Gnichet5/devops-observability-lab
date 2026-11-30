# Guia de Consultas PromQL

## 1. Tipos de métricas no Prometheus

- **Counter:** valor cumulativo que só cresce (ou zera quando o processo reinicia). Ex.: `http_server_requests_seconds_count`. Sempre use `rate()` ou `increase()` para medir variação no tempo.
- **Gauge:** valor instantâneo que pode subir e descer. Ex.: `jvm_memory_used_bytes`, `up`, `process_cpu_usage`.
- **Histogram:** agrupa observações (como duração de requisições) em faixas (*buckets* `le="..."`) e expõe `_bucket`, `_sum` e `_count`, permitindo estimar percentis com `histogram_quantile()`.

---

## 2. Consultas essenciais (excluindo `/actuator.*`)

### Disponibilidade do target
```promql
up{job="orders-api"}
```
- `1`: scrape bem-sucedido.
- `0`: falha no scrape (aplicação parada, timeout ou erro de rede).

### Requisições por segundo (RPS total de negócio)
```promql
sum(rate(http_server_requests_seconds_count{job="orders-api", uri!~"/actuator.*"}[1m]))
```

### Requisições agrupadas por endpoint
```promql
sum by (uri, status) (rate(http_server_requests_seconds_count{job="orders-api", uri!~"/actuator.*"}[1m]))
```

### Taxa percentual de erros HTTP 5xx
```promql
100 * (
  sum(rate(http_server_requests_seconds_count{job="orders-api", status=~"5..", uri!~"/actuator.*"}[1m]))
  or vector(0)
)
/
clamp_min(
  sum(rate(http_server_requests_seconds_count{job="orders-api", uri!~"/actuator.*"}[1m])),
  1e-9
)
```

### Latência média (em segundos)
```promql
sum(rate(http_server_requests_seconds_sum{job="orders-api", uri!~"/actuator.*"}[1m]))
/
sum(rate(http_server_requests_seconds_count{job="orders-api", uri!~"/actuator.*"}[1m]))
```

### Latência p95 por endpoint (em segundos)
```promql
histogram_quantile(
  0.95,
  sum by (le, uri) (
    rate(http_server_requests_seconds_bucket{job="orders-api", uri!~"/actuator.*"}[1m])
  )
)
```

### Memória heap da JVM (em MiB)
```promql
sum(jvm_memory_used_bytes{job="orders-api", area="heap"}) / 1024 / 1024
```

### CPU do processo (em %)
```promql
process_cpu_usage{job="orders-api"} * 100
```

### Uptime da aplicação (em segundos)
```promql
process_uptime_seconds{job="orders-api"}
```

---

## 3. Comportamento sem tráfego, séries ausentes e divisão por zero

- **Sem tráfego (denominador = 0):** `0 / 0` no PromQL resulta em `NaN`.
- **Série ausente (ex.: nenhum erro 500 ocorreu desde o boot):** a série `status=~"5.."` ainda não existe no Micrometer até o primeiro erro 500 acontecer; sem `or vector(0)`, a divisão inteira retorna *empty query result* (vazio).
- **Boas práticas:** usar `or vector(0)` no numerador (quando a ausência de série de erro significa 0 erros, sabendo diferenciar de target `up == 0`) e evitar confundir ausência de dados com saúde perfeita.
