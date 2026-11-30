# Grafana e Dashboards as Code (Fase 04)

## 1. Papel do Grafana no laboratório

O Grafana (`grafana/grafana:13.2.7`) fornece visualização operacional em tempo real sobre as métricas armazenadas no Prometheus, organizado nos grupos **Service Health**, **Request Performance** (método RED) e **Application Runtime**.

## 2. Por que `http://prometheus:9090` e não `http://localhost:9090`

O datasource está configurado com `access: proxy` (consultas feitas pelo **backend do Grafana**, dentro do container `grafana`). Dentro do container, `localhost` aponta para o próprio Grafana, não para o Prometheus. Como ambos estão na rede `observability-net`, o DNS interno do Docker resolve `prometheus:9090` diretamente para o container do Prometheus.

## 3. Persistência do Grafana vs. Provisioning por arquivos

- **Persistência (`grafana-data`):** armazena estado interno do Grafana (usuários, sessões, preferências e eventuais dashboards criados manualmente pela UI).
- **Provisioning por arquivos (`monitoring/grafana/provisioning` e `dashboards/`):** declara o datasource (`prometheus.yaml`) e os dashboards (`orders-api-overview.json`) como código versionado no Git, garantindo que qualquer pessoa que clone o repositório suba o ambiente já configurado sem cliques manuais.
- Caso edições sejam feitas na UI durante ajustes, o JSON deve ser exportado e salvo em `monitoring/grafana/dashboards/orders-api-overview.json`.

## 4. Decisões PromQL no dashboard

- Uso de `$__rate_interval` em `rate()` para respeitar automaticamente o `scrape_interval` de `5s` (`timeInterval: "5s"`).
- Exclusão de `/actuator.*` nas métricas de negócio (`uri!~"/actuator.*"`).
- **Tratamento da taxa de erros 5xx:**
  `(sum(rate(...status=~"5..")) or (sum(rate(...total)) * 0)) / sum(rate(...total))`
  - Quando há tráfego (`total > 0`) e zero erros 5xx, retorna `0%`.
  - Quando não há tráfego (`total == 0`) ou o target está fora, resulta em `NaN` / `No data`, evitando mascarar ausência de dados como `0%` de erro.
- Métricas de JVM Heap (`jvm_memory_used_bytes` / `committed`) são exibidas explicitamente como memória da JVM, não como consumo total do container.

## 5. Instruções para captura manual de screenshots

1. Acesse `http://localhost:3000` e autentique-se com `admin` e a senha definida em `GF_SECURITY_ADMIN_PASSWORD` (padrão local em `.env.example` / `compose.yaml`).
2. Abra o dashboard **Observability Lab → Orders API — Service Overview**.
3. Execute os cenários em `.\tests\generate-traffic.ps1` (`baseline`, `degradacao`, `recuperacao`) e capture prints dos painéis nos três momentos e durante o teste de parada (`orders-api` DOWN/UP).
