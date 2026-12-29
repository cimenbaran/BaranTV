# BaranTV progress

2026-12-29 · Phase 1 gate **NOT PASSED**. No deployment, interactive tests or HOME changes approved. Phase 2 G0–G4 LOCKED until L4 and owner acceptance.

| Task | Scope and exit evidence | Owner | Depends on | Status | Evidence / commit | Next step |
|---|---|---|---|---|---|---|
| L0-01 | Repository, handoff and device audit | Lead | — | DONE | [Baseline](QA_REPORT.md) | No interactive test yet |
| L1-01 | Build, contracts and lifecycle | Lead | L0 | IN_PROGRESS | Contract.kt | Build and lint |
| L1-02 | Discovery, actions and DataStore | Core | L1-01 contracts | IN_PROGRESS | scoped packages | Unit tests and review |
| L2-01 | Native shell, focus, L01–04 | UI | L1-01 contracts | IN_PROGRESS | supplied references | Integrate and test |
| L2-02 | Branding pipeline, L05–06 | Lead | L1-01 contracts | IN_PROGRESS | supplied assets | Resource and interaction checks |
| L3-01 | HOME and independent recovery | Lead | L1–2 | NOT_STARTED | Resolution only | Verify in approved window |
| L4-01 | Diagnostics, deploy scripts and tests | QA | L0 | IN_PROGRESS | Local tools | Review and run checks |
| L4-02 | Release, remote, visual and performance acceptance | Lead | L1–3 | NOT_STARTED | No device trials | Approval required |

One task done, five tasks in progress, two not started. First audit found an empty remote and no local project sources. Dedicated development branch. No commit yet. The exit checks in AGENTS.md and UI_DESIGN.md remain binding.
