## Why

Os engineering standards do projeto (arquitetura hexagonal, limites de complexidade,
política de erros/null, nomenclatura, cobertura, logging) estão documentados em
`openspec/config.yaml` e `CLAUDE.md`, mas hoje valem apenas como **guia** — nada impede
que uma classe de domínio importe Spring, que um método passe de complexidade 10, ou que
a cobertura caia. Prosa não segura padrão sob pressão.

Além disso, o build atual só tem o `spring-boot-maven-plugin`: **não há `maven-failsafe-plugin`**,
então os testes de integração (`*IT.java` — API, persistência, Redis) nunca executam no
`mvn verify`. A cobertura real hoje é desconhecida.

Esta mudança transforma os standards em **gates automáticos**: o build passa a falhar
quando um padrão é violado.

## What Changes

- Adicionar **ArchUnit** (test-scope) com regras que impõem as fronteiras da hexagonal:
  `domain/` não depende de Spring/JPA/adapters; regra de dependência entre camadas.
- Adicionar **PMD** com ruleset customizado: complexidade ciclomática ≤ 10, tamanho de
  método/parâmetros, proibição de catch vazio e de retorno de null onde couber.
- Adicionar **Checkstyle** com regras de nomenclatura (convenções Java + sufixos de papel:
  `...UseCase/Service/Adapter/Port/Entity/Request/Response`) e imports sem wildcard.
- Adicionar **JaCoCo** com gate de cobertura em camadas: ≥ 90% no núcleo (`domain..service`,
  `domain..model` conforme aplicável) e ≥ 70% no geral.
- Adicionar **`maven-failsafe-plugin`** para que os testes de integração `*IT.java` rodem
  no `mvn verify` e contem para a cobertura.
- Fixar máscara de dados sensíveis (senha/hash/token/PII) na configuração de log como
  verificação de revisão (a parte automatizável fica no layout Log4j2; o resto é checklist).

## Impact

- **Build**: novos plugins em `pom.xml` (pmd, checkstyle, jacoco, failsafe, archunit dep).
  O `mvn verify` passa a falhar em violação de arquitetura, estilo ou cobertura.
- **Código**: pode expor violações existentes (ex.: métodos acima do limite, cobertura
  abaixo do alvo, testes de integração que não passavam). Correções entram como tarefas.
- **Configuração**: novos arquivos de regras (`checkstyle.xml`, `pmd-ruleset.xml`) e um
  teto de baseline inicial se houver dívida — para não travar o desenvolvimento de imediato.
- **Sem mudança de comportamento** do serviço: nenhum endpoint, contrato ou regra de
  negócio é alterado. É puramente infraestrutura de qualidade.
- **Não-objetivo**: CI/CD (rodar os gates num pipeline remoto) fica para depois; aqui só
  o build local `mvn verify`.
