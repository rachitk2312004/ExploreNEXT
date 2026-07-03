# Incident Response — ExploreNEXT

## Severity levels

| Sev | Definition | Examples | Response |
|-----|-----------|----------|----------|
| **SEV1** | Platform-wide outage or data/financial integrity risk | auth down (no logins), payments double-charging, data loss | Page on-call immediately; all-hands; status page |
| **SEV2** | Major feature broken, no workaround | booking confirm failing, feed down | Page on-call; fix within hours |
| **SEV3** | Degraded / partial, workaround exists | elevated latency, one vertical's search slow | Business-hours; track to resolution |
| **SEV4** | Minor / cosmetic | isolated 4xx, UI glitch | Backlog |

## Roles

- **Incident Commander (IC)** — owns coordination + decisions, not hands-on-keyboard.
- **Ops/On-call** — executes runbooks, mitigations.
- **Comms** — status page + stakeholder updates.
- **Scribe** — timeline in the incident channel.

## Flow

```mermaid
graph LR
  D[Detect: alert/report] --> T[Triage + set Sev]
  T --> M[Mitigate: rollback / scale / flag]
  M --> R[Resolve: root cause fixed]
  R --> P[Postmortem within 48h]
```

1. **Detect** — Prometheus alert (`alert.rules.yml`), user report, or dashboard anomaly.
2. **Declare** — open incident channel, assign IC, set severity.
3. **Mitigate first, diagnose second** — prefer `rollout undo`, scale-out, or disabling the failing path over live debugging. Grab the `correlationId` of failing requests for the timeline.
4. **Communicate** — update status page on SEV1/2 every 30 min.
5. **Resolve & verify** — confirm SLIs recovered in Grafana.
6. **Postmortem** — blameless, within 48h. Template below.

## Common mitigations

| Incident | First mitigation |
|----------|------------------|
| Bad deploy | `kubectl rollout undo deployment/<svc>` |
| Traffic spike | bump HPA `maxReplicas`, raise `DB_POOL_MAX` |
| Dependency down (Redis) | services degrade (cache miss / lock unavailable) — monitor; do not restart-loop |
| Payment webhook storm/failure | pause reconciliation, inspect `finance_webhook_events`, replay after fix |
| Secret leak | rotate per `docs/runbooks.md#rotating-secrets`, invalidate sessions |

## Postmortem template

```
Title / Date / Duration / Severity
Impact: (users, revenue, data)
Timeline: (UTC, from detect → resolve, with correlation IDs)
Root cause:
Trigger:
Detection: (how long to detect? alert or human?)
Resolution: (what fixed it)
Action items: (owner + due date, prioritized) — bias to prevention
Lessons: (what went well / what to improve)
```

## Escalation contacts

Maintain in the internal on-call tool (PagerDuty/Opsgenie). Include: on-call primary/secondary,
DB admin, payment-provider support, cloud support tier.
