---
name: feedback-gates-over-prose
description: Prefers enforcing engineering standards via build gates, calibrated from measurement, on this learning project
metadata:
  type: feedback
---

Ao definir padrões de engenharia (arquitetura, complexidade, cobertura, nomenclatura), a Amanda prefere que valham como **gates automáticos no build** (ArchUnit, PMD, Checkstyle, JaCoCo) e não só como prosa. Padrões vivem em `openspec/config.yaml` (fonte da verdade) + `CLAUDE.md` (ponteiro); enforcement no `pom.xml`.

**Why:** "garantir por ferramenta, não por boa vontade" — prosa não segura padrão sob pressão. É um projeto de aprendizado/portfólio, então os limites são ajustáveis: se um gate ficar chato, afrouxa o número, não remove a ideia.

**How to apply:** Ao introduzir um padrão, prefira medir primeiro (gates em modo report), calibrar os limites a partir do resultado real, e só então travar (`failOnViolation`/`haltOnFailure=true`). Decisões de fronteira arquitetural foram pragmáticas (ex.: anotações de DI toleradas no domínio). Sempre perguntar antes de rodar build — ver [[feedback-no-compile]].
