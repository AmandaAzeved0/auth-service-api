# code-quality

## Purpose

Definir os portões de qualidade (quality gates) impostos automaticamente no build do
`auth-service-api`: fronteiras arquiteturais, limites de complexidade e estilo,
nomenclatura, cobertura de testes por camada, execução de testes de integração e
ausência de dados sensíveis em log.

## Requirements

### Requirement: Fronteira arquitetural imposta no build
O build SHALL falhar quando o pacote `domain/` depender de infra pesada (web, JPA/Hibernate,
Spring Data, persistência) ou dos pacotes `application/`/`adapter/`. Anotações de injeção do
Spring (@Service, @Component, @Value) são toleradas no domínio.

#### Scenario: classe de domínio importa infra pesada
- **WHEN** uma classe em `com.amanda.authservice.domain..` depende de `jakarta.persistence..`, `org.springframework.web..`, `org.springframework.data..` ou de `..adapter..`
- **THEN** o teste ArchUnit falha e `mvn verify` retorna erro

#### Scenario: domínio usa apenas anotação de DI
- **WHEN** uma classe de domínio usa `@Service` ou `@Value` mas não depende de infra pesada nem de adapter/application
- **THEN** o teste de arquitetura passa

### Requirement: Limites de complexidade e estilo impostos no build
O build SHALL falhar quando um método exceder complexidade ciclomática 10, ~40 linhas ou
5 parâmetros, ou quando houver catch vazio / exceção usada como fluxo de controle.

#### Scenario: método acima do limite de complexidade
- **WHEN** um método tem complexidade ciclomática maior que 10
- **THEN** o PMD reporta violação e `mvn verify` falha

#### Scenario: catch vazio
- **WHEN** existe um bloco catch vazio
- **THEN** o PMD reporta violação e `mvn verify` falha

### Requirement: Nomenclatura imposta no build
O build SHALL falhar quando uma classe violar as convenções Java ou os sufixos de papel
obrigatórios do projeto.

#### Scenario: sufixo de papel ausente
- **WHEN** uma classe em `port/in` não termina em `UseCase` (ou análogo por camada)
- **THEN** o Checkstyle reporta violação e `mvn verify` falha

#### Scenario: import com wildcard
- **WHEN** um arquivo usa import com `*`
- **THEN** o Checkstyle reporta violação e `mvn verify` falha

### Requirement: Cobertura mínima imposta em camadas
O build SHALL falhar quando a cobertura de linha ficar abaixo de 90% no núcleo
(`domain..service` e `domain..model`) ou abaixo de 70% no total do projeto.

#### Scenario: cobertura do núcleo abaixo do alvo
- **WHEN** a cobertura de linha em `domain..service` é menor que 90%
- **THEN** o JaCoCo check falha e `mvn verify` retorna erro

#### Scenario: cobertura global abaixo do alvo
- **WHEN** a cobertura de linha global é menor que 70%
- **THEN** o JaCoCo check falha e `mvn verify` retorna erro

### Requirement: Testes de integração executados no build
O build SHALL executar os testes de integração `*IT.java` na fase `verify` e contá-los
na cobertura.

#### Scenario: verify executa os ITs
- **WHEN** `mvn verify` roda com Docker disponível
- **THEN** os testes `*IT.java` são executados pelo failsafe e seus resultados contam na cobertura

### Requirement: Ausência de dados sensíveis em log
O sistema SHALL não emitir senha, hash de senha, token ou PII nos logs; dados sensíveis
SHALL ser mascarados.

#### Scenario: log de evento de autenticação
- **WHEN** um evento de login/registro é logado
- **THEN** a saída de log não contém a senha em claro, o hash, nem tokens
