# Resumo de Portfólio / Portfolio Summary

---

## Versão em Português

- **Nome do projeto:** `devops-observability-lab`
- **Descrição curta:** Laboratório prático e reproduzível de Observabilidade e SRE (métricas, logs, tracing distribuído, SLOs, alertas, k6 e Game Day) sobre microsserviços Java 21 / Spring Boot em Docker Compose.
- **Descrição técnica detalhada:** Projeto pessoal desenvolvido com assistência de IA e validado por experimentos locais. Implementa dois microsserviços (`orders-api` e `inventory-api`) instrumentados com Micrometer/Prometheus e OpenTelemetry Java Agent (`v2.34.0`), utilizando Grafana Alloy como coletor unificado (logs Docker + OTLP traces), Loki (`v13` TSDB), Tempo (`3.1.1`), Blackbox Exporter, Alertmanager, Dashboards as Code no Grafana, testes automatizados de regras (`promtool test rules`), testes de carga (`k6`) e um exercício completo de resposta a incidentes (`INC-LAB-001`).
- **Stack:** Java 21, Spring Boot 3.5.16, Docker & Docker Compose, Prometheus (`v3.16.0`), Grafana (`13.2.7`), Loki (`3.7.11`), Alloy (`v1.22.0`), Tempo (`3.1.1`), OpenTelemetry (`v2.34.0`), Blackbox Exporter (`v0.29.1`), Alertmanager (`v0.35.1`), k6 (`1.8.3`).
- **Competências demonstradas:**
  - Instrumentação de métricas RED e histogramas SLO (`le="0.5"`).
  - Logs estruturados JSON com baixa cardinalidade de labels e correlação `trace_id`.
  - Rastreamento distribuído W3C `traceparent` entre serviços HTTP.
  - Definição de SLIs, SLOs, Error Budget, Burn Rate e testes unitários de alertas (`promtool`).
  - Triagem e resposta a incidentes orientada por dados (`INC-LAB-001` e post-mortem *blameless*).
- **Resultados observados (experimento `INC-LAB-001`):** detecção em `41s`, reconhecimento em `79s`, mitigação em `110s`, recuperação funcional validada em `185s` (`326` reqs `k6`, `0%` falhas, `652` checks, `p95 = 13,6 ms`), `Success SLI = 64,52%` e `Burn Rate = 346,82x` na janela experimental de 5m.
- **Desafios encontrados:** compatibilidade de `@AutoConfigureObservability` em testes Spring Boot, imagens *distroless* do Loki/Tempo sem shell, remoção do bloco `compactor` no Tempo 3.1.1 e diferenciação entre timeout (`504`) e falha de conexão (`503`).
- **Decisões arquiteturais:** 6 ADRs documentadas (`docs/adr/001` a `006`), incluindo reutilização do Alloy para OTLP, Dashboards as Code e Java 21 isolado em multi-stage build.
- **Limitações:** ambiente local single-node (sem HA/object storage), janelas curtas (`1m`/`5m`) e sampling `100%` exclusivos de laboratório.

---

## English Version

- **Project name:** `devops-observability-lab`
- **Short description:** Hands-on, reproducible Observability & SRE laboratory (metrics, logs, distributed tracing, SLOs, alerting, k6 load testing, and Game Day) for Java 21 / Spring Boot microservices on Docker Compose.
- **Detailed technical description:** Personal laboratory project built with AI assistance and validated through local experiments. Features two microservices (`orders-api` and `inventory-api`) instrumented with Micrometer/Prometheus and OpenTelemetry Java Agent (`v2.34.0`), using Grafana Alloy as a unified collector (Docker logs + OTLP traces), Loki (`v13` TSDB), Tempo (`3.1.1`), Blackbox Exporter, Alertmanager, Grafana Dashboards as Code, automated rule testing (`promtool test rules`), concurrent load testing (`k6`), and a full incident response Game Day (`INC-LAB-001`).
- **Stack:** Java 21, Spring Boot 3.5.16, Docker & Docker Compose, Prometheus (`v3.16.0`), Grafana (`13.2.7`), Loki (`3.7.11`), Alloy (`v1.22.0`), Tempo (`3.1.1`), OpenTelemetry (`v2.34.0`), Blackbox Exporter (`v0.29.1`), Alertmanager (`v0.35.1`), k6 (`1.8.3`).
- **Demonstrated skills:** RED metrics & SLO histograms, structured JSON logging with low-cardinality labels, W3C `traceparent` distributed tracing, SLI/SLO/Error Budget & Burn Rate engineering, `promtool` rule testing, and blameless incident response.
- **Observed results (`INC-LAB-001` local experiment):** first alert at `41s`, operator acknowledgement at `79s`, fault mitigated at `110s`, functional recovery validated at `185s` (`326` k6 requests, `0%` failures, `652` checks passed, `p95 = 13.6 ms`), `Success SLI = 64.52%`, and `Burn Rate = 346.82x` over the 5m experimental window.
- **Challenges solved:** `@AutoConfigureObservability` in Spring Boot tests, distroless Loki/Tempo readiness checks, Tempo 3.1.1 retention schema changes, and distinguishing HTTP `504` timeouts from `503` connection failures.
- **Architectural decisions:** 6 ADRs (`docs/adr/001`–`006`), including Alloy OTLP reuse, Dashboards as Code, and multi-stage Java 21 containers.
- **Limitations:** local single-node setup (no HA/object storage), short experimental windows (`1m`/`5m`), and `100%` trace sampling intended solely for lab validation.
