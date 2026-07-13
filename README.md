# Auth Service API

Microserviço de **autenticação e autorização** pensado para ser o ponto central de login
de todos os projetos do portfólio (em vez de reimplementar auth em cada app). Construído
com Spring Boot 3 e Java 21, seguindo **arquitetura hexagonal** (Ports & Adapters).

> Projeto de portfólio / aprendizado. As credenciais que aparecem no `docker-compose.yml` e
> no `scripts/vault-init.sh` são **exclusivamente de desenvolvimento local** — segredos reais
> são geridos via HashiCorp Vault, nada sensível fica em arquivo de config.

## Funcionalidades (MVP)

- Registro com validação de email único, senha forte e hash **BCrypt**
- Login com **JWT (RS256)** — access token (15 min) + refresh token rotativo (7 dias)
- Refresh com rotação automática e detecção de reuso; logout com revogação
- Gestão de perfil (ver/atualizar) e de senha (trocar / esqueci / resetar via token por email)
- **Rate limiting** via Redis: 5 tentativas/min por IP no login, bloqueio de conta após 5 falhas,
  3 pedidos/hora no "esqueci a senha"
- Observabilidade: logs JSON estruturados (Log4j2), health checks e métricas (Actuator + Prometheus)
- Documentação automática via OpenAPI / Swagger UI

## Stack

| Camada | Tecnologia |
|--------|-----------|
| Runtime | Java 21, Spring Boot 3.3, Spring Security 6 |
| Persistência | PostgreSQL 16, Spring Data JPA, Flyway |
| Cache / rate limit | Redis 7 |
| Segredos | HashiCorp Vault (KV v2) |
| Tokens | JWT RS256 (jjwt) |
| Observabilidade | Log4j2 (JSON), Micrometer / Prometheus |
| Docs | SpringDoc OpenAPI |
| Testes | JUnit 5, Mockito, Testcontainers, RestAssured, ArchUnit |

## Arquitetura

Hexagonal — o domínio não depende de infraestrutura pesada (regra imposta por ArchUnit):

```
src/main/java/com/amanda/authservice/
├── domain/        model · port/in (use cases) · port/out · service · exception
├── application/   dto (request/response) · mapper
├── adapter/
│   ├── in/web         controllers REST
│   └── out/           persistence · security · cache · vault · email
└── config/        Security, OpenAPI, inicialização
```

## Como rodar local

**Pré-requisitos:** Docker + Docker Compose. (Para rodar a app fora do container: JDK 21 e Maven.)

> Os serviços do compose usam *profiles*, então `docker-compose up` puro não sobe nada —
> use `--profile` como abaixo.

### Opção A — tudo no Docker (mais simples)

```bash
docker-compose --profile app up --build
```

Sobe app + PostgreSQL + Redis + Vault (dev) + inicialização do Vault. A API fica em
`http://localhost:8080`.

### Opção B — infra no Docker, app na IDE / Maven

Útil para desenvolver com hot reload e debug:

```bash
docker-compose --profile infra up        # sobe só postgres + redis + vault
mvn spring-boot:run                       # roda a app localmente na :8080
```

### Acessar

- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8080/api-docs
- **Health:** http://localhost:8080/actuator/health

## Endpoints

Todos sob `/auth`. Públicos: register, login, refresh, forgot/reset password. Os demais exigem JWT.

| Método | Rota | Descrição |
|--------|------|-----------|
| POST | `/auth/register` | Registrar novo usuário |
| POST | `/auth/login` | Autenticar (email + senha) |
| POST | `/auth/refresh` | Renovar access token |
| POST | `/auth/logout` | Revogar refresh token |
| GET | `/auth/me` | Perfil do usuário autenticado |
| PUT | `/auth/me` | Atualizar perfil |
| POST | `/auth/password/change` | Trocar senha (autenticado) |
| POST | `/auth/password/forgot` | Solicitar reset por email |
| POST | `/auth/password/reset` | Resetar senha com token |

## Testes

```bash
mvn test        # testes unitários + arquitetura (não precisa de Docker)
mvn verify      # + testes de integração (Testcontainers — REQUER Docker rodando)
```

## Gates de qualidade

O `mvn verify` roda gates automáticos que **falham o build** em violação. Os padrões de
engenharia completos ficam em [`openspec/config.yaml`](openspec/config.yaml) (bloco `context`).

| Gate | O que impõe | Config |
|------|-------------|--------|
| **ArchUnit** | Fronteira hexagonal: `domain/` não depende de web/JPA/Spring Data/adapters (anotações de DI toleradas); sufixos de papel por pacote | `src/test/.../ArchitectureTest.java` |
| **PMD** | Complexidade ciclomática ≤ 10, método ≤ 40 linhas, ≤ 5 params, sem catch vazio, sem exceção como fluxo | [`config/pmd-ruleset.xml`](config/pmd-ruleset.xml) |
| **Checkstyle** | Convenções Java + sem wildcard imports | [`config/checkstyle.xml`](config/checkstyle.xml) |
| **JaCoCo** | Cobertura de linha ≥ 90% no núcleo (`domain.service`) e ≥ 70% no geral | `pom.xml` (jacoco-maven-plugin) |

Rodar um gate isolado:

```bash
mvn pmd:check
mvn checkstyle:check
mvn test -Dtest=ArchitectureTest
mvn verify        # inclui o check de cobertura do JaCoCo (relatório em target/site/jacoco/)
```

> Projeto de aprendizado: se um limite ficar chato, ajuste-o no config correspondente e
> mantenha o alinhamento com `openspec/config.yaml`.

## Licença

Distribuído sob a licença MIT — ver [LICENSE](LICENSE).
