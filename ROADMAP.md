# Roadmap

What it is: an Android pet that sits over other apps, reading pet packages in the classic OpenPets format. Research: https://vanipy.com/kaji/openpets-android/

## Built

- Pet package reader: manifest plus atlas grid, with a reason when a package is rejected.
- Idle loop from row 0 and the walk from row 1, played in an Android view.
- One built-in pet, drawn by `tools/make_spritesheet.py`.
- Browser preview of the same package on the site.
- CI builds the debug APK, runs the JVM tests, and gates coverage at 100% for the renderer's plain-Kotlin classes.

## Open

- Notification bubble route — [#1](https://github.com/irvan-putra/munyuk/issues/1)
- Overlay window and foreground service — [#2](https://github.com/irvan-putra/munyuk/issues/2)
- Plugin bridge — [#3](https://github.com/irvan-putra/munyuk/issues/3)
- Remote line to the desktop pet — [#4](https://github.com/irvan-putra/munyuk/issues/4)
- Reactions and the rest of the classic rows — [#5](https://github.com/irvan-putra/munyuk/issues/5)
- Full check standard: lint, format, Android-class coverage, duplication, page checks — [#6](https://github.com/irvan-putra/munyuk/issues/6)
- App icon with the version strip, and a signed release build — [#7](https://github.com/irvan-putra/munyuk/issues/7)
- Import a pet package from storage — [#8](https://github.com/irvan-putra/munyuk/issues/8)

## Ruled out

- Porting the Electron app: there is no Electron on Android.
- Running desktop agent hooks (MCP, Claude Code, OpenCode) on the phone: there is nothing there to hook.
