# Guia de Consultas TraceQL (Grafana Tempo)

## 1. Duração do Trace vs. Duração do Span

- **Duração do Trace (`traceDuration`):** tempo total ponta a ponta desde o início do span raiz (`orders-api`) até a conclusão do último span filho.
- **Duração do Span (`duration`):** tempo gasto em uma operação individual (ex.: chamada HTTP específica para `inventory-api`).

---

## 2. Consultas TraceQL validadas

### Traces por serviço (`orders-api`)
```traceql
{ resource.service.name = "orders-api" }
```

### Traces envolvendo `orders-api` e `inventory-api`
```traceql
{ resource.service.name = "orders-api" } && { resource.service.name = "inventory-api" }
```

### Traces com duração superior a 1 segundo
```traceql
{ duration > 1s }
```

### Spans com status de erro
```traceql
{ status = error }
```

### Operações HTTP específicas (`GET /pedidos/{id}/disponibilidade`)
```traceql
{ resource.service.name = "orders-api" && span.http.route = "/pedidos/{id}/disponibilidade" }
```
