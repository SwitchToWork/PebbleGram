# NagramXF features against PebbleGram

PebbleGram is entinyGram with the Pebble design on top. NagramXF is a different fork of the same upstream (Telegram for Android → NekoX → Nagram X → Nagram XF). This file is the answer to one question: **what does NagramXF have that PebbleGram does not?**

## How this was worked out

| Source | What was read |
| --- | --- |
| `Keeperorowner/NagramXF` @ `d13c0a3b`, branch `dev` | `res/values/strings_naxf.xml`, `strings_neko.xml`, `strings_nax.xml` — **1,218** feature strings — plus its settings activities (`tw/nekomimi/nekogram/settings/*`) |
| PebbleGram (`entinyGram` base) | `src/fork/**` (Kotlin fork code), `src/res/values/strings_inu.xml`, `FEATURES.md` (194 rows), and the 758-patch stack |

Matching was by concept, not by identifier, because the two forks name the same feature differently — NagramXF's `AyuStatsDeletedMessages` and entinyGram's `FE002 anti-deletion` are the same idea. That also means the table can be wrong in the "present" direction if a feature exists under a name neither file mentions; the "missing" rows were each checked against the fork sources and the patch stack, not just the strings.

## Already there (nothing to port)

| NagramXF | PebbleGram equivalent |
| --- | --- |
| Ghost mode (`GhostModeActivity`, `DontSendReadMessagePackets`, …) | `FE001` ghost mode, with per-chat overrides |
| AyuGram deleted-message saving (`AyuStatsDeletedMessages`) | `FE002` anti-deletion and edit history |
| Passcode with panic code (`PasscodeAllowPanic`, `PasscodePanicCode`) | present — 11 references in the fork sources |
| Regex message filters, shadow-ban lists | `FE013` regex filters, with a text cleaner |
| Translator providers (Google, DeepL, Yandex, Microsoft, Lingocloud) | `FE040`–`FE042`, plus own AI providers |
| Cloud config sync (`CloudConfig*`) | `InuCloudSync` — settings sync over Telegram CloudStorage |
| Pill stack, weather pill, crypto pill | `FE063` floating pill bar, `FE065` pill stack, weather and crypto included |
| Unlimited pinned dialogs, unlimited favourite stickers | `FE037` raised limits |
| App icon switching | `FE059` notification icon picker + the app icon picker |
| Custom API endpoint | `FE047` insecure-endpoint opt-in (different mechanism, same need) |
| Attachment folder with a size cap | `FE002` attachment copies with a per-account cap |

## Genuinely missing

(One of these is already closed: the square floating button.)

Each row is a feature NagramXF ships that has no counterpart in the fork sources or the patch stack.

| Feature | Where it lives in NagramXF | Why it is not a five-minute port |
| --- | --- | --- |
| **AyuGram Moments** — stories kept after they expire, with an archive browser | `NekoAyuMomentsSettingsActivity`, `strings_neko` moments block | Largest of the set: a local store, an archive UI and a story-loading hook. Touches `StoriesController` and `DialogStoriesCell`. Weeks, not hours |
| **Emoji set installer** — download and apply custom emoji fonts | `NekoEmojiSettingsActivity`, `DownloadEmojiSet`, `ApplyEmojiSet` | Needs hosting, integrity checks and a font-application path that survives Telegram updates. entinyGram has `LocalCustomEmojiHelper`, which is a different thing (local packs, not an installer) |
| ~~**Separate headers**~~ | `strings_naxf.xml` `SeparateHeaders` | **done** — `Theme.pebbleChatHeaderColor()` returns the card colour, and both `ChatActivity` header paint sites use it, so the chat header differs from the main screen's action bar |
| ~~**Square floating button**~~ | `strings_naxf.xml` `SquareFloatingButton` | **done** — the FAB background is built in `M3FabHelper.kt`, a fork source, so it is now an 18dp Pebble tile instead of a 14dp round rect. No patch needed |
| **System AI service** — hand a prompt to the OS assistant instead of an API key | `UseSystemAiService`, `UseSystemAiServiceDesc` | Depends on platform AI services that vary by OEM. PebbleGram already has its own AI providers, so the value is low |

## Why the missing five were not added in this pass

All five land in Java, not in the Kotlin fork sources. PebbleGram's own features — the theme, the buttons, the icon pack, the navigation, the Material You bubbles, the bundled font — were each written against the real sources and verified by re-applying the whole 758-patch stack, but none of them had to change behaviour inside `ChatActivity`, `Theme` or `StoriesController`.

Doing the five properly means: write the patch against the chain, apply it, and compile. The compile is the part that matters — the last three build attempts each failed on something a compiler would have caught in seconds (a `Float` argument, a patch context, an application id used as context by a later patch). Guessing at `StoriesController` internals without that loop would be four more failed builds.

## Suggested order if you want them

1. **Square floating button** and **separate headers** — smallest, purely visual, no data model.
2. **Emoji set installer** — medium; the install path is the risky half.
3. **System AI service** — small but low value next to the existing AI providers.
4. **AyuGram Moments** — largest; do it last, and only if you want a second archive feature alongside `FE002`.
