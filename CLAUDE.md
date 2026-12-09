# CLAUDE.md

Project: transfer-status-quarkus. Read `specs/transfer-status-quarkus.md` before anything else.

## Rules
- Java 21, Quarkus, Maven. No Spring dependencies.
- One acceptance criterion at a time: write a failing test, show it failing,
  then write only the code needed to make it pass.
- Stay inside the spec. Ask before adding any dependency.
- Log anything you got wrong, or that I corrected, in `AI_WORKFLOW.md`.
- I am learning Quarkus: the first time you use a Quarkus concept, explain it in
  one or two sentences.
- Never state a result (startup time, memory use) that was not measured.
