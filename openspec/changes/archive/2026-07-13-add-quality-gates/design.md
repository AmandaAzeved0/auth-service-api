## Context

O projeto usa Spring Boot 3.3.5, Java 21, Maven, arquitetura hexagonal. O `pom.xml`
atual tem apenas o `spring-boot-maven-plugin`. Os engineering standards vivem em
`openspec/config.yaml`. Esta change materializa a coluna "🔒 gate" da constituição —
transformar guia em enforcement de build. Projeto de aprendizado: preferir configuração
simples e ajustável; se um gate ficar chato demais, afrouxa-se o limite, não se remove a ideia.

## Goals / Non-Goals

**Goals:**
- `mvn verify` falha em: violação de fronteira hexagonal, complexidade > 10, estilo/nome
  fora do padrão, cobertura abaixo do alvo em camadas.
- Testes de integração `*IT.java` passam a executar no build (via failsafe).

**Non-Goals:**
- Pipeline CI/CD remoto (só build local por ora).
- Impor por ferramenta 100% dos princípios "guia" (ex.: "DTO é record", "guard clause"
  em vez de if aninhado) — parte fica em revisão humana/IA.
- Reescrever código existente além do necessário para os gates passarem.

## Decisions

### 1. ArchUnit para as fronteiras da hexagonal (fronteira pragmática)
**Escolha:** dependência `com.tngtech.archunit:archunit-junit5` (test-scope) + uma classe
`ArchitectureTest`. Regra de fronteira **pragmática**: `domain..` não pode depender de
`..adapter..`, `..application..`, `jakarta.persistence..`, `org.hibernate..`,
`org.springframework.web..`, `org.springframework.data..`, `org.springframework.http..`.
Anotações de DI (`org.springframework.stereotype`, `org.springframework.beans.factory.annotation`,
como `@Service`/`@Value`) são TOLERADAS.
**Contexto da decisão:** os 5 serviços de domínio já usavam `@Service` e dois usavam `@Value`.
As alternativas eram (a) refatorar tudo para domínio 100% puro (wiring via @Configuration) ou
(b) tolerar anotações de DI. Escolhida a **(b)**: menos atrito, idiomática em Spring, e ainda
barra o acoplamento que importa (web/persistência/JPA/adapters).
**Consequência:** a constituição (`openspec/config.yaml`) foi ajustada para refletir essa fronteira.
**Alternativas:** deps-maven-plugin (mais grosso, sem semântica de camada); só revisão (sem garantia).

### 2. PMD com ruleset enxuto e customizado
**Escolha:** `maven-pmd-plugin` com `pmd-ruleset.xml` próprio, ativando apenas:
`CyclomaticComplexity` (report level 10), `ExcessiveParameterList` (5), `NcssMethodCount`/tamanho,
`EmptyCatchBlock`, `ExceptionAsFlowControl`, `ReturnEmptyCollectionRatherThanNull`.
`printFailingErrors=true`, `failOnViolation=true` na fase `verify`.
**Rationale:** ruleset default do PMD é barulhento; um conjunto pequeno e alinhado à
constituição evita ruído e mantém o sinal alto.

### 3. Checkstyle para nomenclatura e convenções
**Escolha:** `maven-checkstyle-plugin` com `checkstyle.xml` baseado no Google/Sun style,
mais regras `TypeName`/`RegexpSinglelineJava` para os sufixos de papel obrigatórios e
`AvoidStarImport`. Executa em `verify`, `failsOnError=true`.
**Sufixos:** classes em `port/in` terminam em `UseCase`; `service` em `Service`;
`adapter/**` em `Adapter`; `port/out` em `Port`; entities em `Entity`; DTOs em `Request`/`Response`.
Regra por pacote via `checkstyle` regex ou, se ficar complexo, complementada por uma regra ArchUnit de naming.

### 4. JaCoCo com gate em camadas
**Escolha:** `jacoco-maven-plugin` com dois `check` rules:
- núcleo (`com.amanda.authservice.domain..service`, `..model`) → `LINE` ≥ 0.90;
- global → `LINE` ≥ 0.70.
Merge de execução unit (surefire) + integração (failsafe) antes do check.
**Rationale:** cobre a decisão "90% núcleo / 70% geral" sem exigir 90% de código de
configuração/adapters difícil de testar.

### 5. maven-failsafe-plugin para os ITs
**Escolha:** adicionar `maven-failsafe-plugin` com `integration-test`+`verify` goals; padrão
`*IT.java`. Requer Docker rodando (Testcontainers).
**Consequência conhecida:** os ITs podem falhar na primeira execução (nunca rodaram no build).
Faz parte do escopo estabilizá-los.

### 6. Baseline para dívida existente
**Escolha:** rodar os gates uma vez, medir violações reais, e — se houver muitas — começar
com limites de baseline (ex.: cobertura no valor atual) e apertar gradualmente, OU corrigir
tudo de imediato se o volume for pequeno. Decisão tomada após a primeira medição.
**Rationale:** projeto de aprendizado; não faz sentido travar o build com uma parede de
violações no dia 1.

## Risks / Open Questions

- **Docker nos ITs:** o gate de cobertura depende dos ITs rodarem; sem Docker local o
  `verify` falha. Mitigação: perfil Maven que separa `unit` de `verify` completo.
- **Volume de violações desconhecido** até a primeira execução (ver Decisão 6).
- **Bug já conhecido:** `RegisterUserService` não normalizava email antes de `existsByEmail`.
  RESOLVIDO nesta change (task 1.3): normalização movida para o início do método.
- Sufixo de papel: decidido implementar em ArchUnit (por pacote), não em Checkstyle. Checkstyle
  cobre convenções Java + AvoidStarImport.

## Exceções conscientes

- **Log do reset-token (`LogEmailSenderAdapter`):** o adapter loga o link de reset com o token
  em claro. Isso viola "nunca logar token", mas é o mecanismo de "envio" de email do MVP (não há
  SMTP). Aceito como exceção documentada até existir o Notify Service / SMTP real. Revisão de log
  (task 6.2) confirmou que nenhuma senha ou hash é logado em nenhum outro ponto.
