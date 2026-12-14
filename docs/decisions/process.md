# Build process decisions

How features are split, built, checked and reviewed. Newest first. Each entry records what we decided and why, so we don't relitigate it. Other areas: [decisions index](README.md).

## 2026-12-14: Copywriter role

A fifth role, `copywriter`, owns every word the gardener reads, working from `docs/voice.md` and `docs/personas/`. Justin approved it with two calls:

- **It runs as a subagent** inside designer and architect threads: it rewrites a design proposal's copy and writes each tech spec's strings table. It gets its own thread only for copy audits and store or release copy. Alternative: its own thread every time, rejected as an extra brief and session for routine copy.
- **Copy sign-off gates the merge to `main`**, in the designer's end-of-feature pass, from the same screenshots plus the `strings.xml` diff. Alternative: advisory only, rejected because that pass is the only point where real strings meet real screens.

The designer no longer owns copy. Builders paste strings from the spec and send any missing string to the copywriter.

## 2026-12-12: Fewer build PRs, one phone and design pass per feature

The seed inventory build used close to half a week's usage. It planned 6 build PRs and shipped 10, each in a fresh session that reloaded the rules, spec and code, ran the check, watched CI and merged. Most UI PRs also got their own phone screenshots and design review, some of screens the PR never touched. Flaky view model tests turned the feature branch red twice, and one PR merged before its CI finished. Justin approved these changes:

- **Build PRs run about 1,500 changed lines,** excluding tests and schema JSON, so a feature like seed inventory takes 3 or 4. One PR per session stays: a session that carries several PRs re-reads a growing context on every turn. Alternative: keep the 800-line hand-back, rejected because each split pays the session, check, CI and merge cost again to save context that is mostly cheap cache reads.
- **Each build PR in the spec lists the files it touches,** and the builder reads that section, not the whole spec and design.
- **The phone check and designer sign-off run once per finished feature,** on the feature's new states at default and largest font, before it merges to `main`. Per PR, the builder compares emulator screenshots of changed screens with the design before opening it. The designer reviews a single PR only when it adds a screen with no mockup. Alternative: a phone pass and design review per UI PR, rejected because most of it re-checks work the next PR changes again. The cost: a device-only bug surfaces later in the feature.
- **Screenshots cover only the screens a change touches.** Tests cover the rest.
- **The architect reviews `data/` PRs after they merge into the feature branch,** from the diff in a short session, before the feature merges to `main`. Findings go on the PR, not through relays.
- **`merge-feature-pr.ps1` waits for CI and refuses a red PR.** Builders run each new or changed test class 5 times before pushing.
- **The last build PR updates the README and drafts release notes,** so a release only runs the workflow.

Full analysis: the cost review doc Justin approved on 2026-12-12.
