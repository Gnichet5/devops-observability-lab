# Centralização de Logs com Grafana Loki e Alloy (Fase 05)

## 1. Arquitetura de logging

1. A aplicação `orders-api` emite logs estruturados em JSON (`logging.structured.format.console=logstash`) na saída padrão (`stdout`), incluindo `@timestamp`, `level`, `logger_name`, `thread_name` e `message` (além de `RequestLoggingFilter` para método HTTP, rota normalizada, status e `durationMs`).
2. O **Grafana Alloy** (`grafana/alloy:v1.22.0`) descobre o container `orders-api` via Docker Engine (`discovery.docker` + `discovery.relabel`), lê o stream de logs (`loki.source.docker`), extrai o campo `level` (`loki.process` com `stage.json` + `stage.labels`) e envia via HTTP POST para `http://loki:3100/loki/api/v1/push` (`loki.write`).
3. O **Grafana Loki** (`grafana/loki:3.7.11`) armazena os chunks e índices TSDB (schema `v13`) localmente em `loki-data` com retenção de 7 dias (`168h`) gerenciada pelo `compactor`.

## 2. Labels de baixa cardinalidade

Apenas labels limitadas e previsíveis são indexadas:
- `service_name` (`orders-api`)
- `environment` (`local-lab`)
- `level` (`INFO`, `WARN`, `ERROR`, `DEBUG`)

**Nunca indexamos** IDs de pedidos, IDs de requisições, trace IDs, timestamps, mensagens completas ou dados de clientes como labels, evitando explosão de cardinalidade no índice do Loki.

## 3. Segurança e limitações do ambiente local

- **Docker socket (`/var/run/docker.sock:ro`):** montar o socket Docker dentro do container do Alloy é uma **concessão exclusiva deste laboratório local**. Mesmo com `:ro`, o acesso ao socket permite chamadas administrativas à API do Docker Engine (não é equivalente a isolamento total).
- **Loki sem autenticação (`auth_enabled: false`):** o Loki nesta configuração *single-binary* não possui autenticação nem TLS, por isso permanece **sem portas publicadas no host**, acessível apenas internamente na rede `observability-net` (`http://loki:3100`).
- **Não é HA de produção:** *replication_factor: 1* e armazenamento em filesystem local atendem ao laboratório, mas em produção exigem object storage (S3/GCS), replicação e separação de componentes (*microservices/scalable mode*).
- **Correlação temporal ≠ tracing:** comparar timestamps entre métricas no Prometheus e logs no Loki ajuda na investigação, mas ainda não identifica uma requisição individual ponta a ponta (isso será resolvido na Fase 06 com OpenTelemetry e Tempo).
