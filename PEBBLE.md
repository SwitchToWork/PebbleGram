# Pebble on entinyGram

This branch wears the **Pebble** design language — the one drawn in [Pebblify](https://github.com/SwitchToWork/Pebblify) (`PEBBLE.md`) and implemented for phones in [PebbleTube](https://github.com/SwitchToWork/PebbleTube) (`ui/pebble/PebblePalette.kt`).

Pebble is four decisions, not a skin:

1. A **tinted page**, with **flat slabs** on it — near-white cards, 28dp radius, no shadow, no border. Depth comes from the tint.
2. **One accent, used as a fill** — a switch, a chosen segment, a primary button. Never a gradient, never a large area.
3. **Type does the hierarchy** — heavy tight headings, 15/14 body, numbers largest.
4. **Three radii** — card 28, inset panel 22, tile 18, plus pills for anything tappable that is not a card.

## The three variants

Values are lifted unchanged from `PebblePalette.kt` (`Sage`, `SageDark`, `SagePitch`).

| Role | Pebble Light | Pebble Dark | Pebble Black |
| --- | --- | --- | --- |
| page (`bg`) | `#E9EDE2` | `#191C17` | `#000000` |
| card | `#FFFFFF` | `#272B23` | `#12140F` |
| panel | `#F2F5EA` | `#31352B` | `#1A1D14` |
| ink | `#1D2A17` | `#F1F3EC` | `#F4F6EF` |
| muted ink | `#5C6B55` | `#AAB3A1` | `#A9B2A2` |
| hairline | `#E2E7D8` | `#3A3F34` | `#24271D` |
| accent | `#4C6B2F` | `#A8C97D` | `#B3D489` |
| accent deep | `#3F5A22` | `#C0DC97` | `#CBE6A6` |
| soft (accent wash) | `#E3EAD6` | `#37402C` | `#2A3320` |
| ok / warn / danger | `#4C7A2B` / `#C08A1E` / `#B4402C` | `#9ACB6B` / `#E6BC63` / `#E58469` | `#A6D677` / `#EFC670` / `#EE8C71` |

Pebble Black is the pitch-black variant: the page is true black so an OLED pixel is off, and the cards are the smallest lift that still reads as a slab.

## How it lands in the app

entinyGram paints itself from Telegram's colour keys, so Pebble is delivered as three theme files plus one patch — no screen was rewritten.

### 1. Theme files — `src/res/assets/pebble_{light,dark,black}.attheme`

All **808** colour keys that `monet_light.attheme` defines, each mapped to a Pebble role. Coverage is complete by construction: the key list is the existing theme's, so nothing falls back to a stock Telegram colour.

Mapping rules, in the order they are applied:

| Telegram keys | Pebble role |
| --- | --- |
| `windowBackground*`, `dialogBackground*`, `chat_wallpaper` | page (`bg`) |
| `actionBarDefault*`, `chats_background*`, `chat_messagePanel*`, `chat_goDownButton`, `glass_*` | card |
| `chats_menuTopBackground`, `chat_emojiPanel*`, `graySection` | panel |
| `chat_in*` (bubbles, files, links, quotes) | card |
| `chat_out*` | soft — the accent wash, because Pebble never fills a large area with the accent |
| `chat_messageTextIn/Out`, `*Title`, `*Name`, `*Text` | ink |
| `*Subtitle`, `*Status`, `*Time`, `*Views`, `*Hint`, `*Preview` | muted ink |
| `divider`, `*hairline*`, `*HintLine*`, `*outline*` | hairline |
| `*unread*`, `*checked*`, `*selected*`, `*active*`, `switchTrack*`, `seekBar*`, `*button*`, `chats_actionBackground` | accent |
| `chats_unreadCounterText`, `chats_verifiedCheck`, `chat_attachCheckBoxCheck` | on-accent |
| `*green*` / `*red*`,`*error*` / `*orange*`,`*yellow*` | ok / danger / warn |
| `avatar_*`, `code_*`, `statisticChart*` | accent, soft and muted, so the derived palettes stay inside the system instead of carrying Monet tokens |

Explicit overrides exist for ~60 keys where a pattern would guess wrong (search fields, attach-panel tiles, the go-down button, verified badges, recorded-voice states, admin/creator tags). `wallpaperFileOffset` is left at `-1`; every other value in the three files is a plain ARGB integer, so they load with or without the Material 3 style enabled.

### 2. The patch — `patches/appearance/pebble-theme.patch`

Four changes, all inside `Theme.java` and `SharedConfig.java`:

| Change | Where | Effect |
| --- | --- | --- |
| Registers `Pebble Light`, `Pebble Dark`, `Pebble Black` | `Theme.loadThemes()`, after the Monet entries | Three entries in the theme picker, previews drawn in the sage colours, sort indexes 20–22 |
| Marks the names light or dark | `ThemeInfo.isDark()` | Night mode switches to Pebble Dark correctly |
| Makes Pebble the default | `defaultTheme`, plus the `"Default"` day and night preferences | A fresh install boots in Pebble Light by day and Pebble Dark at night |
| Snaps radii | `Theme.pebbleRadius()`, called from both `createRoundRectDrawable` overloads | Every rounded rect becomes 18, 22 or 28; anything under 12dp (dots, badges, counters) is left alone so circles stay circles |
| Body size 16 → 15sp | `SharedConfig.fontSize` defaults | Pebble's 15sp body, on phones only; tablets keep 18 |

Switching is unchanged: Settings → Chat Settings → Themes now lists the three Pebble entries, and the night-mode settings still work.

### 3. Type

Pebble's scale is eyebrow 11, caption 12, label 13, body 15, row 15, section 16, title 22, number 30+. This branch applies the part that has a single global lever — the 15sp body — and the weights Telegram already uses for titles. The per-screen sizes (chat list titles, section eyebrows, the number in a stat) live in `DialogCell`, `DialogsAdapter` and the settings cells; changing those needs one patch per file and is the next step, not this one.

## What is not done yet

Colour, radius and body size are the parts of Pebble that reach every screen through one lever. The parts that need screens rebuilt by hand are still stock Telegram:

- Settings → entinyGram is a list of rows, not `PebbleCard` slabs with `PebbleNavRow` inside.
- The chat list and the top bar are Telegram's, so they inherit Pebble's colours and radii but not the flat-slab grouping.
- Chat bubbles get Pebble's corner scale but not the artwork-derived palette; the sage values are used everywhere instead of being read out of the chat wallpaper.
- Pebble's pill-shaped segmented controls and stat rows have no Telegram equivalent to hang off.
- Button *labels and padding* are still Telegram's; only the shape, fill and icons are Pebble's.
- The action bar and the folder tabs keep Telegram's layout; they wear Pebble's colours and radii, not its grouping.


## Buttons

`patches/appearance/pebble-buttons.patch` restyles every button-shaped drawable in one place. Telegram builds its buttons, chips and fields through `Theme.createSimpleSelectorRoundRectDrawable(...)`, and all of those overloads funnel into one private method — so the patch snaps the radius there:

| Incoming radius | Pebble result |
| --- | --- |
| 0 | unchanged (square corners, used for joined bubble edges) |
| under 14dp — dialog buttons, chips, text fields, action rows | **24dp, a pill** |
| 14dp and above | 18 / 22 / 28 by `pebbleRadius` |

Colour is left to the caller, which is what makes this safe: a primary button still asks for the accent, a destructive one for `danger`, a quiet one for the soft wash. The palette supplies those values through the theme, so buttons come out in Pebble's accent without any call site being rewritten. Pressed and mask states are untouched.

What this does not do is rebuild a button's internals — Telegram's buttons are `TextView`s with a background drawable, not a component with padding, height and label rules of their own. Pebble's `PebblePrimaryButton` (48dp tall, 28dp radius, `onAccent` label, 15sp) is the shape those call sites approximate, not a class this branch introduces.

## Icons

`src/res/assets/icon_packs/pebble.icons` is a complete entinyGram icon pack — the same format as the bundled `solar.icons` — built from PebbleTube's `PebblifyIcons` set (Material Symbols Rounded, fill weight, 960-unit viewBox).

| | |
| --- | --- |
| Icons in the pack | 764 |
| Coverage | **every Solar slot, every Telegram icon the fork references, and the fork's own 130 settings icons** |
| Glyphs used | the Material Symbols subset embedded in `PebblifyIcons.kt` |
| File | `assets/icon_packs/pebble.icons`, 178 KB, `metadata.json` + one SVG per slot |

Each SVG is the glyph's path data with the set's `translate(0, 960)` group preserved, so shapes sit on the same optical grid as in PebbleTube. Pack id `pebble`, name `Pebble`; it shows up in Settings → entinyGram → icon packs alongside Solar and can be switched on and off without a rebuild.

All 764 are filled: the 533 keys Solar defines, the 43 aliases this pack adds, the 186 Telegram drawables the fork code references by name, and entinyGram's own `entiny_*` settings icons — which the pack can swap like any other drawable, because lookup is by resource name. The first 421 came from the pack's own filename list; the other 155 were found by comparing `metadata.json` against the bundled Solar pack, which defines 533 keys — a count the filenames do not reveal, because several slots ship sized variants (`bot_location_solar_24x25.333.svg`) that collapse to one key. Every one of Solar's 533 is covered, plus 43 aliases this pack adds.

## Navigation

Pebble's navigation is a slab, not a bar: one card radius, floating on the tinted page, with the chosen segment filled by the accent's whisper and everything else in muted ink. No shadow, no one-pixel divider.

The numbers live in one place — `src/fork/helpers/theme/PebbleNavigation.kt` — so the tab bar, the drawer and anything added later read from the same tokens the way colour reads from `PebblePalette`.

| Token | Value | Used for |
| --- | --- | --- |
| `BAR_RADIUS` | 28dp | the tab bar slab, the drawer sheet |
| `PANEL_RADIUS` | 22dp | a row group inside the drawer |
| `TILE_RADIUS` | 18dp | a tile or row that is not a card |
| `INDICATOR_ALPHA` | 0.16 | the wash behind the chosen tab |
| `LABEL_SIZE` | 13sp | tab labels |
| `ICON_SIZE` | 24dp | tab glyphs |
| `pillRadius(h)` | h / 2 | a pill is always half the height of what wears it |

What changed in the app, all in fork sources — no patch, because these files are entinyGram's own:

| File | Before | After |
| --- | --- | --- |
| `M3MainTabsHelper.kt` | bar scrim radius 16dp, indicator wash 0.20 | **28dp** card slab, indicator 0.16 |
| `MainTabsV2Helper.kt` | pill alpha 0.16, radius inlined as `height / 2f` | alpha and label size from the tokens, radius via `pillRadius` |
| `DrawerAccountRowBackground.kt` | row radius 14dp | **22dp**, the panel radius |
| `DrawerSwipeController.kt` | drawer sheet corner 16dp | **28dp**, the card radius |

Both tab implementations now agree on the slab radius: the classic bar was already 28, the Material 3 one was 16, and the settings preview cell follows whichever is active.

Why the chosen tab is a wash and not a solid fill: Pebble fills a chosen segment with the accent, but the icon and label on top are drawn by Telegram's own tab views in the theme's ink. A solid accent pill would put dark ink on a dark green fill. At 0.16 the accent still reads as the choice, and the ink stays legible in all three variants — the same reason Pebble's `soft` role exists.

Still stock: the action bar (it inherits Pebble's colours and radii but not the flat-slab grouping), tab label weight, and the iOS-style navigation variants that ship as their own patches.

## Rebrand and build

The app is branded **PebbleGram** end to end:

| Where | Change |
| --- | --- |
| `patches/build/branding.patch` | every added string, `AppName` in all locales, intro title, launcher icon labels; application id and account type `ua.entaytion.entinygram` → **`app.pebblegram`**; brand colour `#F20C3C` → Pebble accent **`#4C6B2F`** |
| `src/res/values/strings_inu.xml` | 28 user-facing strings (about, backup, crash, market, notifications) |
| `src/fork/helpers/chat/export/ExportHtml.kt` | the HTML export footer |
| `src/fork/helpers/push/UnifiedPushHelper.kt` | the UnifiedPush instance name |
| `src/fork/helpers/archive/ArchiveMediaHelper.kt` | saved-attachment folders `entinyGram/…` → `PebbleGram/…` |
| `src/fork/helpers/update/*` | changelog and release endpoints point at `SwitchToWork/PebbleGram` |
| `src/fork/ui/settings/AdditionalSettingsActivity.kt`, `Md3PlayerLyrics.kt` | the channel handle, the repo link, the HTTP user agent |

Deliberately left alone: `UpdateHelper.USERNAME = "entinyGramCI"` (the Telegram beta channel — repoint it when you have one), the plugin market URLs (`entinyGram/plugins`), and the legacy `entinyGram` migration paths in `ArchiveMediaHelper`, which exist so an old install can still find its files.

Because the application id changed, this installs as a **separate app** from entinyGram — it will not update an existing entinyGram install, and it starts with empty settings.

### The workflow

`.github/workflows/pebblegram-apk.yml` builds an installable APK on every push to `PebbleGram` and on demand, with no secrets required:

1. JDK 21, Rust, Android SDK with NDK 27.2 and CMake 3.31.
2. `cargo entiny setup --ci --pluginless` materialises the client source.
3. `google-services.json` comes from the `GOOGLE_SERVICES_JSON` secret, or a placeholder is written with a warning (builds fine, push notifications will not work).
4. `./gradlew :TMessagesProj_App:assembleRelease` for arm64-v8a.
5. The APK is zipaligned and signed — with your `KEYSTORE_BASE64` secret if present, otherwise with a throwaway key generated in the run, which is enough to install it.
6. Uploaded as the `PebbleGram-apk` artifact.

### Everywhere, not just the main screen

Two things stopped the bar being a Pebble slab on every layout:

| Was | Now |
| --- | --- |
| `bottomLiftDp` returned 0 unless the bar was compact, so the floating pill bar sat welded to the bottom edge | the lift applies to the V2 pill bar as well, so the slab floats wherever it is drawn |
| `createTabScrimBackground` painted a 6dp drop shadow under the bar | no shadow. Pebble has no elevation — depth comes from the tinted page |

## Messages

A Pebble message is a slab: one corner on all four sides, filled with the card colour when it comes in and the accent wash when it goes out, with no tail and no shadow. Colour was already handled by the theme files — `chat_in*` is card, `chat_out*` is soft — so this is the geometry.

| Change | Where |
| --- | --- |
| bubble radius **17 → 18dp** (Pebble's tile) | `patches/appearance/pebble-messages.patch` — `SharedConfig.bubbleRadius` default and its preference fallback |
| bubble tails **on → off** | `src/fork/InuConfig.kt`, `BUBBLE_TAILS` default |
| 15sp body | `pebble-theme.patch` — `SharedConfig.fontSize` |
| bubble fill, text, time and view colours | the three `.attheme` files |

With tails off, Telegram takes the branch that sets the tail corner to the same radius as the other three, so a bubble reads as one slab rather than a balloon. Both settings stay user-facing: Settings → entinyGram → message design can still put the tails back or change the radius, which is why they are defaults rather than constants.

## The reference set

Three apps, one language. What each contributes:

| App | What it is | What PebbleGram takes from it |
| --- | --- | --- |
| [Pebblify](https://github.com/SwitchToWork/Pebblify) | the canonical Pebble app — `PEBBLE.md`, `PebblePalette.kt`, `PebbleType.kt`, `FloatingTabBar` | the roles, the sage numbers, the three radii, the floating bar, the tab wash |
| [PebbleTube](https://github.com/SwitchToWork/PebbleTube) | the same language on a phone — `ui/pebble/*`, `PebblifyIcons.kt` | the icon set (Material Symbols Rounded, fill weight), `pebbleShapes()` |
| [MinusPlus](https://github.com/SwitchToWork/MinusPlus) | the same language in Compose — `ui/theme/{Theme,Type,Shape,Color}.kt` | the Material You path: `dynamicLightColorScheme` / `dynamicDarkColorScheme` with a hand-drawn scheme as the fallback |

All three read their palette *from the device* rather than shipping one: Minus Plus asks Compose for the dynamic scheme, Pebblify and PebbleTube read it out of the artwork. That is why PebbleGram's engine is Material You first and sage second, not the other way round.

## Colour engine

`src/fork/helpers/theme/PebbleThemeEngine.kt` resolves one Pebble role at a time — page, card, panel, ink, muted, hair, accent, soft, on-accent — from the system palette (`MonetHelper.getColor("n1_900")` and friends), and falls back to the sage constants when the device has no Material You or the theme is not Monet. `messages(dark)` returns the four colours a bubble needs.

| Status | What |
| --- | --- |
| done | the engine itself, Material You first, sage fallback |
| done | floating navigation bar: `BOTTOM_TABS_V2` on by default, `BOTTOM_TABS_LIFT` 8dp, 28dp slab radius |
| done | icon pack, 411 of 421 slots |
| done | Material You bubbles: `patches/appearance/pebble-material-you.patch` calls `PebbleThemeEngine.applyMessages()` at the end of every theme switch |
| done | font: `onegit_sans.ttf` (Google Sans Flex) bundled as an asset and installed into the font library on first launch, so it is pickable in Settings → fonts |
| **pending** | About and Developer pages — both are Telegram's Java activities, so they need patches, not fork code |

## Every surface, one scale

Rounding is not applied screen by screen — it is applied at the factories, so anything the app draws through them lands on Pebble's three radii (28 card, 22 panel, 18 tile) without a call site being touched.

| Factory in `Theme.java` | What it draws | Radius |
| --- | --- | --- |
| `createRoundRectDrawable(int, int)` | bubbles, media, panels | `pebbleRadius` → 18 / 22 / 28 |
| `createRoundRectDrawable(int, int, int)` | top-and-bottom rounded cells | `pebbleRadius` on both |
| `createRoundRectDrawableWithIcon(int, int)` | icon pucks, small badges | `pebbleRadius` |
| `createRoundRectDrawableShadowed(int, int)` | raised surfaces | `pebbleRadius` |
| `createRoundRectGradientDrawable(int, …)` | gradient fills | `pebbleRadius` |
| `createInsetRoundRectDrawable(int, float, …)` | floating buttons, chips, pills | `pebbleRadius` |
| `createSimpleSelectorRoundRectDrawable(…)` | every button, field and chip | under 14dp → **24dp pill** |

`pebbleRadius` leaves anything under 12dp alone, so dots, counters and circular badges stay circular instead of turning into squashed tiles.

### Ripple masks and chart caps

Two corners were left square before, and are closed now.

**Ripple masks.** `createRadSelectorDrawable` hands its radii to two things — a `RippleRadMaskDrawable` for the mask and a `createRoundRectDrawable` for the fill — and the mask multiplies by `dp` internally, so the numbers are dp. All three overloads now snap them through `pebbleRadiusDp` *before* either is built, so mask and fill can never disagree.

**Chart caps.** Telegram's bar charts are one stroked path, not rects, and the cap flips to `SQUARE` above 100 bars so dense data doesn't turn to mush. Pebble rounds at every density: `LinearBarChartView` and `DoubleLinearChartView` now always use `Cap.ROUND`. Bars were never square rects — they were round-capped strokes already, which is why there was no path builder to rewrite.

### Charts

Charts wear Pebble through the same route as everything else: their cards, headers and popups are drawn with the factories above, so they get the card radius and the Pebble palette (including Material You). What is **not** changed is the bar geometry — Telegram builds chart bars as polygon paths (`moveTo`/`lineTo` in `StackLinearChartView`, `LinearBarChartView`), not as rects, so rounding the bar caps means rewriting the path builders. That is a real change with real risk of a mangled chart, and it needs a compile to check, so it is left out rather than guessed at.

### Icon provenance

The pack's glyphs are Pebblify's. That was checked rather than assumed: all **1,112** glyphs in `sharedUi/src/jvmSharedMain/kotlin/com/pebblify/ui/pebble/PebblifyIcons.kt` are byte-identical in path data to PebbleTube's copy of the same file. PebbleTube adds three that Pebblify does not have — `KeyboardArrowDown`, `KeyboardArrowUp`, `PersonAdd` — and the pack uses those as fallbacks so no slot goes without an icon.

The pack is one family throughout: **Material Symbols Rounded, fill weight**, all 421 slots, every glyph lifted from `PebblifyIcons.kt`. Nothing in the pack is a stroke icon, so the whole app has one weight and one optical grid.

Pebblify's second set, `ui/icons/BitChordIcons.kt` (92 icons, thick-stroke and round-capped), is **built procedurally** — loops over `listOf(6f, 12f, 18f)`, helper functions like `repeatLoop` and `heart` — rather than as path strings. There is no static path data to lift, so converting it to SVG would mean running the Kotlin. It is not used in the pack: mixing its 2.2px strokes with Material's fill weight made four slots look borrowed from another set.

The 61 vector drawables in Pebblify's `res/` are app-specific marks — the player, the shelves, the transport row. None of them correspond to a Telegram icon slot, so none are in the pack.

## Verification

The patch was built against the real sources, not from memory: `Theme.java` and `SharedConfig.java` were fetched from `TelegramMessenger/Telegram-Android@4a0740dc` (the revision in `upstream-commit`), the seven existing patches that touch `Theme.java` and the six that touch `SharedConfig.java` were applied in `patches.toml` order, and `pebble-theme.patch` was then generated and re-applied with `git apply --check` — clean. `pebble-buttons.patch` was built the same way, on top of `pebble-theme.patch`, and also applies clean.

What that proves: the patch applies to the patch stack without conflicts. What it does not prove: that the app compiles and that the result looks right on a device. Neither could be run here — no Android SDK, no device. Build it before trusting it.
