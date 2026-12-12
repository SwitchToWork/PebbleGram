# PebbleGram

One repository, three branches, two Telegram Android forks.

| Branch | What it holds | Upstream | Snapshot commit |
| --- | --- | --- | --- |
| `main` | Both codebases side by side under `nagramxf/` and `entinygram/`, plus this README, `PORT_PLAN.md` and `UPSTREAM.md` | merge of the two branches | — |
| `NagramXF` | The complete Nagram XF source tree at the repository root | [Keeperorowner/NagramXF](https://github.com/Keeperorowner/NagramXF), branch `dev` | `d13c0a3b`, 2026-12-11 |
| `entinyGram` | The complete entinyGram source tree at the repository root | [entinyGram/android](https://github.com/entinyGram/android), branch `main` | `a636388f`, 2026-12-12 |

## What `main` is, and what it is not

`main` is a real merge commit with three parents (the original `main`, `NagramXF` and `entinyGram`). It merges the two **source trees**, not the two apps.

NagramXF is a Java fork of Telegram for Android (via Nagram X, which builds on NekoX). entinyGram is a Kotlin patch stack layered on inugram and the official client, driven by its own `cargo entiny` tooling. The two share no git history and no project layout, so no mechanical merge produces a single working APK. Combining their features means porting code, and [`PORT_PLAN.md`](PORT_PLAN.md) is the roadmap for that.

## Layout on `main`

```
nagramxf/        NagramXF source tree, unchanged (TMessagesProj/, build files, .gitmodules)
entinygram/      entinyGram source tree, unchanged (src/, patches/, tools/, sdk/, FEATURES.md)
PORT_PLAN.md     feature inventory, overlap analysis, port order and mechanics
UPSTREAM.md      exact provenance of both snapshots
README.md        this file
```

## Building each app

Each subfolder is a complete, self-contained project. Build one at a time, from inside its own directory.

### NagramXF (`nagramxf/`)

```bash
cd nagramxf
git submodule update --init --recursive --depth=1     # submodule content is not in this snapshot
```

Then follow the upstream compilation guide: put `TELEGRAM_APP_ID` and `TELEGRAM_APP_HASH` in `local.properties`, supply your own `release.keystore` and `google-services.json`, and open the project in Android Studio.

### entinyGram (`entinygram/`)

```bash
cd entinygram
cargo entiny setup      # links resources and prepares submodules
```

Install Git and Rust first. Project tools live in `tools/entiny` and run as `cargo entiny <command>` from the repository root. Local Gradle builds include uncommitted stock edits; see `docs/skills/patches/SKILL.md` for the patch workflow.

## About these snapshots

Both branches are shallow snapshots: one commit each, containing the upstream tree at the commit listed above, with no upstream git history. Submodule directories are empty in both trees; `.gitmodules` is intact, so `git submodule update --init` restores them.

`UPSTREAM.md` records the exact commit, date, file count and what was left out.

## Licensing

Nothing here is relicensed. NagramXF is GPL-2.0-or-later (Telegram for Android lineage) — see `nagramxf/LICENSE`. entinyGram's patchset is MIT and the app it builds contains GPL-2.0-or-later components — see `entinygram/LICENSE`. Any code carried from one project into the other keeps its original license and credit.
