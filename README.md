# DRI Timer

**Two-level interval timer for Android**\
Short interval signals inside a longer overall period. Sound or vibration. Works with the screen off and in the background.

---

## Overview

A focused timer with two independent levels:

- **Main Timer** — the overall period
- **Segment Interval** — short repeating signals during the main period

While the timer is running, short cues mark each segment. When the main timer ends, a distinct final signal plays.

The app continues working in the background and with the screen locked. This is especially useful when you cannot look at a phone or stopwatch and need to keep attention on the session and the person you’re working with.

---

## How it works

1. Set the **Main Timer** (total duration)
2. Set the **Segment Interval**, or turn off its switch to use only the main timer
3. Choose **End Mode**:
   - **Independent** — stops exactly at the set time (last segment may be shorter)
   - **Alignment** — rounds the total time up so every segment is complete
4. Select **Sound** or **Vibration**
5. Press Start

---

## Key features

- Dual-level timing (overall period + repeating segments), with an optional main-timer-only mode
- Two end modes: exact time or alignment to full cycles
- Distinct short signals and a clear final signal
- Dual progress rings (overall + current segment) with segment counter
- Save and quickly load custom presets
- Persistent notification with Pause / Resume / Stop controls (works on lock screen)
- Light / Dark / System themes
- Fully offline — no account, no tracking, no internet required

---

## Typical use

Useful whenever you need a clear overall period with regular internal markers and hands-free operation:

- Structured sessions that require consistent intervals (for example, DRA, DRI and similar procedures)
- Work or study blocks with micro-checkpoints
- Fitness circuits and interval training
- Presentations with periodic time checks

The quiet background operation lets you keep focus on the person and the procedure without constantly checking the time.

---

## Notes

- Make sure Alarm/Notification volume is up when using Sound mode, or switch to Vibration.
- On some devices aggressive battery optimization can affect background timers. Use the in-app prompt to exclude the app if needed.

**Disclaimer**\
This is a general-purpose interval timer. It is not a medical device and is not intended to diagnose, treat, cure, or prevent any condition. It does not replace professional judgment or supervision.

---

## License and source

Project-authored code, documentation, and artwork are licensed under the GNU Affero General Public License v3.0 only (AGPL-3.0-only), except for the Pandora logo and stylized Pandora wordmark. See [LICENSE](LICENSE).

The Pandora logo (a box with a hand, a tentacle, and a robot) and stylized Pandora wordmark are reserved brand assets, excluded from the AGPL grant. All rights reserved; separate permission from their copyright holder is required for use, copying, modification, or distribution, except as permitted by applicable law or an existing license. The exact files and terms are listed in [BRANDING.md](BRANDING.md). Forks can remove or replace these assets; the rest of the project remains under AGPL-3.0-only.

The Gradle wrapper and third-party dependencies retain their own licenses.

The public source repositories are [GitLab](https://gitlab.com/pandoranrsk-group/dri-timer) and [GitHub](https://github.com/pandoranrsk-web/DRI-Timer).
