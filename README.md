# MBUX FlowUX-Style Android Car Launcher (Unplug T3L)

A standalone Android home-screen car launcher inspired by the **flowUX synesthesia** horizontal paged-card layout with a dark **Mercedes-Benz MBUX** obsidian + ambient blue horizon skin.

## Features
- **3-page horizontal tile carousel** (`ViewPager2` + page indicator dots):
  - Page 1: `RADIO`, `NAVIGATION`, `MUSIC` (launches `com.custom.mbuxmusic` / **MBUX Media** first), `PHONE`
  - Page 2: `VEHICLE`, `VIDEO`, `DASHCAM`, `STORE`
  - Page 3: `FAVORITES` (All Apps), `DSP / EQ`, `CAR SYSTEM`, `SETTINGS`
- **Top status strip** with Home shortcut, `MBUX` badge, Search pill, Ambient Accent switcher (`BLUE`, `CYAN`, `AMBER`, `VIOLET`), and live clock.
- **Multi-column All Apps drawer** with live search/filtering.
- **Launcher Settings overlay** with one-tap **Set as Default Home**, accent theme toggle, System Settings, and DSP/Equalizer shortcuts.
- **GitHub Actions APK builder** pre-configured to use GitHub's preinstalled Android SDK (outputs `MBUX-FlowUX-Launcher-T3L-debug`).
