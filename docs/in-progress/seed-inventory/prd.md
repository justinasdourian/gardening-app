# PRD: Seed inventory

Status: Approved 2026-12-12 with its design and tech spec · Owner: Justin

## Problem

Seed inventory answers the question a gardener asks at the seed rack or the seed box: do I already have this, how much, and is it still good? Today the answer lives in a shoebox of packets and in memory, so seeds get bought twice or sown past their prime. The app already knows what's in the ground and what's planned. It doesn't know what's on hand to plant next.

## Goals and success

1. See every seed on hand, with how much is left and how old it is, in a few taps.
2. Keep crop and variety names consistent between seeds and plantings, so "Sungold" on the shelf is "Sungold" in the bed.

Success: within a week of release, every packet in Justin's seed box is in the app, entered in one sitting. On his next seed order (catalog season starts in January), he checks the app first instead of the box.

Anything not described here is out of scope. Future ideas live in the [backlog](../../backlog.md).

## What it does

**Seeds tab.** A Seeds tab joins Garden and History and comes first in the bar: Seeds, Garden, History, the order a season runs. The app still opens on Garden, and History's icon becomes a garden journal. It lists packets on hand, grouped by crop and then variety, one row per packet. Each row shows the variety, how much is left and the packet's age ("2024 · 2 years old"). Age comes from the year alone; there are no shelf-life warnings. Used-up packets are hidden from the list.

**Search.** A search box at the top of the Seeds tab narrows the list as you type, matching crop or variety, the same way History's search works. Used-up packets show in results marked "Used up", so at the seed rack the answer is "you had it, buy more".

**A seed entry.** An "Add packet" button floats at the bottom center of the Seeds tab and opens a full-screen form. Each packet is its own entry, grouped under its variety. An entry holds:

| Field | Required | Example |
| --- | --- | --- |
| Crop | Yes | Tomato |
| Variety | No | Sungold |
| Year (packed-for, or harvest year for saved seed) | No | 2025 |
| Amount left | Yes, starts at Full | Full, Some, Low or Empty |
| Seeds in packet | No | 30, copied from the packet |
| Source | No | Baker Creek, saved from our garden |
| Notes | No | Germinated poorly in cold soil |

**Amount left.** A row shows the amount as three seed icons plus the level word. When the seeds-in-packet number is known, it adds an estimate ("about 15 left"), counting Some as half and Low as a fifth; saved seed and seed sold by weight show the level only. After sowing, the user taps the new level. There is no slider, since nobody knows the amount that precisely. Packets are never deleted when empty, so plantings linked to them keep their link. A packet entered by mistake can be deleted, but only while nothing has gone in the ground from it. Planned or canceled plantings linked to it don't block the delete; they just lose the link.

**Packet sheet.** Tapping a packet opens its sheet, which lists the plantings that came from it and have gone in the ground, each with its bed and planted date, a Growing tag while it's in the ground, and a tap through to that planting in History.

**Adding a bed.** Adding a bed is rare once the yard is set up, so the map loses its Add button ([#45](https://github.com/justinasdourian/gardening-app/issues/45)). Instead, pressing and holding open ground shows a bed outline and an "Add a bed" sheet. The user drags the outline to place it and resizes it with the sheet's size steppers. If it overlaps another bed, the outline turns red and Add is disabled until the user drags it or makes it smaller. An empty yard still shows a large "Add your first bed". A new bed takes the next default name ("Bed 3"), renamed afterward from its tray. A one-time tip after the first bed explains press and hold; people upgrading see it once too, since they lose the Add button. TalkBack users add a bed through an accessibility action that places the outline in open ground.

**Map zoom.** The map drops its + and − buttons. Zoom is pinch, or one-finger double-tap and drag on open ground, and one "Fit all beds" button stays. Taps on beds stay instant, so double-tap-and-drag doesn't start on a bed.

**Adding several packets.** In addition to a "Save" button, the seed form has a "Save and add" button that saves the packet and clears the form for the next one while keeping the year and source, so entering a stack of packets doesn't mean reopening the form each time.

**Empty states.** The Seeds tab explains what it's for when no seeds are entered yet. A Seeds tab search with no match says so plainly. The designer writes the copy for both.

**Design.** Accepted by Justin 2026-12-11: [seed inventory design](https://claude.ai/artifact/DXBomAM6bYVZfmS4qPXNMg) (repo source: [design/](design/Main.dc.html)). It covers the Seeds tab, packet form and sheet, planting from a packet, renames, adding a bed and map zoom. The engineering plan and build sequence are in the [seed inventory tech spec](tech-spec.md).

## Seeds and plantings

**One crop list.** Seeds and plantings share the same crops and varieties. Typing a crop or variety in either form suggests names from both, so seeds bought in January show up as suggestions when planting in May ([#44](https://github.com/justinasdourian/gardening-app/issues/44)).

**Fixing names.** A rename fixes a typo ("Tomatoe" to "Tomato") everywhere: seeds, plantings and History, including cleared plantings.

- **Crop.** A pencil on the crop's sheet renames it everywhere. Renaming onto a crop that already exists is blocked, since that would be a merge. A crop with no packets is renamed from a planting's History details. A packet's crop can't be changed once something has been planted from it; a crop typo is fixed with a rename instead.
- **Variety.** There is no rename button. When the user changes the variety in Edit packet and other packets or plantings use that name, the app asks "Rename everywhere, or just this packet?" Changing it to a variety that already exists just moves that packet. A variety with no packet is renamed from a planting's History details.

Type-ahead keeps most typos from happening in the first place, and a name that matches an existing one in any letter case saves with the existing spelling. Suggestions come only from the user's own seeds and plantings, with no built-in crop list.

**Planting from seeds.** When the user plants a crop they have packets for, the form offers those packets ("From Sungold 2025?"). Picking one links the planting to that packet, so History can show which seeds a planting came from and how they did. Linking never changes the packet's amount on its own. Instead, once planting is done, the app asks how much is left in each packet used, using the same Full, Some, Low, Empty picker. It asks at most once per packet per day, and never for planned plantings. Editing a planting can add or change its packet, without the follow-up. History details shows the packet a planting came from. The user can skip both steps.

## Technical notes

- **New table.** Seeds get their own table keyed to the existing crops. Plantings gain an optional link to a seed packet. The migration keeps all data, and a restored backup from today's version migrates when it opens.
- **Renames.** A crop is stored once, so renaming it is one change and History follows it. A variety is text copied onto each planting, so renaming one everywhere rewrites every planting and packet that uses it, while "just this packet" changes one row. Renaming onto a name that already exists is blocked, so no crop is ever deleted.
- **Suggestions widen.** Today crop and variety suggestions come only from plantings. Seeds become a second source, which is why rename ships in the same release.
