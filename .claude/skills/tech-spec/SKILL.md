---
name: tech-spec
description: Write a tech spec from a tentatively approved PRD and an approved design. Use before any feature build that touches data, navigation or more than one PR.
---

Model it on `docs/shipped/multi-bed/tech-spec.md`.

1. Read the PRD, the approved design, the relevant `docs/decisions/` files and the code the feature touches.
2. Write the spec as a Claude Doc: summary, data model and migration, logic modules, UI state, test plan (including empty states), a strings table (key, text, plural forms) written by the `copywriter` subagent, and a build sequence of PRs that each merge on their own and together cover the whole PRD: about 1,500 changed lines each, excluding tests and schema JSON, each listing the files it creates or changes. The last PR updates the README and drafts release notes.
   For anything that saves, moves, sends or shares data, the spec also answers the `self-review` questions: the order of steps and what a stop, a retry or a removed person does at each.
3. Make the engineering calls yourself and name the alternatives. Effort isn't a reason to drop or postpone part of the PRD (`docs/build-the-right-thing.md`). When a tradeoff would change product behavior or contradict the PRD, put it to Justin as a question with options and a recommendation, and write the spec to the recommendation meanwhile. Don't guess, and don't change the PRD on your own.
4. Once Justin decides, update the PRD doc to match (decisions written into its body, not left as a question list). The PRD is final only when the spec is approved.
5. Run `ready-for-justin`, then share the link for review. On approval, commit it as `docs/in-progress/<feature>/tech-spec.md` on the feature branch, with the PRD synced to link it, in the feature's docs PR. That PR doesn't merge to `main` until the feature is built. Log the decisions in their `docs/decisions/` area files in the first build PR.
