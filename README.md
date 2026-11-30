# DevOps Observability Lab

> Laboratório pessoal de **Observabilidade e Engenharia de Confiabilidade (SRE)** desenvolvido com assistência de IA e validado integralmente por experimentos locais reproduzíveis em Docker Compose. Não representa um sistema comercial nem experiência em ambiente de produção.

---

## 1. Visão geral

Este repositório implementa uma stack completa de observabilidade (**métricas, logs, traces e confiabilidade**) sobre dois microsserviços Java 21 / Spring Boot (`orders-api` e `inventory-api`), permitindo detectar degradações via **SLIs/SLOs**, investigar a causa raiz com correlação **Prometheus → Loki ↔ Tempo**, executar testes de carga com **k6** e conduzir exercícios de **Game Day** (`INC-LAB-001`).

---

## 2. Problema abordado

Em sistemas distribuídos, saber apenas que um processo responde `HTTP 200` em `/actuator/health` não detecta lentidão severa em rotas específicas, falhas parciais de dependências ou consumo acelerado de orçamento de erro. O laboratório resolve esse problema integrando os três pilares da observabilidade e práticas de SRE em um ambiente local versionado como código.

---

## 3. Arquitetura

```mermaid
flowchart LR
    Client["Cliente / k6 / Game Day"] -->|HTTP :8080| Orders["orders-api (Java 21 + OTel Agent)"]
    Orders -->|HTTP :8081 + traceparent| Inventory["inventory-api (Java 21 + OTel Agent)"]

    Prom["Prometheus :9090"] -->|Scrape 5s| Orders
    Prom -->|Scrape 5s| Inventory
    Prom -->|Probe| Blackbox["Blackbox Exporter :9115"]
    Blackbox -->|GET /pedidos/1001| Orders
    Prom -->|Alertas| AM["Alertmanager :9093"]

    Orders -.->|stdout JSON| Alloy["Grafana Alloy :12345"]
    Inventory -.->|stdout JSON| Alloy
    Orders -->|OTLP HTTP :4318| Alloy
    Inventory -->|OTLP HTTP :4318| Alloy

    Alloy -->|Push Logs| Loki["Grafana Loki :3100"]
    Alloy -->|OTLP Traces| Tempo["Grafana Tempo :3200"]

    Grafana["Grafana :3000 (Dashboards as Code)"] --> Prom
    Grafana --> Loki
    Grafana --> Tempo
```

---

## 4. Stack tecnológica

| Camada | Tecnologia | Versão fixada |
| :--- | :--- | :--- |
| **Aplicações** | Java 21 LTS + Spring Boot | `3.5.16` |
| **Instrumentação** | Micrometer Prometheus + OpenTelemetry Java Agent | `v2.34.0` (SHA-256 verificado) |
| **Métricas & Regras** | Prometheus + `promtool` | `v3.16.0` |
| **Monitoramento Black-box** | Prometheus Blackbox Exporter | `v0.29.1` |
| **Alertas** | Alertmanager | `v0.35.1` |
| **Logs & Coleta** | Grafana Loki + Grafana Alloy | `3.7.11` / `v1.22.0` |
| **Tracing Distribuído** | Grafana Tempo | `3.1.1` |
| **Visualização** | Grafana OSS (Provisioning as Code) | `13.2.7` |
| **Testes de Carga** | Grafana k6 (`profile: loadtest`) | `1.8.3` |

---

## 5. Decisões de engenharia

Documentadas em ADRs na pasta `docs/adr/`:
- [ADR 001](docs/adr/001-containerized-java-runtime.md): Java 21 containerizado com multi-stage build sem alterar o runtime do host.
- [ADR 002](docs/adr/002-prometheus-pull-monitoring.md): Monitoramento *pull* com Prometheus (`scrape_interval: 5s`).
- [ADR 003](docs/adr/003-dashboards-as-code.md): Datasources e dashboards do Grafana versionados como código.
- [ADR 004](docs/adr/004-centralized-container-logging.md): Centralização de logs JSON com Alloy e Loki (single-binary).
- [ADR 005](docs/adr/005-distributed-tracing-with-alloy.md): Reutilização do Alloy como receptor OTLP para o Tempo.
- [ADR 006](docs/adr/006-reliability-objectives-and-alerting.md): SLIs/SLOs, recording/alerting rules, Blackbox e k6.

**Nota de segurança (Docker Socket):** o container `alloy` monta `/var/run/docker.sock:ro` para descoberta de logs. Mesmo em modo somente leitura, o acesso ao socket permite chamadas à API do Docker Engine; trata-se de uma concessão exclusiva para laboratório local, nunca recomendada sem isolamento adicional em ambientes multi-tenant ou de produção.

---

## 6. Pré-requisitos

- Docker Desktop / Docker Engine ativo
- Docker Compose v2+
- Git e PowerShell (Windows) ou terminal compatível

> Não é necessário instalar Java 21, Maven ou k6 no sistema operacional hospedeiro.

---

## 7. Quickstart

```powershell
# 1. (Opcional) Copie as variaveis de exemplo
Copy-Item .env.example .env

# 2. Valide o compose e suba toda a stack
docker compose config
docker compose up -d --build

# 3. Verifique o estado dos containers
docker compose ps
```

---

## 8. Interfaces disponíveis (restritas a `127.0.0.1`)

| Serviço | URL local | Observação |
| :--- | :--- | :--- |
| **Grafana** | http://localhost:3000 | Login: `admin` / senha em `GF_SECURITY_ADMIN_PASSWORD` |
| **Service Overview** | http://localhost:3000/d/orders-api-overview | Métricas RED, JVM e logs |
| **Logs & Diagnostics** | http://localhost:3000/d/orders-api-logs | Streams e filtros LogQL |
| **Reliability & SLO** | http://localhost:3000/d/orders-api-reliability | SLIs, Error Budget, Burn Rate, Blackbox e Alertas |
| **Prometheus** | http://localhost:9090 | Targets, PromQL e Alertas |
| **Alertmanager** | http://localhost:9093 | Alertas ativos e agrupamento |
| **Alloy UI** | http://localhost:12345 | Status dos pipelines de logs e OTLP |
| **Orders API** | http://localhost:8080/pedidos/1001 | Endpoint principal da aplicação |

---

## 9. Métricas, logs e traces

- **Métricas:** `/actuator/prometheus` com histograma explícito `le="0.5"` (500 ms) para `http_server_requests_seconds_bucket`. Veja [docs/promql-queries.md](docs/promql-queries.md).
- **Logs:** JSON nativo (`logstash`) com campos independentes (`method`, `route`, `status`, `duration_ms`, `service_name`, `trace_id`, `span_id`, `trace_flags`). Veja [docs/logql-queries.md](docs/logql-queries.md).
- **Traces:** OpenTelemetry Java Agent (`always_on` exclusivo do lab) propagando `traceparent` entre `orders-api` e `inventory-api`, com navegação bidirecional **Loki ↔ Tempo**. Veja [docs/traceql-queries.md](docs/traceql-queries.md).

---

## 10. Engenharia de confiabilidade

- **SLOs experimentais:** Sucesso `99,9%` (`status!~"5.."`), Latência `95,0%` (`<= 500 ms`) e Disponibilidade Blackbox `99,9%` sobre `uri=~"/pedidos/.*"`.
- **Regras validadas:** `promtool check config`, `promtool check rules` e `promtool test rules` em `monitoring/prometheus/tests/rules-test.yml`.
- **Runbooks:** `docs/runbooks/orders-api-down.md`, `high-error-rate.md` e `dependency-latency.md`.

---

## 11. Testes de carga

Execução via container `k6` (`profile: loadtest`), 1 requisição por iteração:

```powershell
docker compose run --rm -e SCENARIO=baseline -e RATE=5 -e DURATION=60s k6 run /scripts/orders-load-test.js
docker compose run --rm -e SCENARIO=degradacao -e RATE=5 -e DURATION=60s k6 run /scripts/orders-load-test.js
docker compose run --rm -e SCENARIO=recuperacao -e RATE=5 -e DURATION=60s k6 run /scripts/orders-load-test.js
```

---

## 12. Estudo de caso: Game Day `INC-LAB-001`

Durante o exercício controlado [INC-LAB-001](docs/incidents/INC-LAB-001.md) (cenário oculto `dependency-errors` revelado ao final via `reveal-incident.ps1`):
- A `orders-api` passou a retornar `HTTP 502` na rota `/pedidos/{id}/disponibilidade`, derrubando o `Success SLI` para **64,52%** e elevando o `Burn Rate (5m)` para **346,82x**.
- A correlação **Alertmanager → PromQL por rota → Tempo (`trace_id=2c22a6a161a0cf1e5b30cc09e3deaa9a`) → Loki** isolou a falha como HTTP 500 originada na `inventory-api`.
- Veja o post-mortem completo em [docs/incidents/postmortem-INC-LAB-001.md](docs/incidents/postmortem-INC-LAB-001.md).

---

## 13. Resultados observados (experimentos locais)

- **Detecção e resposta no `INC-LAB-001`:** primeiro alerta em `41s`, reconhecimento pelo operador em `79s`, interrupção da falha em `110s` e recuperação funcional validada em `185s`.
- **Recuperação validada (`k6`):** `326` requisições, `0%` de falhas, `652` checks aprovados e latência `p95 = 13,6 ms`.
- **Consumo de recursos:** ~`1,23 GiB` a `1,51 GiB` somados nos 9 containers em execução local.

---

## 14. Apresentação visual (Screenshots)

Adicione suas capturas reais em `docs/evidence/screenshots/` ao revisar as interfaces locais:

- [ ] **Service Overview:** `http://localhost:3000/d/orders-api-overview`
- [ ] **Logs & Diagnostics:** `http://localhost:3000/d/orders-api-logs`
- [ ] **Reliability & SLO:** `http://localhost:3000/d/orders-api-reliability`
- [ ] **Trace View (dois serviços):** `Explore → Tempo` com trace envolvendo `orders-api` e `inventory-api`
- [ ] **Alertmanager durante incidente:** `http://localhost:9093`
- [ ] **Recuperação após mitigação:** painel de SLIs retornando a `100%`

---

## 15. Estrutura do repositório

```text
devops-observability-lab/
├── app/                         # orders-api (Spring Boot 3.5, Java 21, Dockerfile)
├── services/inventory-api/      # inventory-api (Spring Boot 3.5, Java 21, Dockerfile)
├── monitoring/
│   ├── prometheus/              # prometheus.yml, rules/ e tests/ (promtool)
│   ├── blackbox/                # blackbox.yml
│   ├── alertmanager/            # alertmanager.yml
│   └── grafana/                 # provisioning/ e dashboards/ (JSON)
├── logging/                     # loki-config.yaml e config.alloy (logs + OTLP)
├── tracing/                     # tempo-config.yaml
├── tests/
│   ├── k6/                      # orders-load-test.js
│   ├── gameday/                 # start, stop, check e reveal-incident.ps1
│   └── generate-traffic.ps1     # gerador sequencial PowerShell
├── docs/                        # ADRs, guias PromQL/LogQL/TraceQL, runbooks, incidentes e evidências
├── compose.yaml
├── .env.example
└── .gitignore
```

---

## 16. Limitações e encerramento do ambiente

- **Limitações:** janelas de `1m`/`5m` e `always_on` (100% sampling) são exclusivamente didáticas e não comprovam SLO mensal de produção; Loki/Tempo em modo local sem HA nem autenticação permanecem sem exposição pública; k6 compartilha recursos do mesmo host.
- **Encerramento:**
  ```powershell
  # Parar containers preservando volumes e dados históricos
  docker compose down

  # (Opcional) Remover também volumes persistentes
  docker compose down -v
  ```
