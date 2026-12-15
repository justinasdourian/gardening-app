# PRD: Seed packet scanning

Status: Approved 2026-12-14 · Owner: Justin

## Problem

This feature is for [Tess](https://claude.ai/artifact/HZxCWKUt1sGyCjAtgRmtjW). She reads seed packets closely but can't remember what they said months later, and reading through or organizing a stack of new packets is exactly the kind of chore she puts off.

Entering a packet today in Heirloom means typing crop, variety, year, count and source by hand, which is tedious enough that a whole seed box rarely gets entered. The growing info printed on the back (days to maturity, spacing, depth, sun) has no home in the app at all, so Tess still digs out the packets at planting time and has to sort through them manually. We solve this by making it so that gardeners can photograph a seed packet and get a filled-in Add packet form back, instead of typing every field. Then, the entirety of planning can be done in-app instead of back and forth between seed packets and the app.

An architecture assessment ([doc](https://claude.ai/artifact/HinoXTNUSVSHtBYKV5AHEL)) found this feasible on the phone alone, which is why this PRD comes after a technical look rather than before it.

**Tech spec.** How it's built, the spike's results and the build sequence: [tech spec](https://claude.ai/artifact/EAi73uQyj5M9ULJ2txj2A1).

## What we're building

**Design.** The approved [scanning design](https://claude.ai/artifact/G5MwWkunEsCpyXGsbqDB91) (Justin, 2026-12-14) is the spec for every screen below.

**Scan a new packet.** The Seeds tab's add flow gets a Scan option; design decides where it sits. The gardener photographs the front, then the back, and can retake either. Both sides are required: the back carries the year and growing info, and on a few packets a seed count (most print a net weight instead). Scanning has to work on packets in any condition, from new and sealed to opened, creased, ripped or damaged. When part of a packet is torn away or unreadable, the form fills what it could read, names what's missing in one line, and never guesses; a damaged packet never blocks the scan. The Add packet form opens pre-filled with crop, variety, year, seed count, source and growing info. Source is the brand printed on the front, since that's the name the gardener recognizes at a glance. Amount defaults to Full. Nothing saves until the gardener taps Save, and every existing packet rule (year range, crop matching, variety spelling) still applies. Next to Save, "Save and scan another" saves and goes straight back to the camera, so a whole seed box goes in at one sitting.

**"Do I have this already?"** When a scanned packet matches the crop and variety of a packet the gardener already has, the form says so. With one match, the hint names that packet's year and opens it. With two or more, it gives the count ("You already have 2 Cherokee Purple packets.") and opens a list, newest first. The whole hint is tappable. It's a hint, never a block: two packets of the same variety are fine. It doubles as Tess's quick check in a garden store, before she buys: scan, read the hint, back out without saving.

**Fill in packets you already have.** Edit packet offers "Scan to fill", which fills only the fields that are empty and never overwrites what the gardener typed. It's how a seed box entered before this feature picks up its growing info. It's a nice-to-have: if the tech spec finds it costly, it moves to the backlog rather than holding up the release.

**Simpler packet details.** Two changes to the shipped Seeds screens ship with this feature. The packet sheet shows the amount left as a read-only pill; the gardener changes it in Edit packet. Packets show their year only: "N years old" comes off the Seeds list and the packet sheet.

**Growing info on every packet, and on what's planted from it.** Packets get new optional fields for growing info. Gardeners can type them by hand too, so an unscanned packet isn't second-class. The fields are days to maturity, days to emerge, planting depth and plant spacing: the ones nearly every packet prints in a comparable form. Days to maturity and days to emerge are often printed as ranges, so they hold a low and a high. Row spacing and sun aren't stored as fields, and neither is net weight, which most packets print instead of a seed count. Anything else useful from the back goes to Notes.

Growing info shows on the packet sheet and on every planting linked to that packet, in the bed's planting tray. That's where it pays off: standing at the bed, the gardener can see days to maturity next to the date it went in, which answers Tess's everyday question, "when will this be ready?" It also sets up a later comparison of actual harvests against the packet's promise, so next year's plan is better.

**Estimated ready date.** A planting linked to a packet with days to maturity shows when it should be ready, worked out from the planted date plus days to maturity. It's display only: no reminders, nothing to tap. The packet's number is a promise, and cold weather or poor sun will slow growth, so the display reads as the packet's estimate, never as "ready to harvest". Design decides what it says once that date passes and the crop clearly isn't ready; the simple answer is to stop counting down and say the estimate has passed, without nagging. Anything smarter belongs to the harvest PRD.

**On the phone only.** Scanning works offline on every Android phone the app supports, and sends nothing anywhere. It uses an in-app camera, so it asks for the camera permission once, the first time the gardener scans. Photos and the text read from them stay in memory only until the form closes, so a side can be retaken; only the fields the gardener saves are stored.

**The same reading on every phone.** Every phone reads packets the same way: on-device text recognition, matched against the gardener's own crops and varieties. There's no AI model in this release.

## Success metric

Crop, variety and source are the essentials: a scan fills each exactly right, with no edit, 90% of the time. Days to maturity is a stretch goal at the same 90%. Year, seed count, days to emerge, planting depth and plant spacing are benchmarked and reported with every measurement, but don't hold up release. A field is scored only on packets that print it, and the test set includes opened and damaged packets as well as new ones. A field torn off the packet isn't scored. Whatever lands in Notes is unstructured and isn't scored.

We check it three times. The spike on Dec 14, 2026 scored 23 of Justin's packets; the parser was tuned on those same packets, so its numbers run high. Before release, Justin scans packets from other brands while testing the build. After release, Justin scans his next seed order and we score it the same way.

## What the spike can change

The spike can move two things in this draft: the growing-info field list, and whether the bar is reachable on the phone at all. If it isn't, going online becomes a question again. This PRD stays a draft until the tech spec is done.

## Backlog

These go to the backlog, not this release:

- Compare a scanned packet with the ones you have: an on-device model highlights what differs (variety, year, USDA zone and so on), building on the "Do I have this already?" hint.
- Harvest reminders and harvest logging, including actual versus advertised days to maturity (their own PRD).
- Barcode scanning and a shared packet database.
- Cloud extraction.
- Keeping packet photos.
- Updating a packet's amount from a scan.
- Improve scan accuracy across more brands. The test packets are mostly one brand; Justin will photograph more at a store.
- Smarter reading with Gemini Nano on newer phones, which may read variety names better than text matching.
