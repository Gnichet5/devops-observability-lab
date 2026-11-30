# ADR 006: Objetivos de confiabilidade (SLI/SLO), Alertmanager, Blackbox e k6

- **Status:** Aceito
- **Data:** 2026-11-29

## Contexto

Métricas técnicas isoladas não respondem se o serviço está cumprindo o contrato esperado pelo usuário nem geram alertas acionáveis automaticamente.

## Decisão

Adotar:
- **Recording rules** para SLIs de sucesso (99,9%) e latência ≤ 500ms (95% com bucket `le="0.5"` explícito), error budget e burn rate.
- **Alerting rules** validadas com `promtool test rules` e roteadas ao **Alertmanager (`v0.35.1`)**.
- **Blackbox Exporter (`v0.29.1`)** para sondagem HTTP funcional (`GET /pedidos/1001`).
- **k6 (`1.8.3`)** via `profile: loadtest` para carga concorrente controlada.

## Consequências

- Pipeline completo de confiabilidade reproduzível localmente e validado por testes automatizados de regras.
- Limites temporais (`15s`–`30s`) e janelas (`1m`–`5m`) são didáticos e não substituem avaliação mensal de 30 dias em produção.
