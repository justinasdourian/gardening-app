# Suggestions decisions

Crop timing suggestions. Newest first. Other areas: [decisions index](README.md).

## 2026-12-29: Accuracy retest passed

With zones 4, 7 and 9, every type passed in every zone: harvest 99.3%, thin 100% (sown crops only, since a planted one is never thinned), fertilize 95.8%. The worst harvest miss was 25%. The first run had two harvest answers more than a third off (planted basil, and zone 9 strawberries), so the prompt now says she plants at the usual time and that a seedling has already done some growing. Cases are in [`server/accuracy/`](../../server/README.md).

## 2026-12-28: Crop timing suggestions, design

Approved by Justin with the [design](../in-progress/crop-timing/design/Main.dc.html) ([canvas](https://claude.ai/artifact/CGQQQptdLSgrPDRAQwdQ9S)) and [tech spec](../in-progress/crop-timing/tech-spec.md). The build PRs log the engineering decisions here.

- **She asks with a tap.** Suggest timing sits on the map tray when there is no harvest date, and under a planting's reminders. Rejected: filling in timing without a tap, and asking inside the planting form, which slows down recording a planting.
- **Dates fill in directly, with Undo.** Rejected: a review sheet, which adds a step.
- **Only what the crop needs shows.** Nothing says a crop needs no thinning. If Fertilize is off in Settings, its dates come with an Add button.
- **"Suggested for zone 7b" shows only inside the opened reminder.** Rejected: a label on every line, and a sparkle icon, which names the technology.
- **Packet timing and dates she set stay.** A suggestion replaces the usual Thin and Fertilize timing. Her changed dates aren't reused next season; she sees the "Last time" line.
- **Changing the crop, variety or method clears suggested dates she hasn't touched** and offers Suggest timing again. Rejected: keeping dates that belonged to the old crop.
- **One sheet the first time** asks for her ZIP code and says suggestions come from AI and may be wrong. What gets sent is in the privacy policy, not in the app.
- **Her ZIP code is saved** on the phone, and with her account once she has one. The tradeoff is that the account then holds her rough location, in return for never asking twice.
- **No suggestion without a zone.** She can pick one instead of typing a ZIP code. Accuracy was only tested with a zone.
- **A suggested day already past never shows as late.** Fertilize moves to its next round.
- **A limit of $0.01 a person a day**, about 47 new suggestions.
- **ZIP codes are looked up in the app,** from [PRISM's 2023 table](https://prism.oregonstate.edu/phzm/) at Oregon State University, so it works offline. [Its terms](https://prism.oregonstate.edu/terms) allow copying and distributing its data, tables included, with the PRISM Group's name, web address and access date. They don't mention commercial use or name the ZIP files; we read them as covering us. Fallback: phzmapi.org.
