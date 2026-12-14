---
name: design-proposal
description: Draft a design proposal for Justin's review. Use when a tentatively approved PRD section needs screens, flows or copy.
---

1. Read the PRD section, `docs/decisions/design.md`, and the closest existing design under `docs/shipped/*/design/`.
2. List the product questions the design depends on. If any is open, ask Justin first, with options and a recommendation.
3. Build a clickable mockup as an artifact, using the app's real look and real garden data (crop names, dates, bed sizes). Cover the full, empty and error states, and the largest font scale.
4. Have the `copywriter` subagent rewrite every string in the mockup, screen-reader labels included.
5. Open the proposal with a short summary: the main interaction choices, the alternatives you rejected and why, and the questions left for Justin.
6. Share the link and wait for approval. Iterate on his comments in the same artifact.
7. On approval: link the design from the PRD doc, add the decisions to `docs/decisions/design.md`, and save the source under `docs/in-progress/<feature>/design/`, both in the feature branch's docs PR. That PR doesn't merge to `main` until the feature is built.
