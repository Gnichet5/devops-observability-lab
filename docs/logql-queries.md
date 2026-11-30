# Guia de Consultas LogQL

## 1. Conceitos fundamentais

- **Stream selectors:** selecionam streams pelas labels indexadas. Ex.: `{service_name="orders-api", level="ERROR"}`.
- **Line filters:** filtram o texto bruto da linha antes ou depois do parsing. Ex.: `|= "Simulacao de erro HTTP 500"`.
- **Parsing JSON (`| json`):** extrai campos do JSON da linha de log (ex.: `logger_name`, `message`, `@timestamp`) em tempo de consulta, sem indexá-los como labels.
- **Range aggregations:** transformam logs em métricas temporais (`count_over_time(...)`, `rate(...)`).
- **Cardinalidade:** labels indexadas definem streams distintos; campos dinâmicos devem ser consultados via `| json`, nunca como labels.
- **Logs vs. Métricas:** logs registram eventos discretos; métricas medem agregações numéricas contínuas. **Não trate `count(ERROR)` como igual a requisições HTTP 500**, pois uma única requisição pode gerar múltiplos logs `ERROR` (ou nenhum).

---

## 2. Consultas LogQL validadas

### Todos os logs da aplicação
```logql
{service_name="orders-api"}
```

### Logs de nível ERROR
```logql
{service_name="orders-api", level="ERROR"}
```

### Logs de nível WARN
```logql
{service_name="orders-api", level="WARN"}
```

### Simulações de lentidão
```logql
{service_name="orders-api"} |= "Simulacao de lentidao"
```

### Simulações de erro HTTP 500
```logql
{service_name="orders-api", level="ERROR"} |= "Simulacao de erro HTTP 500"
```

### Contagem de eventos de erro por intervalo (ex.: 1m)
```logql
sum(count_over_time({service_name="orders-api", level="ERROR"}[1m]))
```

### Distribuição de logs por nível
```logql
sum by (level) (count_over_time({service_name="orders-api"}[5m]))
```

### Filtragem de campos JSON
```logql
{service_name="orders-api"} | json | logger_name="com.lab.orders.controller.SimulationController"
```
