# Seed scanning decisions

The camera, the packet text parser, the scanned form and growing info. Newest first. Each entry records what we decided and why, so we don't relitigate it. Other areas: [decisions index](README.md).

## 2026-12-28: ML Kit's usage reports once the app goes online

**Built with crop timing suggestions: the manifest drops the service ML Kit sends usage reports with.** The app needs the internet permission, and without this the reports would start leaving the phone. In [Google's source](https://github.com/firebase/firebase-android-sdk), reports with no sender are dropped before they are stored. Google doesn't document it as an opt-out, so the build proves it with a record of network traffic. Fallback: disclose the reports in the privacy policy.

Checked on an emulator on 2026-12-29 with two scans of each build. With the service, five `FIREBASE_ML_SDK` reports bound for `firebaselogging.googleapis.com` were stored in `com.google.android.datatransport.events` and sent once their jobs ran. Without it, the log says the backend is not registered and the database stays empty. `ManifestTest` keeps the service out.

## 2026-12-25: Scanning on the iPhone

**The screens are shared, and each phone brings its camera and reader** (`PhoneCamera`, `PacketCamera`, `CameraPermission`, `PacketReader`). `PacketPhoto` wraps each phone's own picture. Rejected: converting every photo to a shared bitmap, which would copy full-size photos twice.

**The iPhone reads with Apple's Vision**, accurate and English, one read at a time. Its boxes are turned into the pixel boxes the parser already takes, so the parser's rules are unchanged. It runs on the simulators, but nobody has tried it on a real iPhone, and developers report it reads much worse on real phones in iOS 27. Rejected: ML Kit on the iPhone, which adds a large dependency and CocoaPods.

**The debug app takes a sample camera in Swift**, since the simulator has none. Release builds don't have it.

## 2026-12-14: A scan uses the gardener's crop name

**A scanned crop takes the name the gardener already has** when the two differ only in case, spaces, hyphens or a plural ending, so "TOMATO" on a packet fills in their "Tomatoes" and offers its varieties. Rejected: matching varieties but keeping the packet's spelling, which would file a second crop. A compound such as "Bush Bean" stays separate from "Bean".

**A line on the back names the crop only as a title**: capitalized, with no colon, and either taller than the back's typical line or the crop's name alone in capitals. Rejected: capitals alone, which took companion lists for titles; height alone, which missed a "ZINNIA" that measured shorter than the description.

## 2026-12-14: Camera feedback after the phone check

**The picture counts as taken when the sensor starts on it**, and only then does the preview blink and a thumbnail appear. Rejected: on the tap, which would say to move the packet before focus and exposure.

**Depth and spacing are tidied only where shown** (“¼ in”). Rejected: on save, which would change what the gardener typed.

## 2026-12-14: Duplicate hint and Scan to fill

Implements PR 3 of the [seed scanning spec](../shipped/seed-scanning/tech-spec.md).

**The hint shows on every packet form.** Typed, scanned and Edit, following crop and variety as they change, and leaving out the packet being edited. Rejected: only after a scan, which would hide it from a gardener typing a duplicate.

**A packet opened from the hint is read-only.** Edit, Delete and planting links would leave the unsaved form and lose it. Rejected: asking to discard the form first, which gets in the way of a quick look.

**Save and scan another opens a fresh form.** Unlike Save and add another, no year or source carries over, so a field the next scan can't read stays blank.

## 2026-12-14: Scanning a packet

Implements PR 2 of the [seed scanning spec](../shipped/seed-scanning/tech-spec.md), which records the camera, parser-only and capture choices.

**Text and thumbnails live in memory while the form is open.** Full photos are dropped as soon as they are read. The designed form shows both photos and retakes one side, so `ScanViewModel` keeps each side's recognized text and a small copy until the form closes; nothing is written to disk. Rejected: dropping everything when the form opens, which would make a retake redo both sides.

**Network permissions are removed from the manifest.** ML Kit's usage reporting adds them; the app sends nothing. Changed since: the app now uses the internet, and [accounts](accounts.md) declares the network state permission again.

**The release APK ships arm64 and 32-bit ARM only.** ML Kit's reader is about 11 MB per processor type. The release APK grows from 11 MB to 35 MB; with x86 and x86_64 it would be about 60 MB. Debug builds keep every type for the emulator.

**A rotated re-read supplies only the year.** Its boxes are in the turned photo's frame, so mixing its lines into the layout matching could move other fields. Rejected: parsing all rotations together.

**A read with nothing in it shows "Couldn't read this packet".** A recognizer failure is treated the same way, since the gardener's remedy is the same. Rejected (from the spec's test plan): opening the blank form, which the design replaced with that sheet.

**Row spacing and sun go to Notes in the parser's words.** They quote the packet. Rejected: stored fields.

## 2026-12-14: Growing info and ready dates

Implements PR 1 of the [seed scanning spec](../shipped/seed-scanning/tech-spec.md).

**Days are a low and a high integer.** The ready date needs numbers and packets print ranges; a single number stores both the same. Rejected: one text field.

**Depth and spacing are text.** They are only shown, and packets mix units and phrasing. Rejected: normalized inches.

**The ready date is computed when shown.** Editing a packet's days to maturity updates every linked planting. Rejected: storing it on the planting.

**The yard state carries the packets.** `YardViewModel` reads `SeedRepository.observePackets` and the tray looks up the planting's packet by id, so edits reach an open sheet. Rejected: joining packets into `GardenRepository`'s planting query, which would put packet fields on `Planting` everywhere it is used.
