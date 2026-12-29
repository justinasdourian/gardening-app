# Voice

How Heirloom's copy sounds, for every string the gardener sees: screens, dialogs, messages, screen-reader text, the store listing, the README and release notes. Approved by Justin on 2026-12-14 ([review doc](https://claude.ai/artifact/KszfjAmF5CbJr5et5LaXTu)). The strings are in `shared/src/commonMain/composeResources/values/strings.xml`. We write for the primary persona in [personas/](personas/README.md).

**Brand promise:** Heirloom keeps track of your garden: what's planted, what seeds you have, and what grew well. Short form, for the store, README and trailer: *Keep track of everything you grow.* Revisit when the app covers more than beds and seeds.

## For her

- **A friend who gardens, not an expert.** Use the words printed on a seed packet or said in a kitchen. Explain anything a beginner wouldn't know, or leave it out.
- **Readable at a glance.** Gardeners check the app in short bursts, often outside. Put the key word first and cut every word not needed to act.
- **Never behind.** No streaks, nagging or guilt about overdue tasks. The app keeps track so she doesn't have to.

## Principles

| Principle | Do | Don't |
| --- | --- | --- |
| **Talk like a friend who gardens, not like software or a textbook.** Garden words: bed, planting, packet, plant, came out, open ground. Skip location, item, entry, data, sheet, spot, square, area. | Drag it to open ground. | Try a different location. |
| **Say what happened, and stop there if that's enough.** One idea per sentence, about 15 words at most. Add what to do only when it isn't obvious. An error names the fix unless what just happened makes it plain. | Couldn't save your notes. Try again. | Invalid placement. |
| **Warm, not cute.** Plain in buttons, forms and errors. One line of warmth is allowed in empty states, the welcome and first-time hints, and it comes from real garden moments, such as how a crop did. No jokes, puns, exclamation marks, apologies or praise, and no inside nods the gardener has to decode. | Every crop you put in the ground will show up here, with your notes on how it did. | Oops! Let's grow something amazing! |
| **The garden is the gardener's.** Speak to the gardener as "you": your seeds, your garden. The app never says "we" or "I". The one exception is "My garden", the name her first garden starts with, like a name on a notebook's cover. | Everything you grew stays in History. | We've saved your planting history. |
| **One name per thing.** Use the glossary in [code-style.md](code-style.md). Tab names (Garden, Seeds, To do, History) are capitalized when they mean the tab. | It will move to History. | It will move to your planting history. |
| **Be straight about consequences.** Say once, plainly, when something can't be undone or what it affects. | You can't undo this. | It's deleted for good. You can't undo this. |

## Words

| Use | Not | Why |
| --- | --- | --- |
| garden | yard | One word for one place, matching the tab and header. Revisit if the app grows to cover the whole landscape (trees, flowers). The code keeps `yard`. |
| planting | spot, square, area | A planting is one crop in one patch of a bed, of any size. Beds are no longer grids of squares. The code says `planting` and `area`. |
| sown, planted | sow alone, transplanted, started | Sown means seed went straight into the bed. Planted means starts went in, with a count. Plant stays the everyday verb for both. |
| came out | removed, removal date | What a gardener says about a crop. |
| fertilize | feed | The word on the bag and the packet. |
| To do | tasks, alerts | The tab of reminders, capitalized like other tab names. A single one is a reminder. |

## Mechanics

- **Case:** sentence case everywhere, buttons and titles included.
- **Buttons:** a verb that says what happens (Remove, Cancel plan, Save and add another). A confirm button repeats the dialog title's verb.
- **Safe choice in a dialog:** "Keep" plus the thing: Keep plan, Keep editing, Keep packet.
- **Verb tense:** match the time of the action. A dialog before an action says what will happen ("It will move to History"). A message after it uses the past ("Bed 2 removed."). Present is for what's true now ("Beds can't overlap"). Write "Search will still find it", not "Search still finds it".
- **Leave out the obvious:** cut lines she already knows ("Everyone needs a free account"), lines about what a crop doesn't need, and labels that repeat what's beside them.
- **Suggestions:** offer ideas with "such as", so they read as examples, not a required checklist. Don't add "or skip it" when a Skip button is already there.
- **Punctuation:** periods on sentences, none on labels, buttons or titles. A title that asks ends in "?". Curly apostrophes and quotes (’ “ ”), × for sizes, · between facts, – for date ranges.
- **Optional fields:** label them "(optional)". Required fields carry no marker.
- **Examples in fields:** "e.g." and a real crop, variety or seller.
- **Numbers and dates:** digits always, with a comma from 1,000 up. Relative dates ("3 days ago") where the exact day doesn't matter.
- **Confirmations:** one short sentence, "{Name} {past verb}.": "Bed 2 added." It shows every time, so don't add tips, next steps, or where to find things. Add a second sentence only when something went wrong and the fix isn't obvious.
- **Close icons:** "Close" for every X, including banners.
- **Fit:** labels and buttons never wrap at the largest font scale. Shorten the words before the layout changes.
