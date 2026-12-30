# Crop timing suggestions: release notes draft

For the release that ships crop timing suggestions. The release version and the "installs over" line are filled in when Justin asks for the release.

Download the APK below on an Android phone (Android 8 or later) and open it to install. It installs over the last version and keeps your garden.

Heirloom can now suggest when to harvest, thin and fertilize a crop. Tap a planting that has no harvest date, then tap Suggest timing. The first time, enter your ZIP code or pick your growing zone. The app adds the dates, and you can undo or change them. Suggestions don't replace the timing on your seed packet or dates you've set for that planting.

Suggestions come from AI and may be wrong, so check your plants before you harvest.

The app now uses the internet, but only when you ask for a suggestion. It sends the crop, the variety, whether you sowed seed or set out plants, your zone number and a random ID for your phone. Your ZIP code isn't sent. The rest of the app still works offline, and so do suggestions your phone has already received. The [privacy policy](https://heirloomgarden.app/privacy/) has the details.

In Settings, Timing suggestions and Animations each have their own page. You can turn suggestions off or change your zone under Timing suggestions. The harvest basket is under Animations.

When you remove a bed, delete a seed packet or reset your usual reminders, "You can't undo this" is now bold and red, so it's harder to miss.

## Play Data safety form

This section is for Justin and isn't part of the published notes. Google's definitions are in its [Data safety help page](https://support.google.com/googleplay/android-developer/answer/10787469). Before this release, the app collected nothing.

| Question | Answer |
| --- | --- |
| Does the app collect or share user data? | It collects data. It doesn't share any, because Anthropic and Cloudflare handle it for us as service providers, which Google doesn't count as sharing. |
| Is the data encrypted in transit? | Yes |
| Can users ask for their data to be deleted? | No. The app doesn't show the random ID, so we can't find one person's usage. It is kept for about 12 months, which is longer than the 90 days Google allows for automatic deletion. |

Every type below is collected, not shared, and optional, because nothing is sent until the gardener asks for a suggestion. None is processed only in memory, because the server saves it.

| Data type | What it is | Purposes |
| --- | --- | --- |
| App activity: Other user-generated content | Crop and variety, as typed | App functionality |
| App activity: App interactions | Suggestions counted by day for each random ID | Analytics; Fraud prevention, security, and compliance |
| Device or other IDs | The random phone ID | App functionality; Analytics; Fraud prevention, security, and compliance |
| Location: Approximate location | The zone number. Justin decides whether to declare it. | App functionality |

Google defines approximate location as an area of 3 square kilometers or more, with no upper limit. A zone covers parts of many states, but it can come from a ZIP code, so the copywriter recommends declaring it. The ZIP code itself never reaches the server.

ML Kit's usage reports are blocked, so they aren't declared ([scanning decisions](../../decisions/scanning.md)).
