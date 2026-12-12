# Upstream provenance

Both branches are shallow snapshots taken from the upstream default branches. No upstream git history is carried over; each branch holds a single tree.

## NagramXF

| Field | Value |
| --- | --- |
| Repository | https://github.com/Keeperorowner/NagramXF |
| Branch | `dev` (upstream default) |
| Commit | `d13c0a3b48783d666736ff58e323a9467c09a068` |
| Commit date | 2026-12-11T03:13:05Z |
| Commit subject | Version Bump |
| Snapshot taken | 2026-12-12 |
| Files | 25,311 |
| Uncompressed tree size | 781.9 MB |
| Language | Java (Telegram for Android lineage) |
| License | GPL-2.0-or-later (`LICENSE`) |
| Submodules | 30 entries in `.gitmodules`, directories left empty in this snapshot |

Lineage: Telegram for Android → NekoX → Nagram X → Nagram XF. Nagram XF's own README describes it as "a fork of Nagram X with additional features. Includes most features from exteraGram and AyuGram."

What the tree contains at the root: `TMessagesProj/`, `TMessagesProj_Modules/`, `Tools/`, `buildSrc/`, `sdk_pysrc/`, `gradle/`, `media_settings.gradle`, `settings.gradle`, `build.gradle`.

Native dependencies are large: `TMessagesProj/jni/` alone is the bulk of the tree (vendored C/C++ and prebuilt static libraries, including files up to 22 MB).

## entinyGram

| Field | Value |
| --- | --- |
| Repository | https://github.com/entinyGram/android |
| Branch | `main` (upstream default) |
| Commit | `a636388f8d74f4159ca1d16c6f5a70a28d86add2` |
| Commit date | 2026-12-12T07:55:40Z |
| Commit subject | [chat] hide selected forum topics locally |
| Snapshot taken | 2026-12-12 |
| Files | 2,388 |
| Uncompressed tree size | 24.6 MB |
| Language | Kotlin (patch stack over inugram) |
| License | MIT for the patchset (`LICENSE`); the built app contains GPL-2.0-or-later components |
| Submodules | None checked out in this snapshot |

Lineage: entinyGram describes itself as "an independent patchset on top of official Telegram and Inugram". Its repository is small because the client source itself is fetched by its own tooling rather than committed: `src/` holds fork code, `patches/` and `patches.toml` hold the ordered patch stack, `tools/entiny` is the `cargo entiny` toolchain, and `sdk/` is the plugin SDK. `upstream-commit` records the base revision.

Root entries: `src/`, `patches/`, `patches-native/`, `patches.toml`, `tools/`, `sdk/`, `docs/`, `assets/`, `changelogs/`, `FEATURES.md`, `upstream-commit`, `package.json`, `bun.lock`, `.cargo/`.

## What was excluded

- **Upstream git history.** Both branches are one commit each. Use the upstream repositories when you need `git log`, `git blame` or release tags.
- **Submodule working trees.** NagramXF declares 30 submodules (ffmpeg, libvpx, dav1d, opusfile, ogg, tlottie, jlatexmath and others). `.gitmodules` is present, so `cd nagramxf && git submodule update --init --recursive --depth=1` restores them.
- **entinyGram's generated client source.** It is produced by `cargo entiny setup` from the recorded `upstream-commit`, not committed upstream, and not included here.
- **Build outputs, keystores and API credentials.** None are present, and none should be committed.

## How the import was done

The NagramXF tree was uploaded in 40 content chunks and finished with a descriptive tip commit, because the upload path available here rejects any single push whose body exceeds roughly 30 MB. The resulting tree is byte-identical to upstream `dev` at `d13c0a3b` — verified by comparing tree object IDs. The chunk commits are visible in the branch history; `git diff` against the tip shows no differences.

`entinyGram` was imported as a single commit.
