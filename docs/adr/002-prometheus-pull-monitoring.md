# ADR 002: Monitoramento via modelo Pull com Prometheus

- **Status:** Aceito
- **Data:** 2026-11-29

## Contexto

Na Fase 02, a aplicação `orders-api` passou a expor métricas no formato Prometheus em `/actuator/prometheus`. Precisamos coletar, armazenar e consultar essas métricas para aplicar o método RED (Rate, Errors, Duration) sem acoplar a aplicação a um agente proprietário neste momento.

## Decisão

Adotar o **Prometheus (`prom/prometheus:v3.16.0`)** em modelo **Pull (scraping)** dentro da rede `observability-net`, raspando `orders-api:8080/actuator/prometheus` a cada `5s`, com retenção de `7d` / `1GB` em volume nomeado `prometheus-data`.

## Consequências

### Positivas
- A aplicação não precisa conhecer o endereço do servidor de monitoramento.
- O próprio Prometheus gera a métrica sintética `up{job="orders-api"}`, permitindo detectar indisponibilidade da instância automaticamente.
- Baixo consumo de memória para o ambiente local do laboratório.

### Negativas / Trade-offs
- Em ambientes dinâmicos com escalonamento efêmero ou jobs curtos (*batch*), o modelo Pull exige *service discovery* ou *Pushgateway* (fora do escopo atual).
- Retenção limitada a 7 dias ou 1 GB exige cuidado caso o volume de séries (*high cardinality*) cresça.
