# Glossary

One name per concept, from the database to the UI. Add a new concept here before it shows up in code.

| Term | Meaning |
| --- | --- |
| Bed | A raised bed, laid out as a grid of one-foot squares. Its size is `rowCount` × `columnCount`. |
| Crop | A kind of plant in the user's catalog, such as "Tomato". |
| Variety | An optional cultivar name for a planting, such as "Cherokee Purple". |
| Crop family | The drawings of one kind of crop: a plain one, and others a variety picks. |
| Planting | One crop in one area, from `plantedDate` until `removedDate`. It is *active* while `removedDate` is null. |
| Area | A planting's rectangle inside its bed: `left`, `top`, `width` and `height` in whole eighths of an inch (96 to the foot), in bed coordinates before rotation. Edges shared with a neighbor don't overlap. Sides are at least 16 units (2 in). |
| Sowing | How a crop went in: *Sown* (scattered as seed) or *Planted* (set out as plants). The crop remembers the method last saved. |
| Sown | A planting whose `sowing` is `SOWN`. It has no `plantCount`. |
| Planted | A planting whose `sowing` is `PLANTED`. It has a `plantCount` of at least 1. |
| Zoom to bed | Framing one bed on the map as large as it fits, by tapping its name, or its ground while zoomed out. A shortcut, not a zoom limit: pinching goes to one foot across. |
| New planting | The outline of a planting being sized on the map, before Next opens its form. |
| Planned | An active planting not yet marked planted (`isPlanned`), whatever its date. |
| Garden | One map of beds, with its own name, ZIP code and zone. Seeds, reminders' usual timing and settings cover every garden. It is *removed* once it has a `removedDate`, and keeps its row while History needs it. |
| Open garden | The garden on the map. |
| Record | One item as it is saved online, such as a bed, planting or packet, under its permanent ID. |
| Collection | A set of records saved together: one garden, her seeds or her settings. |
| Permanent ID | A row's `uid`, a random UUID that stays with it on every phone and online. The number `id` is for use inside the app. |
| Yard | A garden's map of its active beds. It is an unbounded grid of one-foot cells; x grows right and y grows down, in feet, and may be negative. The app calls it the *garden*. |
| Footprint | The rectangle of yard cells a bed covers. Odd quarter turns swap its width and height. The bed's wood frame is drawn just outside it. |
| Placement | A bed's yard position (`yardX`, `yardY`, its footprint's top-left corner) and `quarterTurns` (clockwise 90° turns, 0 to 3). |
| Archived | A removed bed that had planting history. It has an `archivedDate`, is off the map and doesn't count toward the 20-bed limit. A bed is *active* while `archivedDate` is null. |
| Clear | To end a planting by setting its `removedDate`. The row stays, unless she removes its garden with its history. |
| Cancel a plan | Clearing a planned planting. The UI calls it this because a planned crop never went in the ground. Its `removedDate` is its `plantedDate` and it is flagged `isCanceled`. |
| Notes | The gardener's free text on a planting (`notes`), up to 5,000 characters, counted in Unicode code points. |
| Canceled | A planned planting that was canceled before it went in the ground (`isCanceled`). It never appears in History, and its notes are read-only. |
| History | The list of every planting that has gone in the ground by today, growing or cleared, in any bed, newest planted first. It is about the plant, not the bed. |
| Packet | One packet of seed in the inventory: a crop, an optional variety, year, count and source, and how much is left. |
| Amount | How much of a packet is left: Full, Some, Low or Empty. |
| Used up | A packet whose amount is Empty. It stays in the inventory but isn't offered for planting. |
| Planted from | A packet a planting in the ground came from: linked, not canceled, planted on or before today. Only these block deleting a packet. |
| Scan | Reading a packet's two sides with the camera to fill in the packet form. |
| Growing info | What a packet says about growing its seed: days to maturity, days to emerge, planting depth and spacing. |
| Suggestion | Typical days to harvest, thin and fertilize for a crop in a zone, asked for by the gardener. |
| Zone | A USDA plant hardiness zone such as "7b". Suggestions use its number. |
| Phone ID | A random ID for this phone, sent with a request so its daily limit can be counted. |
| Days to maturity | Days from planting until the packet expects a crop, one number or a range. |
| Days to emerge | Days until the seed comes up, one number or a range. The app says *days to sprout*. |
| Ready date | The packet's estimate of when a planting will be ready: its planted date plus days to maturity. |
| Reminder | One thing to do for a planting (plant, harvest, thin, fertilize or her own), with its timing and what she did about it. |
| Round | One occurrence of a repeating reminder. An unmarked round gives way to the next. |
| Usual timing | Her default days for a built-in reminder type, used for new plantings. |
| Dismissed | Taken out of To do by Clear reminders, without being marked done. |
| Kept tap | A notification button's tap, written down until answered (iPhone). |
| Harvesting | A planting she has started picking from, by logging a harvest or tapping Start harvest. |
| Harvest | One logged picking: a day and optional details. |
| Harvest animation | What plays after a harvest is logged: the basket filling, or a pop. |
| Place | A harvest's position among all she has logged, in the order logged, from 1. It picks the animation. |
| Pop | A harvest animation with no basket: the crop jumps out of its bed. |
| Harvested | A cleared planting's harvest, from its start to the day it came out. |
