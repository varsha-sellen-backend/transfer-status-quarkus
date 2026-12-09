# AI workflow log

Short log of what the AI assistant got wrong, or what Varsha corrected, while
building this project. Newest entries at the bottom.

| Date | Step | What went wrong or was corrected | Fix |
|---|---|---|---|
| 2026-12-09 | Plan | The plan listed criterion 8 as "Dev Services for Kafka and PostgreSQL" with no caveat. In the build sandbox, Docker Hub was rate-limited and the deprecated `kafka-native` Dev Services provider never became ready. | Tests ran with environment-only overrides (`QUARKUS_KAFKA_DEVSERVICES_PROVIDER=upstream-kafka-native` and mirror image names). Nothing committed depends on them. |
| 2026-12-09 | Criteria 2 + 4 | The red-step commit message first said the entity test "was run separately once the entity existed", which would not have shown it failing. | Amended before pushing: its red state is the compile error. |
| 2026-12-09 | Criteria 2 + 4 | `returns404ForUnknownTransfer` passed before any code existed, because Quarkus answers 404 for unknown paths. A test that cannot fail proves nothing. | Called out in the commit; criterion 6 replaced it with a check on the problem+json body, which did fail first. |
| 2026-12-09 | Criterion 1 | The plan said `TransferEvent` would be a sealed type with three records. All three events have the same fields, so that was more code for no gain. | One record with an `EventType` enum. |
| 2026-12-09 | Criterion 7 | The health tests passed on the first run, because the datasource and messaging extensions add their own checks. Only the metrics test was red. | Recorded in the commit; the health tests stay as a guard. |
| 2026-12-09 | Criterion 9 | The first compose healthcheck used bash's `/dev/tcp` under `sh` (dash in the Temurin image), so the app was reported unhealthy although it was up. | Switched to `curl -fsS .../q/health/ready`. |
| 2026-12-09 | Criterion 9 | The plan assumed the generated UBI Dockerfile. Its base image could not be pulled in the sandbox, so it could not be verified. | Replaced with an Eclipse Temurin JRE base that the smoke test ran against. |
