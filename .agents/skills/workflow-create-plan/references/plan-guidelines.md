# Lightweight Plan Guidelines

## Required sections
- **Goal** (1-3 sentences)
- **Context** (files/constraints/AGENTS references)
- **Out of scope**
- **Phases** (1-3). Each phase:
  - Description (vertical slice)
  - Tasks checklist `- [ ] ...`
  - Verification command(s)
  - `- [ ] STOP. Present changes for review. Do not start next phase.`
- **Next step**

## Rules
- Vertical slices only (not "backend then frontend then tests" unless unavoidable).
- Prefer smallest safe phase first.
- Name public contracts affected (endpoints, DTOs, events, DB schema) when relevant.
- If contract/DB/security/module boundary appears, escalate to OpenSpec.
- Write plan content in English; keep repo domain terms as needed.