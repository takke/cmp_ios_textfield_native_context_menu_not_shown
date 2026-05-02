# Repro: iOS edit menu missing "Paste" with `usingNativeTextInput(true)`

Minimal Compose Multiplatform 1.11.0-beta03 reproducer for an iOS-only bug:

> When `PlatformImeOptions.usingNativeTextInput(true)` is enabled (with
> `ComposeFoundationFlags.isNewContextMenuEnabled = true`), the iOS native
> edit menu does **not** include `Paste` (or `Select All`) on a caret-tap
> until the user has performed at least one selection action.
> Only `AutoFill` is shown initially.

## Versions
- Kotlin: 2.3.21
- Compose Multiplatform: 1.11.0-beta03
- Gradle: 9.5.0
- Tested on: iPhone 14 (real device); built with Xcode 26.0.1

## Project layout
- `shared/` — Kotlin Multiplatform module with `iosArm64` / `iosSimulatorArm64` targets.
  - `src/iosMain/kotlin/main.ios.kt` is the entry point. It exports `MainViewController()`.
- `iosApp/` — Xcode project that consumes the shared framework.
  - The Build Phase runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode`
    automatically when you Run from Xcode, so the framework is always rebuilt.

## Build & run

```bash
# Optional CLI build sanity check
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64

# Open in Xcode and run on a simulator
open iosApp/iosApp.xcodeproj
```

In Xcode, pick an iOS Simulator (e.g. iPhone 16) and Run.

## Reproduction steps
1. Copy something to the simulator clipboard
   (e.g. via **Edit > Copy** in the simulator menu, or copy text in another app).
2. Wait 500 ms after launch — the field auto-focuses and the keyboard appears.
3. Type `abc`.
4. Tap at the end of the text (caret position, no selection).
5. **Observe**: only `AutoFill` is shown in the edit menu. `Paste` is missing.
6. Double-tap `abc` to select it.
   The edit menu correctly shows `Cut | Copy | Paste | AutoFill`.
7. Tap elsewhere to deselect, then tap the caret again.
8. **Observe**: now the edit menu shows `Paste | Select All | AutoFill`.

The bug is the asymmetry between steps 4 and 7: the `Paste` action is only
available after a selection has occurred at least once. The pasteboard is
the same in both cases, and the magnifier/selection handles confirm we are
already on the iOS-native UITextInput path.

## What we already ruled out
| Hypothesis | Result |
|---|---|
| Programmatic `requestFocus()` racing with UITextInput session init | No — increasing `delay()` to 500 ms / 1 s / 2 s has no effect |
| Auto-focused field vs. user-tap focused field behaving differently | No — both behave identically |
| Empty field issue (CMP-4353) | Distinct — the bug here persists even after `abc` is typed |
| Pasteboard empty | No — verified copy succeeded by checking the post-selection menu |

## Likely cause (speculation)
On iOS 16+, `UIEditMenuInteraction.presentEditMenu(with:)` is the modern API
for showing edit menus. The CMP native text input path appears to wire the
full action set (`Paste`, `Select All`, …) only into the **selection-change**
code path, not into the initial **caret-tap** code path. The system therefore
falls back to its own built-in items (`AutoFill`) until a selection has been
made.

## Workaround we are shipping
We will turn off `usingNativeTextInput` by default in our app and let users
opt-in (with a note that `Paste` may be missing) until this is fixed upstream.

## Related
- [CMP-4353](https://youtrack.jetbrains.com/issue/CMP-4353) — earlier related
  symptom (different cause; predates `usingNativeTextInput`).
