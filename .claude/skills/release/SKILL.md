---
name: release
description: Publish a version of Heirloom, from release notes to phones. Use only when Justin asks for a release and gives the version, or to prepare the notes before he does.
---

## Before

1. **List what's new.** Compare the last tag with `main` (`gh api repos/{owner}/{repo}/compare/v<last>...main`). Check project memory for anything that must wait, or must go out in a set order.
2. **Get the notes approved first.** Start from the features' `docs/shipped/<feature>/release-notes.md`. The copywriter writes the final text, then Justin approves it as a doc. Save the approved text in the project files as `release/heirloom-X.Y.Z-notes.md`. If he wants the release out first, tell him the page will show generated notes until his are added.
3. **Merge in order.** Each merge to `main` needs Justin's OK. For stacked PRs, merge the first, point the next at `main`, bring `main` into it and wait for green checks. When two releases depend on each other, publish the first before merging the second, because a release is always built from the tip of `main`.
4. **Rehearse a database change.** If `shared/schemas` has a new version since the last tag, update a filled garden in Heirloom dev from the old build to the new one, and compare them with `scripts/compare-gardens.py`.
5. **Wait for `main`'s own build to pass**, and note the commit.

## Publish

6. Run `gh workflow run release.yml -f version=X.Y.Z`. In a cloud session use `gh api -X POST repos/{owner}/{repo}/actions/workflows/release.yml/dispatches -f ref=main -f 'inputs[version]=X.Y.Z'`. There is no version to change in the repo.
7. When the run passes, check the release:
   - It's marked latest, and its tag is on the commit from step 5.
   - It has `heirloom-X.Y.Z.apk`, `heirloom.apk` (the website's download button) and `heirloom-X.Y.Z.aab` (for Google Play).
   - The certificate's SHA-256 matches the last release. The run's log prints it. **If it differs, stop and tell Justin: nobody should install it.** Android would refuse the update, or a new app would start empty.
   - The APK is `com.garden_planner`, with the right version name and code (1.6.0 is 10600).
8. **Put the approved notes on the page.** Cloud sessions can start a release but can't edit one (403). From the Lenovo, run `gh release edit vX.Y.Z --notes-file <file>`, then open the page and check it. In a cloud session, ask the coordinator to have the Lenovo do it, with Justin's approval attached, or give Justin the text to paste. The release isn't finished until the notes are up.

## Phones

Only when Justin asks. This is a real garden, so go one step at a time and stop at the first surprise.

9. Connect as in `verify-on-phone`. Check that the installed app's version is older and its certificate matches. Open it and note what's in the garden.
10. Install the published APK over it with `adb install -r`. Never uninstall, clear storage or install an older version, even to get past an error.
11. Open the app and check that the garden matches. Leave permission prompts for Justin.
12. For a phone that isn't connected, send the APK's link and the steps.

Then record in project memory what was published, which phones have it, and what's left.
