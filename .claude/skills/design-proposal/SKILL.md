---
name: design-proposal
description: Draft a design proposal for Justin's review. Use when a tentatively approved PRD section needs screens, flows or copy.
---

1. Read the PRD section, `docs/design-system.md` and `docs/decisions/design.md`. From shipped designs under `docs/shipped/*/design/`, open only the screen files the feature extends (the brief names them), never a whole canvas. Read the canvas type's reference files only when a task needs one.
2. Check the brief for the real material the design depends on: sample photos, example data, spike or architect findings. Use the architect's written findings instead of re-reading raw photos. If screens depend on data that hasn't arrived, settle the direction first (entry point, flow, layout) and leave those screens until it lands.
3. Design the whole feature, not a first version of it, and leave out what doesn't earn its place (`docs/build-the-right-thing.md`). List the product questions the design depends on. If any is open, ask Justin first, with options and a recommendation.
4. Build a clickable mockup as an artifact, using the app's real look and real garden data (crop names, dates, bed sizes). Keep one file per screen group, about 10 KB or less, linked into the flow, so a change touches one small file. Cover the full, empty and error states, and the largest font scale.
5. Hand the `copywriter` subagent a table of every string (screen-reader labels included), not the canvas, and paste its rewrites back.
6. Open the proposal with a short summary: the main interaction choices, the alternatives you rejected and why, and the questions left for Justin.
7. Run `ready-for-justin`, then share the link and wait. Justin leaves canvas comments untagged and then writes "comments are in" in the thread. Read all open comments in one pass, change only the screen files they name, reply in each comment thread, then post one summary. Re-render only the changed screens. Before each new round, send the strings that changed back to the copywriter and run `ready-for-justin` again.
8. On approval: link the design from the PRD doc, add the decisions to `docs/decisions/design.md`, and save the source under `docs/in-progress/<feature>/design/`, both in the feature branch's docs PR. That PR doesn't merge to `main` until the feature is built.
