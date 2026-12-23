# munyuk

An Android pet that sits over your other apps.

munyuk reads pet packages in the classic [OpenPets](https://github.com/OpenPetsHQ/openpets) format: a `pet.json` and one 8-column atlas of 192×208 frames. It is an Android take on that idea, not a port of the desktop app. The research behind it is [OpenPets on Android](https://vanipy.com/kaji/openpets-android/).

Site: https://vanipy.com/munyuk/

Debug APK: [munyuk-0.1.0-debug.apk](https://github.com/irvan-putra/munyuk/releases/download/v0.1.0/munyuk-0.1.0-debug.apk). It is a debug build, built by CI, and it has not been run on a phone yet.

## What works

- Reads a pet package: `pet.json` plus the atlas grid, with a reason when a package is rejected.
- Plays the six-frame idle loop from row 0 and the walk from row 1, in an Android view.
- One built-in pet, munyuk the monkey, drawn by `tools/make_spritesheet.py`.
- A browser preview of the same package on the site.

## What is not built

The bubble route, the overlay, the plugin bridge and the remote line. The roadmap is in [ROADMAP.md](ROADMAP.md), with one issue per open item.

## Build

Needs the Android SDK and JDK 17.

```
gradle :app:assembleDebug      # the debug APK
gradle :app:testDebugUnitTest  # the JVM tests
gradle :app:coverageCheck      # 100% on the renderer's plain-Kotlin classes
```

The debug APK is also built by CI and attached to the workflow run.

## Licence

AGPL-3.0. Built with AI assistance at Irvan's direction, and not everything here has been reviewed by him; see [AI-DECLARATION.md](AI-DECLARATION.md).
