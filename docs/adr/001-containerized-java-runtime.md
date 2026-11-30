# ADR 001: Utilização de Java 21 LTS containerizado sem alterar o runtime do host

- **Status:** Aceito
- **Data:** 2026-11-29

## Contexto

O ambiente hospedeiro (Windows) possui apenas o Java 8 JRE (`1.8.0_51`) instalado globalmente, enquanto o Spring Boot 3.5.x exige **Java 17 ou superior** (adotaremos **Java 21 LTS**) tanto para compilação quanto para execução.

Alterar ou substituir a instalação global de Java na máquina hospedeira poderia impactar outras ferramentas ou projetos locais e criaria dependência direta da configuração manual do sistema operacional.

## Decisão

Adotar **Java 21 LTS exclusivamente dentro de containers Docker**, utilizando um **Multi-Stage Build**:
- Compilação e execução de testes com `maven:3.9.9-eclipse-temurin-21-alpine`.
- Execução da aplicação em produção local com `eclipse-temurin:21.0.6_7-jre-alpine` e usuário não-root.

O runtime Java 8 instalado no Windows permanece intocado.

## Consequências

### Positivas
- Isolamento completo entre o ambiente da aplicação e o sistema operacional do host.
- Builds reproduzíveis em qualquer máquina com Docker (e em futuros pipelines CI/CD).
- Imagem final enxuta contendo apenas o JRE e o artefato executável (`orders-api.jar`).

### Negativas / Trade-offs
- Exige que o Docker Desktop / Engine esteja ativo para compilar e testar a aplicação.
- Pequeno overhead inicial no primeiro download das imagens base do Docker.
