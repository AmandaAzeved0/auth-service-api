## Context

O Auth Service é um microserviço greenfield que será o ponto central de autenticação para todos os projetos do portfólio. Não há código existente — o projeto parte do zero com Spring Boot 3, Java 21, arquitetura hexagonal, e infraestrutura orquestrada via Docker Compose (PostgreSQL 16, Redis 7, HashiCorp Vault).

A documentação de requisitos já está detalhada no Obsidian, cobrindo 9 endpoints, modelo de dados, decisões de segurança e stack completa. O MVP foca exclusivamente na Fase 1 (JWT + email/senha), deixando social login, magic link, API keys e 2FA para fases futuras.

## Goals / Non-Goals

**Goals:**
- Implementar todos os 9 endpoints do MVP (register, login, refresh, logout, me, update profile, change/forgot/reset password)
- Arquitetura hexagonal com separação clara entre domain (zero dependências externas), application (DTOs/mappers) e adapters (web, persistence, security, cache, vault, email)
- JWT assinado com RS256 (chave RSA do Vault), refresh token com rotação automática
- Rate limiting via Redis no login e forgot password
- Zero secrets em arquivos de configuração — tudo via HashiCorp Vault
- Docker Compose funcional: `docker-compose up` e o ambiente completo sobe
- Migrações automáticas com Flyway no startup

**Non-Goals:**
- Social login (Google/GitHub) — Fase 2
- Magic link / passwordless — Fase 3
- API keys para service-to-service — Fase 4
- TOTP 2FA — Fase 5
- Integração com Keycloak — Fase 6
- Frontend / UI de login
- Deploy em produção / Kubernetes
- Envio real de emails (MVP usa log do email; SMTP configurável para quando houver Notify Service)

## Decisions

### 1. Arquitetura Hexagonal (Ports & Adapters)

**Escolha:** Separação em `domain/` (model, port/in, port/out, service, exception), `application/` (dto, mapper) e `adapter/` (in/web, out/persistence, out/security, out/cache, out/vault, out/email).

**Alternativas consideradas:**
- Layered architecture (controller → service → repository): mais simples, mas acopla domain à infraestrutura.
- Clean Architecture completa: overhead desnecessário para um serviço focado.

**Rationale:** A hexagonal permite trocar adaptadores sem tocar no domínio (ex: trocar Redis por Caffeine, ou SMTP por integração com Notify Service). O domínio não importa nada de Spring.

### 2. JWT com RS256 + Refresh Token Rotativo

**Escolha:** Access token JWT assinado com RS256 (chave RSA 2048-bit do Vault, 15min TTL). Refresh token é UUID opaco armazenado como SHA-256 no banco (7 dias TTL) com rotação automática.

**Alternativas consideradas:**
- HMAC (HS256): mais simples, mas não permite validação distribuída sem compartilhar a secret key.
- JWT como refresh token: desnecessário e dificulta revogação.

**Rationale:** RS256 permite que outros serviços validem tokens com a chave pública sem acesso à chave privada. Rotação do refresh token detecta roubo (reuso de token revogado invalida toda a família).

### 3. HashiCorp Vault para Gestão de Segredos

**Escolha:** Vault KV v2 para armazenar credenciais de banco, chaves RSA, config SMTP e Redis. Integração via `spring-cloud-vault` que injeta secrets como properties no bootstrap.

**Alternativas consideradas:**
- `.env` / variáveis de ambiente: simples para dev, mas inseguro para produção.
- AWS Secrets Manager / Azure Key Vault: vendor lock-in.

**Rationale:** Vault roda local via Docker em dev (modo dev com root token) e em produção com AppRole. Mesma instância pode servir outros projetos do portfólio com policies separadas.

### 4. Redis para Rate Limiting e Cache

**Escolha:** Redis 7 como backend para rate limiting (sliding window por IP no login, por email no forgot password) e para blacklist de access tokens no logout.

**Alternativas consideradas:**
- Caffeine (cache local in-memory): não funciona se a aplicação escalar horizontalmente.
- Bucket4j: bom, mas adiciona uma dependência; Redis já resolve.

**Rationale:** Redis é necessário para rate limiting distribuído. Também serve como cache para blacklist de tokens revogados (TTL = tempo restante do token).

### 5. Flyway para Migrações

**Escolha:** Flyway com scripts SQL versionados (V1, V2, V3) executados automaticamente no startup.

**Alternativas consideradas:**
- Liquibase: mais features, mas XML/YAML verboso para o que precisamos.
- JPA auto-ddl: inadequado para produção.

**Rationale:** Flyway é direto, usa SQL puro, e integra nativamente com Spring Boot. Migrações são idempotentes e versionadas.

### 6. Docker Compose para Orquestração Local

**Escolha:** `docker-compose.yml` com 4 serviços: app (multi-stage build), postgres (16-alpine), redis (7-alpine), vault (dev mode). Script `vault-init.sh` popula segredos automaticamente.

**Rationale:** `docker-compose up` deve ser suficiente para rodar o ambiente completo. Health checks garantem ordem de inicialização.

## Risks / Trade-offs

- **[Vault em dev mode perde dados ao reiniciar]** → Script `vault-init.sh` re-popula automaticamente. Em produção, Vault roda com storage backend persistente.
- **[Access token não é revogável instantaneamente]** → Blacklist no Redis com TTL. Janela máxima de 15min (TTL do access token). Aceitável para MVP.
- **[Envio de email não implementado de verdade no MVP]** → `EmailSenderPort` com adapter que loga o conteúdo. Substituível por SMTP ou Notify Service via novo adapter sem tocar no domínio.
- **[Testcontainers exige Docker rodando para testes de integração]** → Aceitável — CI (GitHub Actions) suporta Docker. Testes unitários do domain não precisam de Docker.
- **[spring-cloud-vault adiciona complexidade no bootstrap]** → Justificado pela segurança. Fallback: se Vault não estiver acessível em dev, usar profile com properties locais.
