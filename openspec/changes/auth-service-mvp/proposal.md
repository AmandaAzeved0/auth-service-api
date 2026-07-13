## Why

O portfólio da Amanda precisa de um serviço centralizado de autenticação e autorização que possa ser consumido por todos os projetos (Cloudy, FinTrack, LinkSnap, FeedFlow etc.), eliminando a necessidade de reimplementar login em cada aplicação. O MVP cobre o fluxo mais comum — registro, login com JWT, refresh token e gestão de senha — com uma arquitetura hexagonal preparada para evoluir com social login, magic link, API keys e 2FA nas fases seguintes.

## What Changes

- Criação do microserviço Auth Service do zero com Spring Boot 3 e Java 21
- API REST completa para registro, login, refresh token, logout e gestão de perfil/senha
- Autenticação via JWT (RS256) com access token (15min) e refresh token rotativo (7 dias)
- Rate limiting no login via Redis (5 tentativas/min por IP, bloqueio de 15min após 5 falhas)
- Fluxo de "esqueci a senha" com token por email
- Arquitetura hexagonal (Ports & Adapters) com separação clara entre domain, application e adapters
- Infraestrutura local via Docker Compose: PostgreSQL 16, Redis 7, HashiCorp Vault (dev mode)
- Migrações de banco com Flyway (users, refresh_tokens, password_reset_tokens)
- Gestão de segredos exclusivamente via HashiCorp Vault (zero secrets em config files)
- Observabilidade: logs JSON estruturados (Log4j2), health checks (Actuator), métricas (Micrometer)
- Documentação automática via SpringDoc OpenAPI (Swagger UI)

## Capabilities

### New Capabilities

- `user-registration`: Registro de usuário com validação de email único, regras de senha forte e hash BCrypt
- `jwt-authentication`: Login com email/senha, emissão de JWT (RS256), refresh token com rotação automática e logout
- `password-management`: Troca de senha autenticada, fluxo de forgot/reset password via token por email
- `user-profile`: Consulta e atualização de perfil do usuário autenticado (nome, avatar)
- `rate-limiting`: Rate limiting por IP no login e por email no forgot password, via Redis
- `infrastructure`: Docker Compose com PostgreSQL, Redis e Vault; Flyway migrations; Vault init script

### Modified Capabilities

_(Nenhuma — projeto novo, sem capabilities existentes)_

## Impact

- **Código**: Projeto Java/Maven criado do zero em `auth-service-api`
- **APIs**: 9 endpoints REST sob `/auth/*` — todos novos, documentados via OpenAPI
- **Banco de dados**: PostgreSQL com 3 tabelas (users, refresh_tokens, password_reset_tokens)
- **Infraestrutura**: Docker Compose orquestrando 4 serviços (app, postgres, redis, vault)
- **Dependências**: Spring Boot 3, Spring Security 6, spring-cloud-vault, Flyway, Redis, Log4j2, SpringDoc
- **Segurança**: Chaves RSA e credenciais gerenciadas pelo Vault — nenhum secret em arquivos de config
- **Outros projetos**: Uma vez rodando, qualquer projeto do portfólio poderá consumir a API de autenticação
