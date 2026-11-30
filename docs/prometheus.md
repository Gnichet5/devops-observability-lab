# Prometheus — Coleta e Monitoramento (Fase 03)

## 1. Papel do Prometheus no laboratório

O Prometheus atua como servidor de coleta (*scraping*) e banco de séries temporais (TSDB), consultando periodicamente o endpoint `/actuator/prometheus` da aplicação `orders-api` na rede interna `observability-net`.

## 2. Por que o target usa `orders-api:8080` e não `localhost:8080`

Dentro de containers Docker, `localhost` (ou `127.0.0.1`) aponta para o **próprio container** em execução (neste caso, o próprio container do Prometheus), e não para a máquina hospedeira nem para outros containers.

Como `prometheus` e `orders-api` compartilham a rede dedicada `observability-net`, o DNS embutido do Docker resolve o nome do serviço `orders-api` diretamente para o IP interno do container da aplicação na porta `8080`.

## 3. Configuração aplicada

- **Imagem:** `prom/prometheus:v3.16.0`
- **Porta:** `127.0.0.1:9090:9090` (restrita ao host local)
- **Scrape interval:** `5s` | **Scrape timeout:** `3s`
- **Retenção:** `7d` (tempo) e `1GB` (tamanho) em volume nomeado `prometheus-data`
- **Configuração montada:** `./monitoring/prometheus/prometheus.yml` em modo somente leitura (`:ro`)
- **Admin API / Lifecycle:** desabilitados por padrão (sem `--web.enable-admin-api`)

## 4. Validação da configuração com `promtool`

```powershell
docker compose exec prometheus promtool check config /etc/prometheus/prometheus.yml
```

## 5. Método RED aplicado

- **Rate:** taxa de requisições por segundo (`rate(http_server_requests_seconds_count[1m])`)
- **Errors:** percentual de respostas `5xx` sobre o total de requisições de negócio
- **Duration:** latência média e percentil 95 (`histogram_quantile(0.95, ...)`)

## 6. Limitações identificadas nesta etapa

- Ainda não há dashboards visuais persistentes (serão adicionados na Fase 04 com Grafana).
- O Prometheus coleta apenas métricas numéricas; não há correlação com logs centralizados (Fase 05) nem traces distribuídos (Fase 06).
- Em janelas sem tráfego, cálculos de divisão (como taxa de erro %) retornam `NaN` ou vazio se não forem tratados.
