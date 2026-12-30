---
name: ready-for-justin
description: Check a design, PRD, spec or draft copy against Justin's standing rules before he sees it. Use every time, right before sharing the link, including after a round of his comments.
---

Go through the list with the finished work open. Fix every "no" before you share, and don't send Justin the list. These rules come from drafts he sent back, so a miss usually costs a round.

## The proposal

1. **Is it the best thing for the gardener?** Recommend that, with the tradeoff and why it's worth it. Don't settle for what the current privacy policy or code happens to allow.
2. **Is it the whole right thing, and only that?** Check it against `docs/build-the-right-thing.md`. Nothing is cut, split or put off for effort, a date or a release, and everything in it earns its place with her. Android features never wait for the public iPhone app.
3. **Have you checked what he already decided?** Search `docs/decisions/` and project memory. Don't ask again, and don't quietly reverse a call.
4. **Is every question his to answer?** Product choices go to him with options and a recommendation. Engineering choices don't.
5. **Is new behavior pointed out?** Name anything the PRD doesn't have, such as an extra switch or step.

## The screens

6. **Does a row of similar buttons look even?** No fill, heavier outline or bolder text on one of them: it reads as already selected. Only the icon and label may be colored. The one filled button on a sheet is the exception, when it stands alone as the main action.
7. **Does it follow the app's patterns?** In Settings, each row opens its own page. Compare new screens with the shipped ones and `docs/design-system.md`.
8. **Is red kept for ending or deleting?** Dates and counts are on neutral pills. "You can't undo this." is bold and red, never underlined.
9. **Can she answer from what's on the screen?** If she must choose between two gardens, show both. Skip steps that don't apply to her.
10. **Is the design as big as the problem?** A rare case gets a one-line message, not its own screens.
11. **Does it hold at the largest text size?** No wrapped labels, covered controls or cut-off text. Look at the pictures yourself.

## The words

12. **Has the copywriter seen all of it?** This covers anything in the app or public docs, including the README, release notes and store text.
13. **Can any line go?** Cut what she already knows, what a crop or feature doesn't need, and labels that repeat what's beside them. `docs/voice.md` has the rest.

## The hand-over

14. **Can he open it and comment on it in Claude?** Share a link to a doc or canvas, not a file in a pull request.
15. **Is the message short?** Lead with what he has to decide. Leave out how you got there.

When Justin corrects something that will come up again, add it here in one line, or to the file that owns the subject (`docs/voice.md` for wording, `docs/design-system.md` for looks), in the next PR.
