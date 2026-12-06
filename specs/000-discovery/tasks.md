# L00 task register
All initial statuses TODO. Antigravity may change status only with evidence.
| ID | Task | Evidence/exit condition |
|---|---|---|
| T00 | Sync repo, create branch, check tools/local device authorization | environment.md, sanitized tool versions, branch SHA |
| T01 | Verify candidate repos/commits/licenses/dependencies | research.md with source links and license matrix |
| T02 | Audit Android architecture and feature fit | candidate-matrix.md with file references and risk register |
| T03 | Reproducible builds of feasible top candidates | builds.md with exact commands, versions, logs, artifact hash; failed builds included |
| T04 | G20 stock baseline and candidate smoke/performance if authorized | benchmark-results.md, sanitized evidence; NOT_RUN when unavailable |
| T05 | Current Android emulator compatibility | compatibility.md; distinguish emulator vs physical |
| T06 | D·Assist/D·Feed platform and provider feasibility | integrations.md, supported entry points and fallback, defer G35 checks |
| T07 | Security/privacy/cost review and dependency/license risk | security-cost.md, explicit hard blockers |
| T08 | Recommend base or independent architecture | ADR-0001-proposed.md, weighted matrix and uncertainty |
| T09 | Tester then verifier separate phases | handoff/TESTER.md, VERIFIER.md, reproducible reruns/negative checks |
| T10 | Push sanitized artifacts and submit PR | handoff/WORKER.md, RESULT_PACKET.json, PR link, exact tested SHA |
No product implementation. All G35 physical tests deferred. No publication or stable sign-off. Judge approval required for next lot.
