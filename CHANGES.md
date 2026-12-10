# Changes from SimpMusic

CyberSync is a modified version of SimpMusic, changed from 21 November 2026 onward. This file is the notice of modification
that section 5(a) of the GPL asks for.

Based on:

- [maxrave-dev/SimpMusic](https://github.com/maxrave-dev/SimpMusic) at commit `f78a4fd6da9680e5771f4763194d2895d26914fd` (14 November 2026)
- [maxrave-dev/core](https://github.com/maxrave-dev/core) at commit `8413a257cbe45d102a9f101f2760e35b549e4d9e` (12 November 2026), kept in `core/`

Left out of this repository because no build uses them: the store listing, screenshots, changelogs, GitHub workflows and
editor configuration of the original project.

## 2.8.0 (10 December 2026)

- E-ink: a new "Focus mode: E-ink" switch under Focus mode in Settings > User interface. It turns Focus mode into black and white ink, with a short e-paper refresh flash between pages. The Theme setting picks a white page (Light) or a black page (Dark). Continuous motion stops: the circuit, sound bar, playing indicator, loaders, scrolling titles, page slides and the cover reveal. New files: `ui/theme/Eink.kt` (the ink filter, and pop-up wrappers so sheets, dialogs and menus are inked too) and `ui/theme/StillMarquee.kt`.
- ASCII cover art: 224 columns instead of 56 (16 times the characters). It now appears in random columns filling from the top or the bottom, over 1.2 seconds.
- Not tested on an Android device before release.

## 2.7.1 (7 December 2026)

- ASCII cover art: the Now Playing square redraws the song's cover in text, in the cover's own colours. It loads once the song is playing and types itself in row by row. Click the square to switch to the sound bar and back
- Smooth Operatorr (beta, off by default, Windows): beat-matched transitions. Measures each song's tempo and bars, nudges the next song's speed up to 6% and swaps the bass on the beat
- Keep playing in background (on by default, Windows): while music plays, the PC does not fall asleep on its own
- Fixed a crash when a liquid-glass button had the angled CyberSync corner

## 2.7.0 (4 December 2026)

- Neon colour in Settings: cyan, red, blue, purple, pink, green or white, or any colour by its code (#RRGGBB). The playing indicator, song rows and sound bar follow it
- Close when idle (on by default): the app closes itself after 30 minutes with nothing playing and no input, in the background too
- Back up when closing (on by default): settings and library are saved each time the app closes, to Download/CyberSync on Android and Documents/CyberSync Backups on Windows. The first screen after a reinstall or a settings reset offers "Restore my setup from a backup"
- Search box on album pages (filters the album's tracks) and artist pages (searches that artist's songs)
- Crossfade removed: tracks now play straight into each other

## 2.6.6 (27 November 2026)

- Focus mode is dark by default: Apple's dark colours (black pages, system grey surfaces, red accent). It follows the Theme setting, so choosing Light there gives the light look
- On Windows the shell around the page (window, panels, frame) loses its neon colours in Focus mode

## 2.6.5 (27 November 2026)

- Fixed a crash at launch on Android when liquid glass was switched on, made likely by Focus mode turning glass off a moment after it loaded
- New crash screen on Android with a "Reset settings and restart" button beside Restart, Copy error details and Close. Resetting clears the settings only; the library, downloads and playlists stay
- The liquid glass switch is greyed out while Focus mode is on, since Focus mode draws no glass

## 2.6.4 (27 November 2026)

- Focus mode, a switch in Settings: a plain light look with system-style lists and rounded shapes, the Inter font, and no glass, cyberpunk effects, page transitions or animated loader
- Search box at the top of Settings
- Inter font added (SIL Open Font License, `licenses/Inter-OFL.txt`)

## 2.6.3 (25 November 2026)

- No artwork anywhere: covers, portraits, avatars, backdrops, canvases and animated covers are no longer loaded or drawn, in the app, its notifications or its widgets. The sound-reactive bar in Now Playing stays
- Home shelves are rectangular tiles
- Home no longer loses the shelves built from the listener's picks on a slow connection

## 2.6.2 (25 November 2026)

- Home is built from the listener's own top artists and songs, asked for on first launch and editable in Settings

## 2.6.1 (24 November 2026)

- In-app update: downloads the APK from this repository's releases and opens the installer (Android)
- Notifications restyled, with the CyberSync status bar icon
- The loading animation finishes its pass before a page appears

## 2.6.0 (21 to 23 November 2026)

- Renamed to CyberSync, with its own application id, logo and icons
- Cyberpunk look in dark theme: colours, fonts, cut-corner shapes, buttons, player bar, loader, sidebar and settings
- Sound-reactive Now Playing artwork, with the audio analysis behind it on Android and desktop
- Artwork replaced by generated plates
- Update check reads this repository's GitHub releases instead of SimpMusic's
- The original project's review, star and blog prompts removed
- Fixed a crash at startup on narrow screens
