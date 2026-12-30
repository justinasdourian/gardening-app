# Build process decisions

How features are split, built, checked and reviewed. Newest first. Each entry records what we decided and why, so we don't relitigate it. Other areas: [decisions index](README.md).

## 2026-12-29: Build the right thing

Drafts kept planning like a team with a calendar: a feature that might miss "the spring release", and a landscape map split into three releases. Justin's rule is that building is as fast as the AI plan he pays for, so effort and dates don't decide what the gardener gets. The rule is in [build-the-right-thing.md](../build-the-right-thing.md).

- **It also says when to say no.** Effort used to limit what we built. Without that limit, the risk is an app with too much in it. Alternative: only ban schedule talk, rejected because nothing would then keep features out.
- **Usage limits and Justin's review time can order work, not shrink it.** Alternative: ignore them, rejected because they are the limits we really have.
- **Build PRs stay about 1,500 lines.** That limit is about how much one session handles well. It never decides what a release holds.
- **One file, with a pointer from `CLAUDE.md`, the roles and the skills.** Alternative: a new skill, rejected because skills don't load by themselves in our sessions and this applies to every scope decision.

## 2026-12-29: Checks before a review, not more reviewers

Three architect reviews in one day found 11 must-fixes, and Justin rejected three versions of one To do button. Each meant another round. Justin approved three skills:

- **`ready-for-justin`** gathers his standing design and copy rules, which were spread over memory and docs. Roles run it before he sees a draft.
- **`self-review`** gives builders the questions behind those must-fixes. The architect still reviews. Alternative: drop that review, rejected because a missed one can cost a garden.
- **`release`** holds the steps from notes to phones. Notes are approved before a release runs, because cloud sessions can't edit a published one.

Rejected: a project manager agent, which adds handoffs to what the coordinator does, and a naming skill, since that work is nearly over.

## 2026-12-28: Cheaper design reviews

One round of an iPhone screenshot review cost about $19, most of a 5-hour usage window. Most of it came from a long session, still holding round one, that kept reprocessing its history at full price; why is unknown. Justin asked for these rules:

- **Each review round is a fresh session,** started from the last review's notes on the PR. Alternative: continue the first session, rejected because every reprocessing pays for all of it.
- **The designer gets one complete set of changed or requested screens,** downscaled. Alternative: send early and partial, rejected because it guarantees another round.
- **Builders fix what a test can catch first:** cut-off labels, covered controls, content off screen.

## 2026-12-24: The merge script counts checks itself

PR 136 merged into `claude/ios` with both iPhone jobs cancelled, because `gh pr checks` exits 0 for cancelled checks. The script now reads the workflow runs, check runs and statuses of the PR's latest commit, and merges only that commit.

- **Required workflows are named in the script:** `Build`, plus `iOS` for `claude/ios` branches. Without the list, a workflow that never started looks like a pass. Alternative: GitHub branch protection, rejected because each new feature branch would need its own rule.
- **Skipped and neutral jobs pass.** A job is skipped when its own condition turns it off, or when an earlier job didn't pass, which already blocks the merge. A required workflow that is skipped as a whole doesn't count as run.

## 2026-12-15: Lighter design sessions

The seed scanning design was the costliest part of that feature. The thread took about 25 turns in under an hour: 9 were single canvas comments, each re-reading a 49 KB prototype file, and every turn carried a heavy start-up read (a whole shipped canvas plus reference docs). Packet photos and the architect's field counts arrived after the first draft and forced a second round. Justin approved these changes:

- **Review comments come in one batch.** Justin leaves canvas comments untagged, then writes "comments are in"; the designer handles them in one pass. Alternative: one turn per tagged comment, rejected because each turn re-pays the whole context for a one-line change.
- **Real material goes in the design brief on day one.** Design still comes before any spike; screens that depend on missing data wait while the designer settles direction. Alternative: spike before design, rejected as slower for features with no data question.
- **Leaner reads and smaller files.** The designer opens only the shipped screens a feature extends, keeps one prototype file per screen group, and re-renders only changed screens at 1x.
- **The copywriter works from a strings table,** and re-checks strings that changed in review, which it didn't before.

Not adopted: moving design or copy off Opus, or wireframes first. Both would cost quality, and this feature's direction calls were settled early on decision cards.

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
