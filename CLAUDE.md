# Auth Service — Guia para agentes

Microserviço de autenticação (Spring Boot 3, Java 21, arquitetura hexagonal).

## Padrões de engenharia (fonte da verdade)

Os padrões de arquitetura, estilo de código, tratamento de erros, nomenclatura,
testes/cobertura e observabilidade estão em **`openspec/config.yaml`** (bloco `context`).
**Siga-os ao escrever ou revisar código.** Aquele arquivo é a fonte única — não duplique
as regras aqui; se algo mudar, muda lá.

Resumo dos pontos que mais pegam:

- **Domínio sem infra pesada**: `domain/` não importa web/JPA/Spring Data/persistência/adapter/application. Anotações de DI (@Service/@Component/@Value) são toleradas.
- **Complexidade** <= 10, métodos ~<= 40 linhas, <= 5 params; guard clauses > if aninhado.
- **Erros**: exceções de domínio, catch só na borda (`GlobalExceptionHandler`); nunca catch vazio.
- **Null**: proibido retornar null; `Optional` nas buscas.
- **Nomes**: sufixos de papel obrigatórios (`...UseCase/Service/Adapter/Port/Entity/Request/Response`).
- **DTOs**: records imutáveis.
- **Log**: nunca logar senha/hash/token/PII.

Vários desses padrões viram **gates de build** (ArchUnit, PMD, Checkstyle, JaCoCo) pela
change `openspec/changes/add-quality-gates` — enquanto não aplicada, valem como guia.

## Fluxo de trabalho

- Planejamento e mudanças seguem OpenSpec (`openspec/`). Antes de implementar, confira a
  change ativa e suas tarefas.
- **Sempre pergunte antes de rodar build/test** (`mvn ...`, `docker-compose up`) — a Amanda
  decide quem compila e testa.
