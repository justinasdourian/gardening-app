# Heirloom design system

Approved by Justin on 2026-12-06. Brand added 2026-12-10 ([brand package](https://claude.ai/artifact/D7LM9gfysZDMhzQPehWSum), source in [design/heirloom](shipped/heirloom/design/FirstRun.dc.html)). Canvas: [Heirloom system](https://claude.ai/artifact/TQJUvtwttARkcTs1wuWzKS). Source: [design/visual-identity](shipped/restyle/design/Foundations.dc.html). The decisions behind it are logged in [design-garden.md](decisions/design-garden.md). The build plans are in [tech-spec-restyle.md](shipped/restyle/tech-spec.md) and [tech-spec-heirloom.md](shipped/heirloom/tech-spec.md).

The app is named **Heirloom**. The look is a whole tomato patch of color on clean white paper, with friendly round type, said plainly. Personality comes from the crops and the colors, not from decoration.

## Principles

- **Colorful garden, quiet chrome.** Screens are white. Color belongs to crops, the Garden header and the one action you came for.
- **Easy to read outdoors.** Sentence case everywhere. Regular weight for reading, bold only for the names of things. No all-caps labels.
- **Talk like a gardener.** Short and prescriptive: "Beds can't overlap. Try a different spot." No exclamation marks, no apologies.

## Color

Colors are named for heirloom tomatoes.

| Name | Hex | Use |
| --- | --- | --- |
| Paper | `#FFFFFF` | Screens, sheets, dialogs |
| Blush | `#FFF7F3` | Yard ground (with `#F3DED5` dots), quiet panels |
| Husk | `#F4EAE6` | Fields, search, pressed states, neutral tags |
| Ink | `#2A1A22` | Text |
| Plum Gray | `#5E4D56` | Secondary text, hints |
| Faded Plum | `#9A8B93` | Example text in an empty field only, so it can't pass for a typed value |
| Roma | `#D63A22` | Garden header, brand, Clear |
| Cherokee Purple | `#6B2D4A` | Main action, selection, focused field |
| Brandywine | `#E8708A` | Accent fill. Tag: `#FCE0E6` with `#8A1F3C` text |
| Green Zebra | `#A8C66C` | Accent fill. Tag: `#EAF3D9` with `#3D5A12` text |
| Sungold | `#F6A623` | Today marker, small accents |
| Calyx green | `#5E8F2A` | The calyx mark |
| Cedar | `#8B5A2B` | Bed frames (`#6A4320` lip) |
| Soil | `#E7D7BF` | Empty and planned squares |

Ink and Plum Gray pass 4.5:1 on Paper and Blush, and white passes on Roma and Cherokee Purple. Brandywine, Green Zebra and Sungold are fills only, never text. Dark mode comes later.

## Type

One family, **Gabarito** (open source, bundled in the app). No italics. 700 is the heaviest weight.

| Role | Size / weight |
| --- | --- |
| Screen title | 32 / 700 |
| Crop name | 26 / 700 |
| Variety | 17 / 500, Plum Gray |
| Body | 16 / 400 |
| Detail | 14 / 400, Plum Gray |
| Field label | 14 / 600, above the field |

Check every label at the largest font scale. Labels never wrap.

## Shape and space

Pill buttons and tags. Fields have a 14 px radius, cards 16 to 18, sheet tops 26. Spacing is on a 4 px grid: 4, 8, 12, 16, 24, 32. Only sheets cast a soft shadow. Beds have a hard cedar lip.

## The calyx

The green star on top of a tomato is the one ornament. It appears in the app icon, before bed names and in the plant animation. Don't add other decoration.

## Crop icons

Each crop is drawn like a seed-packet illustration: one dark outline, flat color and at most one highlight. The tomato has none. They sit on the bed squares, over a pale wash of the crop's color.

- 16 drawn crops: tomato, pepper, carrot, radish, beet, onion, garlic, lettuce, kale, basil, bean, pea, zucchini, cucumber, strawberry, corn. The set grows over time.
- Any other crop gets a stamped seal with its first letter, on a Husk square.
- Each planted square gets its crop's wash behind the icon:

  | Crop | Wash | Crop | Wash |
  | --- | --- | --- | --- |
  | Tomato | `#F6CFC4` | Lettuce | `#DDEBC9` |
  | Pepper | `#F8E3B0` | Kale | `#C3D4C0` |
  | Carrot | `#F8DCC2` | Basil | `#D3E6C6` |
  | Radish | `#EBC2CC` | Bean | `#D2DDB5` |
  | Beet | `#EAC7D6` | Pea | `#D8E8C2` |
  | Onion | `#F0DDB0` | Zucchini | `#C3D4C0` |
  | Garlic | `#EDE3CF` | Cucumber | `#CFE0BF` |
  | Strawberry | `#F6CFC4` | Corn | `#F7E7B0` |
  | Any other crop | `#F4EAE6` (Husk) | | |

- Icon line is Ink `#2A1A22`, highlights are white, and the letter seal is Gabarito 700 on Blush.
- A planned crop is the same drawing as a dashed outline with no color, on bare soil. It fills in when planted. This replaces the dashed square border.
- Sizes: 24 (lists), 32 (bed square), 40 to 48 (History rows), 60 to 72 (sheets). Under 32, the highlight and inner lines drop out.
- Zoomed out, by the square's size on screen:
  - **28 dp or more:** the full icon.
  - **20 to 28 dp:** the icon without its highlight and inner lines.
  - **Under 20 dp:** no icon. A planted square shows only its crop's wash. A planned square shows bare soil with a dashed inset outline: 1.5 dp, Plum Gray `#5E4D56`. This is the only place the dashed square survives. An empty square is plain soil.

## Brand

The brand lives on the launcher, the splash, the first-launch welcome, the README and store art. Masters are the SVGs in `docs/brand/heirloom/`.

| Element | Spec |
| --- | --- |
| Name | **Heirloom**. Launcher label "Heirloom". Play title "Heirloom: Garden Planner". |
| Mark | A wide, ribbed heirloom tomato with the calyx on top: Ink outline, Roma body, darker rib lines, no highlight, Calyx green star, a short stem. |
| Wordmark | Lowercase "heirloom" in Sacramento, Cherokee Purple, outlined to vector so the font isn't shipped. At least 28 dp tall. Light grounds only. |
| Seed packet | White packet with a crimped top, the mark above, and a Green Zebra label holding the wordmark in Ink. README hero and Play feature graphic. |
| Launcher icon | Adaptive icon: the mark on Green Zebra tint `#EAF3D9`. The monochrome layer is the mark as one silhouette with the calyx cut out. |

- **Script lives on brand surfaces only.** Screen titles and all UI stay in Gabarito, including "My garden".
- **One expressive typeface.** Sacramento is the only one. Nothing gets a second script or display face.
- **No red mark on a red ground,** and no thin strokes in white on color.
- **Crop icons don't change.** They stay simple round drawings. Only the brand mark gets the ribbed heirloom shape.

## Components

- **Buttons.** One filled Cherokee Purple button per sheet, for the main action. Secondary actions are outlined or text. Roma red means "this ends something": Clear square and Cancel plan are red text, and the only filled red buttons are the ones that clear a planting, in the Clear sheet and in Log harvest ("Save and clear").
- **Tags.** Facts about a planting, in sentence case: Brandywine for planted dates, Green Zebra for Growing and Harvesting (with the harvest basket), Husk for counts, a dashed purple outline for plans.
- **Fields.** Husk wells with the label above. While typing, a purple outline on white.
- **Header.** Roma red with a white title on the Garden screen only. It's left off during the first-launch welcome, until the first bed is added. Other screens get a white header with an Ink title, so red always means home.
- **Bottom tabs.** The selected tab gets a Brandywine pill. Utility icons are 2 px rounded line.
- **Toast.** Ink background, white text, 16 px radius.
- **Empty states** get the same care as full ones: a dashed tomato with the calyx, one line of what to do.

## Map and edit mode

| Token | Hex | Use |
| --- | --- | --- |
| Map ground | `#FFF7F3` (Blush) | Yard background |
| Map dot | `#F3DED5` | Dot grid |
| Edit map ground | `#F4EAE6` (Husk) | Yard background while editing beds, so edit mode reads as a different surface |
| Edit map dot | `#DCC6BC` | Dot grid while editing |
| Edit header | `#F1E4EA` with Ink text | The bar across the top while editing; Done is a Cherokee Purple pill |
| Selected square / selected bed | `#2A1A22` (Ink), 3 dp | Outline on the selected square, and the bed being edited |
| Blocked bed | Roma `#D63A22` outline, 3 dp | A bed dropped or rotated onto another, before it slides back |

The Roma header doesn't appear in edit mode. The edit header replaces it, so it's obvious you're arranging beds and not planting.

## Notice banner

A notice is a calm heads-up, not an error (for example "Beds can't overlap. Try a different spot."):

- Container: `#FFF0CC` (Sungold tint)
- Text: `#4A3000` (10.8:1 on the container)
- Leading icon: Sungold `#F6A623` in a 2 dp line style
- Radius: 14 dp

Errors that block saving use Roma text under the field, not the banner.

## Motion

- **Plant:** the calyx pops onto the square, then the crop fills in (300 ms).
- **Clear:** the crop lifts and drifts toward the History tab (450 ms).
- **Sheets:** slide up with Material's standard motion.
- **Launch, every time:** the system splash, Blush background, the mark on a Green Zebra tint circle. The calyx pops on at 250 ms, scaling 0 to 118% to 100% over 450 ms, so it ends at 700 ms. Android 11 and older show the still icon.
- **First launch only:** the welcome. The splash fades out over the empty yard, which has no red header yet. The mark fades in (300 ms), "heirloom" writes itself in left to right (1.4 s), then "Start your yard" and "Add your first bed" rise in (450 ms). A tap skips to the end. The header appears once the first bed is added.

Nothing loops or bounces. With reduced motion on, plant and clear become a quick fade, the calyx and wordmark appear without animating, and sheets follow the system setting.

## Avoid

The generic AI-made look: cream backgrounds, soft serif display type, clay or terracotta accents, letter-spaced all-caps labels and stock Material green. Also avoid all-bold blocky type, which was rejected as hard to read, any weight above 700, and script type anywhere in the app's UI.
