---
name: tech-spec
description: Write a tech spec from an approved PRD and design. Use before any feature build that touches data, navigation or more than one PR.
---

Model it on `docs/shipped/multi-bed/tech-spec.md`.

1. Read the PRD, the approved design, the relevant `docs/decisions/` files and the code the feature touches.
2. Write the spec as a Claude Doc: summary, data model and migration, logic modules, UI state, test plan (including empty states), and a build sequence of PRs that each ship on their own.
3. Make the engineering calls yourself and name the alternatives. Put product questions to Justin as options, and don't guess.
4. Share the link for review. On approval, commit it as `docs/in-progress/<feature>/tech-spec.md` on the feature branch, with the PRD synced to link it, in the feature's docs PR. That PR doesn't merge to `main` until the feature is built. Log the decisions in their `docs/decisions/` area files in the first build PR.
