---
name: feedback-no-compile
description: Always ask before running builds/tests — user decides who compiles and tests
metadata:
  type: feedback
---

Before running build, compile, or test commands (mvn compile, mvn test, docker-compose up, etc.), always ask the user whether they want to do it themselves or if I should run it.

**Why:** User wants to stay in control of when builds and tests run, but is okay with me running them as long as I ask first.

**How to apply:** When a build/test step is needed, ask: "Quer que eu rode o [comando] ou você prefere fazer?" Never run silently.
