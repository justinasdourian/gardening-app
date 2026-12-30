---
name: self-review
description: Try to break your own change before opening its PR. Use for any PR that saves, moves, sends, shares or deletes data, changes who can see it, or runs in the background. Skip it for copy, docs and layout changes.
---

The architect reviews this kind of change too. These questions are the ones behind the must-fixes in PRs 167, 169 and 171, so answer them first.

Read your whole diff against its base (`git diff <base>...HEAD`) as if someone else wrote it. For each question that applies, name the line that handles it. If you can't, write a test that tries it. Fix what fails and keep the test.

## Can a garden be lost?

- What if a save lands between reading and finishing, such as a draft that saves as its screen closes? Check again in the same transaction that finishes the job.
- What if the app or server stops after each step? Every stopping point must leave one complete garden that can be found.
- Can a failure look like success? An empty reply, a null and a swallowed exception must all count as failures.
- What if something is deleted, saved, and then comes back, such as through Undo?
- After it works once, save, reopen and do it again. Is everything still there?
- Does an automatic change ever replace or dismiss something she set herself?
- When a name or type changes, does everything stored under the old one still follow?

## What happens on a retry?

- If a reply is lost and the request is sent again, is the result the same, and does the phone still learn what others changed?
- What do two quick taps do, and what does Undo do after them?
- What if the connection stalls halfway through the answer? Put one time limit around the whole call.
- What if two people act at once? Check who and which, by ID, inside the transaction. A check before it, or a count, isn't enough.

## Can the wrong person do this?

- Try it as a stranger, an editor, a removed member and a former owner. Check access against the stored record, not what the request says it is.
- What still works after someone is removed, such as an old link?
- Can one person's request or app version lock out the others?

## Do the tests prove it?

- Is every test the spec names there, and does each fail without the code?
- Does migration test data fill every table, and compare every old column before and after?
- Did each test run on every phone the code is for? The iPhone jobs run only on branches named `claude/ios` or `claude/ios-<topic>`. For a change in `shared/`, push the code to one and link the run.
- What can only a real device or server show? A fake network client can't show a stall.

## In the PR

Add a "Self-review" section of at most five lines: what you tried to break, what you fixed, and what you couldn't test. Don't list questions that didn't apply. A gap in the spec goes to the architect before you build around it.
