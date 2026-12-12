# Port plan: merging NagramXF features into entinyGram

This is a roadmap, not a finished merge. It records what each project has, where they overlap, which NagramXF features are worth carrying over, and how to land them without breaking either project's maintenance model.

Sizes and effort below are engineering estimates for someone fluent in Android and both codebases. Treat them as order-of-magnitude, not commitments.

---

## 1. The shape of the problem

| | NagramXF | entinyGram |
| --- | --- | --- |
| Base | Telegram for Android → NekoX → Nagram X | Official Telegram for Android + inugram |
| Language | Java, one large module tree | Kotlin, fork code plus an ordered patch stack |
| How a feature lives | A class in `tw/nekomimi/nekogram/…`, wired into settings | A patch in `patches/`, ordered by `patches.toml`, applied by `cargo entiny` |
| Settings surface | Many separate activities (general, appearance, chat, translator, ghost mode, Ayu spy, …) | One hub: Settings → entinyGram |
| Feature registry | `res/values/strings_*.xml` and the settings classes | `FEATURES.md`, stable ids (`FE001`, `FE002`, …) |
| Extension point | None | Plugin SDK (`sdk/`) with a plugin catalog |
| Tree size | 25,311 files, 782 MB | 2,388 files, 25 MB (client source is generated) |

The two apps differ in language, module layout, settings architecture and build tooling. There is no merge that produces one working APK, and a straight copy of a Java class into a Kotlin patch stack does not compile.

Two consequences worth deciding up front:

- **Pick one base.** Maintaining both in one app doubles the rebase cost every time Telegram ships a release. Recommended base: **entinyGram**, because its patch stack and tooling make third-party features reviewable and revertible, its `FEATURES.md` already tracks provenance per feature, and its tree is small. NagramXF becomes the reference implementation to read from.
- **Port features, not files.** Each item below should become an entinyGram patch (or a plugin), written against entinyGram's base, with NagramXF's class as the specification for behaviour and edge cases.

If you would rather go the other way — entinyGram features into NagramXF — the same inventory works in reverse, but the porting cost is higher: NagramXF has no patch tooling, so every feature becomes a hand-maintained diff against upstream.

---

## 2. What both already have (do not port)

These exist in both projects. Keep entinyGram's implementation and skip the port; at most, compare behaviour for gaps.

| Capability | entinyGram | NagramXF |
| --- | --- | --- |
| Ghost mode (read receipts, online, typing, story views, upload progress) | `FE001` ghost mode, per-chat overrides, quick toggle | `GhostModeActivity`, keys `DontSendReadMessagePackets`, `DontSendOnlinePackets`, `DontReadStoriesPackets`, `DontSendUploadProgress` |
| Deleted messages kept locally | `FE002` anti-deletion and edit history with an archive | AyuGram-derived save of deleted messages (`NekoAyuSpySettingsActivity`, `AyuStatsDeletedMessages`) |
| Last-seen and read-date history | `FE005` save user info, `FE007` presence logger | `AyuStatsLastSeen`, `SaveReadDateInfo` |
| Regex message filtering | `FE013` regex filters, including text cleaner | Regex filter strings in `strings_naxf.xml` (`RegexFiltersPattern`, `RegexFiltersMaskMessages`, shadow-ban lists) |
| Translation without premium | `FE040`–`FE042` whole-chat translation, LLM translation | `NekoTranslatorSettingsActivity` with Google, DeepL, Yandex, Microsoft, Lingocloud providers |
| Voice transcription | `FE046` transcription via own keys | Transcription entries in the translator settings |
| Local chat folders past the limit | `FE064` system folders | NekoX-derived unlimited folders |
| Protected-content unlocks | `FE028`, `FE029` protected chats and content | NekoX-derived unlock entries |
| Raised limits (pinned dialogs, favourites) | `FE037` raised limits | `UnlimitedPinnedDialogs`, `UnlimitedFavoredStickers` |
| Message menu customisation | `FE069` messages appearance, `FE055` menu gestures | `MessageMenu` and `FilterMenu` settings |
| Saving self-destructing media | `FE004` | NekoX-derived save of view-once media |
| Ad and sponsor filtering | `FE012` | NekoX-derived removal of sponsored messages |

Overlap is high. That is the single most useful fact in this document: roughly two thirds of NagramXF's user-visible feature list is already in entinyGram under a different name.

---

## 3. NagramXF-only candidates, ranked

Ordered by value per unit of effort. Each row names where the reference implementation lives in `nagramxf/`.

### Tier 1 — small, self-contained, high value

| Feature | Reference in `nagramxf/` | Why it is cheap | Size |
| --- | --- | --- | --- |
| Passcode with panic code | `tw/nekomimi/nekogram/settings/NekoPasscodeSettingsActivity.java` | Self-contained lock screen, no protocol surface, clear spec: `PasscodeHideAccount`, `PasscodeAllowPanic`, `PasscodePanicCode` | S |
| Export/import of the local spy database | `NekoAyuSpySettingsActivity.java` (`ExportDatabaseRow`, `ImportDatabaseRow`, `runDatabaseMerge`) | entinyGram already stores deleted messages and edit history; this adds a portable backup format on top of an existing store | S |
| Attachment folder with a size cap | same class (`AttachmentFolderRow`, `AttachmentFolderSizeLimitSlider`) | entinyGram's `FE002` already copies attachments to a hidden folder and caps per account; this is a settings surface over existing behaviour | S |
| Custom API endpoint | NekoX-derived `CustomApi`, `UseCustomApiNotice` | One settings screen plus a client config swap; entinyGram has `FE047` insecure endpoints opt-in as the pattern to follow | S |
| App icon switching | `strings_naxf.xml` (`AppIconTelegram`, `AppIconNagram`) | Activity-alias variants only, no logic | S |

### Tier 2 — medium, touches shared UI

| Feature | Reference in `nagramxf/` | Notes | Size |
| --- | --- | --- | --- |
| Drawer "pill stack" (weather, crypto price, proxy ping) | `strings_naxf.xml` (`PillStackPills`, `WeatherPill`, `CryptoPill*`, `LastSeenPillAutoRefresh`) | entinyGram has `FE063` floating pill bottom bar and `FE065` pill stack — check first whether this is already covered before writing code | M |
| Cloud config sync | NekoX-derived `CloudConfig`, `CloudConfigAutoSync`, `CloudConfigRestore` | Needs a storage backend decision; a self-hosted endpoint or a private chat as the store. Data-format work, not UI work | M |
| Emoji set installer | `NekoEmojiSettingsActivity.java`, `DownloadEmojiSet`, `ApplyEmojiSet` | Downloads and applies custom emoji fonts; needs a hosting story and integrity checks | M |
| Sidebar and main-tab customisation | `SidebarMenuActivity.java`, `MainTabsCustomizeActivity.java` | entinyGram has `FE060` chat headers and `FE061` bottom tabs; this extends them to full reordering | M |
| Separate headers and square floating button | `strings_naxf.xml` (`SeparateHeaders`, `SquareFloatingButton`) | Pure layout; candidate for a plugin instead of a patch | S–M |

### Tier 3 — large, or better left alone

| Feature | Why it is not first | Size |
| --- | --- | --- |
| AyuGram "moments" (stories archiving) | `NekoAyuMomentsSettingsActivity.java`; large surface, server-dependent behaviour, high breakage risk per Telegram release | L |
| System AI service integration | Depends on Android platform services that vary by OEM; entinyGram already has its own AI provider cards (`FE043`–`FE045`) | M, low value |
| Whole settings-activity architecture | NagramXF's ~10 separate settings activities versus entinyGram's single hub — porting the structure would fight entinyGram's design | — |

### Do not port

NagramXF's README states that it "reverse-engineered and uses some code from closed-source projects" and credits the original developers for that portion. Code of that origin has no clear license. Read it for behaviour if you must, write the implementation yourself, and do not copy those classes into a GPL/MIT codebase.

---

## 4. How to land a port in entinyGram

entinyGram is a patch stack, not a fork with loose edits. Follow its own workflow:

1. `cd entinygram && cargo entiny setup` to materialise the client source in the worktree.
2. Read `docs/skills/patches/SKILL.md` and edit stock sources under `worktree/`.
3. Register the change as a patch in `patches.toml`; `cargo entiny` regenerates the ordered manifest and diffs.
4. Add a row to `FEATURES.md` with the next free id (ids are permanent and never renumbered), the status, and credit for the source project — NagramXF and, through it, NekoX, Nagram X, exteraGram and AyuGram.
5. Keep the patch reversible: one feature per patch, no unrelated reformatting, so an upstream rebase can drop it cleanly.

Where a feature is purely cosmetic — icons, headers, pill widgets, tab order — prefer the **plugin SDK** over a patch. Plugins survive rebases, ship independently, and do not grow the patch stack.

For anything that touches the network or the local message store (cloud config, database export, attachment folders), write the data model first and keep it versioned; that is where a port becomes unmaintainable if rushed.

---

## 5. Suggested order of work

| Phase | Scope | Outcome |
| --- | --- | --- |
| 0 | Stand up a build of entinyGram from `entinygram/`; build NagramXF once from `nagramxf/` for reference | Two working baselines to compare behaviour against |
| 1 | Tier 1 items, one patch each, in the order listed | Five small wins, low rebase risk, proves the workflow |
| 2 | Verify the overlap table: for each row, confirm entinyGram's behaviour is at least as good as NagramXF's | A short list of real gaps instead of assumptions |
| 3 | Tier 2 items that survive phase 2, plugin-first where possible | The visible "NagramXF feel" without patch-stack bloat |
| 4 | Re-evaluate Tier 3 with real usage data | A decision, not a default |

After each phase, rebase the patch stack onto the current `upstream-commit` to confirm the ports are still cheap to carry.

---

## 6. Guardrails

- **Licensing.** NagramXF is GPL-2.0-or-later, entinyGram's patchset is MIT with GPL components in the built app. A port keeps the source project's credit and license notice; `FEATURES.md` already has a credit column — use it.
- **One base only.** Two maintained apps from one repository will drift within two Telegram releases.
- **No closed-source code.** Behaviour can be matched; reverse-engineered classes from NagramXF must not be copied.
- **Keep ids stable.** New `FE` rows take the next free id; never renumber.
- **Test the protocol surface.** Ghost mode, translation and transcription touch network behaviour. Test against a real account, in both directions, before calling a port done.

---

## 7. Definition of done for one port

A ported feature is finished when: it builds from `entinygram/` alone, it is one reversible patch (or a plugin), it has an `FE` row with status and credit, its settings live in Settings → entinyGram, and it survives a rebase onto the next upstream `upstream-commit`.
