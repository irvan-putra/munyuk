# Roadmap

What it is: an Android pet that sits over other apps, reading pet packages in the classic OpenPets format. Research: https://vanipy.com/kaji/openpets-android/

## Built

- Pet package reader: manifest plus atlas grid, with a reason when a package is rejected.
- Idle loop from row 0 and the walk from row 1, played in an Android view.
- One built-in pet, drawn by `tools/make_spritesheet.py`.
- Browser preview of the same package on the site.
- CI builds the APK, runs the JVM tests, and gates coverage at 100% for the renderer's plain-Kotlin classes.
- Signed release builds: munyuk's own key in Actions secrets, a cold copy in cadang, the certificate fingerprint in [SIGNING.md](SIGNING.md).
- Launcher icon from `tools/badge_icon.py`: one picture, the version as a full-width strip, one variant.
- Notification bubble: a conversation notification with the pet's line, a long-lived shortcut, bubble metadata, and the pet in the expanded panel. Confirmed on Irvan's phone at 0.1.4, and again at 0.1.15 with a plain notification. At 0.1.16 the same notification with the app's own card did not float, so the card is the strong suspect and 0.1.17 tests the system's layout with the Pet him button. It posts on one category, `pet-bubble`, named "Pet bubble", and the categories earlier builds created (`pet`, `pet-bubble-v4`, and a versioned `pet-0.1.x`) are deleted when it is made, so the phone's notification page has a single entry.
- A crash screen instead of a silent close, and one diagnostic line on the pet screen for each step of the bubble's path. The channel's own `canBubble` is not among them: Android resets that field for every channel an app creates, so a false there is the system's default, not a verdict; `areBubblesAllowed` is the value that means something.
- Out of 0.1.17 while the bubble is tested: the pet's picture, which lived in the app's own card and cannot come back without it. The card goes; the Pet him button is back as an action.

## Open

- Overlay window and foreground service — [#2](https://github.com/irvan-putra/munyuk/issues/2)
- Plugin bridge — [#3](https://github.com/irvan-putra/munyuk/issues/3)
- Remote line to the desktop pet — [#4](https://github.com/irvan-putra/munyuk/issues/4)
- Reactions and the rest of the classic rows — [#5](https://github.com/irvan-putra/munyuk/issues/5)
- Full check standard: lint, format, Android-class coverage, duplication, page checks — [#6](https://github.com/irvan-putra/munyuk/issues/6)
- Import a pet package from storage — [#8](https://github.com/irvan-putra/munyuk/issues/8)

## Ruled out

- Porting the Electron app: there is no Electron on Android.
- Running desktop agent hooks (MCP, Claude Code, OpenCode) on the phone: there is nothing there to hook.
