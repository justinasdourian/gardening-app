# PRD: Harvest logging

Status: Approved 2026-12-22, in build · Owner: Justin · [Review doc](https://claude.ai/artifact/1V1pdpucTE9nAXtzJsF7do) · [Tech spec](tech-spec.md) · [Design](design/)

## Problem

Harvest reminders lets Tess tap Start harvest and shows “Harvesting since Jul 14” on the planting. Then the record stops. A Sungold she starts picking in mid-July can produce into October, and in a mild zone well past that. Lettuce gets cut again and again. Between Start harvest and Clear the app records nothing, so what she most wants to learn, which varieties gave the most and for how long, survives only if she types it into Notes.

## Goals

1. Recording a harvest takes a tap or two from the bed, with dirty hands. Gardeners who don’t want to log never have to.
2. Tess can tell at a glance which plantings she’s harvesting from.
3. Next season, what she recorded helps her plan the same variety.

Success: on a real phone, a tomato goes from growing to harvesting to cleared over several weeks with a few harvests logged, and its History entry shows the span and the log. Through the summer, harvests get recorded in the app instead of in Notes.

Anything not described here is out of scope. Future ideas live in the [backlog](../../backlog.md).

## What it does

Reminders already ships Start harvest with a date, “Harvesting since” on the planting, and “Last time, you started harvesting these after 26 days” when she plants the same crop again. This release builds on that.

1. **Log a harvest.** From a growing or harvesting planting’s tray, she adds a harvest: a date (today by default) and an optional description in her own words, such as “A bowl of Sungolds, a few split.” There are no count, weight or unit fields yet.
2. **The first harvest starts harvesting.** Logging a harvest on a growing planting also starts its harvest on that date, with no separate Start harvest step. Start harvest stays for gardeners who never log.
3. **Clear.** Clearing works as it does today. For a harvesting planting, the clear date ends its harvest. To harvest and clear in one step, she turns on “Clear planting” while logging a harvest. It’s off by default and works the same for every crop.
4. **On the bed.** A small basket marks each planting she’s harvesting, on the map and in History.
5. **History.** A planting’s details show its harvest span, such as “Harvested Jul 14 to Oct 2”, and the harvests she logged, newest first. It stays one History record per planting.
6. **Fixing mistakes.** She can edit or delete a logged harvest. Deleting the only one returns the planting to growing, unless she tapped Start harvest herself. Then it stays harvesting from that date. Every clear gets Undo. If she misses it, she can undo the clear from the planting’s History page while nothing else is growing in that spot, and its harvests and notes are kept.

## Learning from past seasons

The app learns from what she recorded. A match on the same variety and packet year counts most, and the same variety from another packet still counts. Reminders already does a first version: a line of text with her past timing beside the packet’s date.

Learning stays as text this release, which keeps the Dec 22 reminders calls intact: ready dates come from the packet, and her own timing is shown, not applied. The line grows to cover how long the harvest lasted, such as “Last year these produced for 11 weeks.” Letting her timing change dates waits until there’s a season of data.

## How it fits with other work

**Harvest reminders** ([PRD](../../shipped/harvest-reminders/prd.md)) shipped first and owns the estimates: ready dates, the To do tab and notifications. This release owns what actually happened. Starting a harvest finishes that planting’s Harvest reminder, as built. Its other reminders, such as Fertilize, continue until she clears it.

**Planting areas.** A harvest belongs to the whole area, sown or planted. Resizing an area mid-harvest keeps one planting and one harvest record.

**History.** On Dec 6 we decided that harvest is not an event and Clear is. This release reverses that in part: harvests get dates and a log, while Clear still ends the planting.

**In the backlog.** Counts or weights parsed from her descriptions with an LLM, once we see how people write them. A “date to clear” reminder she sets, to make room for what goes in next, which waits for USDA zone support like any nudge to clear.
