# Roadmap

What it is: an Android pet that sits over other apps, reading pet packages in the classic OpenPets format. Research: https://vanipy.com/kaji/openpets-android/

## Built

- Pet package reader: manifest plus atlas grid, with a reason when a package is rejected.
- Idle loop from row 0 and the walk from row 1, played in an Android view.
- One built-in pet, drawn by `tools/make_spritesheet.py`.
- Browser preview of the same package on the site.
- CI builds the APK, runs the JVM tests, and gates coverage at 100% for the renderer's plain-Kotlin classes.
- Signed release builds: munyuk's own key in Actions secrets, a cold copy in cadang, the certificate fingerprint in [SIGNING.md](SIGNING.md).
- Launcher icon from `tools/badge_icon.py`: a paw print, the version as a full-width strip, one variant. Not the pet's face: the app icon is its own mark.
- Notification bubble: a conversation notification with the pet's line, a long-lived shortcut, bubble metadata, and the pet in the expanded panel. Confirmed on Irvan's phone at 0.1.4, at 0.1.15 with a plain notification, and at 0.1.17 with the Pet him action on it. The same notification with the app's own card did not float at 0.1.16, so the card is retired and the picture is the notification's large icon instead. It posts on one category, `pet-bubble`, named "Pet bubble", and the categories earlier builds created (`pet`, `pet-bubble-v4`, and a versioned `pet-0.1.x`) are deleted when it is made, so the phone's notification page has a single entry.
- The bubble's own panel: a card with the pet, its current line and the Pet him button, sized for a floating window. The card is the bubble activity's layout, not a custom content view on the notification.
- The notification's avatar and large icon: the pet's face in colour, cropped to the head's own drawn pixels and scaled to fill the square at 48dp (126px at his 2.625 density), so the conversation's round slot is filled the way an app icon is rather than showing a face with a ring of background.
- The conversation's person is not marked important: that is Android's priority-conversation flag, and One UI draws it as a ring around the row's badge. Confirmed on Irvan's phone by turning priority off there, which removed the ring; the bubble does not need the flag.
- `ic_notification` is the one-colour eye glyph: it belongs to the status bar and to the Pet him action icon, and nothing else. A bubble takes its avatar from the conversation's shortcut icon, so putting the eye there is what made the bubble monochrome.
- The notification's small icon: `ic_notification_small`, a one-colour paw print with transparency, so the system can tint it and it reads at status-bar size. Measured at 24 px it draws 20 by 19 units centred at 12, 13.5, close to the 22-in-24 box Android's own icons fill. Irvan's pick: the paw for the status bar, the pet's face for everything bigger. The launcher icon is the pet's face at full bleed, with the version strip laid over the bottom of the artwork rather than cut out of it.
- A crash screen instead of a silent close, and one diagnostic line on the pet screen for each step of the bubble's path. The channel's own `canBubble` is not among them: Android resets that field for every channel an app creates, so a false there is the system's default, not a verdict; `areBubblesAllowed` is the value that means something.
- Ruled out by the bubble: a custom content view on the notification, in either form. The card looked better and cost the bubble at 0.1.16 with both views, and again at 0.1.20 with the expanded view alone; the picture is the large icon and the card lives in the bubble's own activity.
- Ruled out by the bubble: `BigPictureStyle` for a big image in the shade. A notification has one style, and `MessagingStyle` with a `Person` is what makes it bubble; the picture is the large icon instead.

## Open

- Overlay window and foreground service — [#2](https://github.com/irvan-putra/munyuk/issues/2)
- Plugin bridge — [#3](https://github.com/irvan-putra/munyuk/issues/3)
- Remote line to the desktop pet — [#4](https://github.com/irvan-putra/munyuk/issues/4)
- Reactions and the rest of the classic rows — [#5](https://github.com/irvan-putra/munyuk/issues/5)
- Full check standard: lint, format, Android-class coverage, duplication, page checks — [#6](https://github.com/irvan-putra/munyuk/issues/6)
- Browser coverage for the preview script, and the gate that reads it — [#12](https://github.com/irvan-putra/munyuk/issues/12)
- Import a pet package from storage — [#8](https://github.com/irvan-putra/munyuk/issues/8)
- The pet is a snake, because Python, and it sheds its old skin when it gets a new on-device model — [#9](https://github.com/irvan-putra/munyuk/issues/9)
- The pet's line from an on-device model, no cost per interaction; speed, memory and battery on a cheap phone decide it, with the numbers on the [Daya page](https://vanipy.com/daya/small-models-experiment.html) — [#10](https://github.com/irvan-putra/munyuk/issues/10)
- A licence line for every model before it ships: YOLOv8n is AGPL-3.0, Silero's voice activity model is non-commercial, the Indonesian Piper voice was trained on a non-commercial dataset — [#11](https://github.com/irvan-putra/munyuk/issues/11)
- Mutation testing: PIT on the JVM unit tests, the gate and the first measurement — [#13](https://github.com/irvan-putra/munyuk/issues/13)

## Ruled out

- Porting the Electron app: there is no Electron on Android.
- Running desktop agent hooks (MCP, Claude Code, OpenCode) on the phone: there is nothing there to hook.
