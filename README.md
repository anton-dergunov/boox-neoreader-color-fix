# NeoReader Color Fix

On some colour Boox tablets, NeoReader shows a PDF's pictures in full colour for a moment, then blinks and turns them
very pale. Text stays fine, and EInkWise settings don't help. This small app keeps the normal colour. It needs no root
and does not modify NeoReader or the firmware.

Developed on one tablet: **Boox Tab X C, firmware 4.2 (build 2026-05-14), NeoReader 38720, PDFs**. EPUB, annotations,
other models and other firmware are untested. Please open an issue with your model, firmware and file type, whether it
works or not. The same complaint on Reddit:
[Faded colors on Neo reader after latest firmware update](https://www.reddit.com/r/Onyx_Boox/comments/1tw4qjb/faded_colors_on_neo_reader_after_latest_firmware/).

## Install

You need USB debugging on the tablet and `adb` on a computer.

**With a coding agent** (Claude Code, Codex or similar): connect the tablet and paste

> Install https://github.com/anton-dergunov/boox-neoreader-color-fix on my Boox tablet, connected with USB debugging,
> following its README. Ask me before you install, and ask me to do the steps in the tablet's settings. Do not turn off
> or bypass Play Protect, and do not remove accessibility services that are already on.

**By hand:**

1. Download `neocolorfix.apk` from the [latest release](https://github.com/anton-dergunov/boox-neoreader-color-fix/releases/latest)
   and run `adb install neocolorfix.apk`. (Installing from the tablet's file manager is untested; Android may then
   restrict accessibility access for it.)
2. On the tablet, under **Settings → Apps & Notifications**:
   - **App Startup**: turn it **on** for *NeoReader Color Fix*.
   - **Freeze Settings**: turn freezing **off** for it, and unfreeze it if it is frozen.

   Boox freezes newly installed apps, and then Android drops their accessibility service: without these settings the
   fix was lost at the first reboot. I changed both together, so possibly only one is needed.
3. Open *NeoReader Color Fix*, tap **Open Accessibility settings** and turn the service on. Or, by adb, keeping the
   services that are already on:

   ```sh
   adb shell 's=io.github.antondergunov.neocolorfix; cur=$(settings get secure enabled_accessibility_services); [ "$cur" = null ] && cur=; case "$cur" in *$s*) ;; *) settings put secure enabled_accessibility_services "${cur:+$cur:}$s/$s.ColorFixService";; esac; settings put secure accessibility_enabled 1'
   ```
4. Open a PDF with coloured pictures in NeoReader and turn a page.

To remove it: `adb uninstall io.github.antondergunov.neocolorfix`.

## Privacy

An accessibility service from a stranger deserves suspicion, so here is exactly what it can and does do. The code is
about 200 lines in [src](src/io/github/antondergunov/neocolorfix).

- It asks Android for window-change events from all apps, because it has to notice when you leave NeoReader. Such events
  can carry some text, such as a dialog's title. The code reads only the app and class names, never the text.
- It declares that it does not retrieve window content, so it cannot inspect what is on the screen.
- It requests no permissions. In particular it has no internet access.

## How it works

Whenever a document opens or becomes active, NeoReader calls `EpdController.disableColorAdjust()` (from its
`SystemColorFilterHandler`). That switches off a colour stage of the e-ink display, below the framebuffer, which is why
screenshots look normal. While NeoReader is in front, the service sends the opposite call: every 250 ms for the first
5 seconds after a document opens, then every 2 seconds. The real fix would be in NeoReader.

**Firmware check.** Android does not let an ordinary app call the firmware's own method for this, so the app sends the
same SurfaceFlinger transaction, number 1048721, taken from firmware 4.2. The app sends it only if the vendor build
fingerprint says Onyx and 4.2. On any other firmware it does nothing until you open the app and tap
**Use it on this firmware anyway**. The permission is for that exact firmware, so an update to another version asks
again. Before you tap it, compare the number with `ENABLE_COLOR_ADJUST` in `android.onyx.ViewUpdateHelper` in your
firmware's `framework.jar`.

## What was tested, and what wasn't

All by one person on one tablet, mostly on one PDF page of pastel diagrams:

- The state was hidden from the observer, who reported strong or pale. Direct call by adb (on, on, off, on): 4 of 4
  right. The app on and off (on, off, on, off), with the calls confirmed in the log: 4 of 4 right. An earlier run of the
  app did not match; its service kept running while switched off, which may explain it, and was fixed before the rerun.
- In the app's hidden-order test, another display setting (saturation factor) was still at a test value. After the
  reboot that cleared it, colour was still good, but that check was not blind.
- After a reboot with both settings of step 2: good colour. Without them: pale.
- Version 1.0.0 itself, with the order drawn at random for each state (on, off, off, off), one state at a time: 4 of 4
  right. It also survived two reboots with good colour.
- Two early observations are unexplained: one direct call seemed to do nothing, and a screenshot of the page looked pale
  in Gallery too.
- Not tested: any other firmware (including the app's opt-in for it), battery use (a timer runs while NeoReader is in
  front), surviving a firmware update, tapping the APK on the tablet instead of using adb.

## Limits

It restores the normal colour; pale originals stay fairly pale. I found no strength control that an ordinary app can
use. By adb, `service call SurfaceFlinger 1022 f 2.0` raises saturation for the whole
system until a reboot (`1.0` restores it).

**The first page is sometimes more saturated, and the next page turn makes it normal.** It depends on the last draw.
NeoReader draws pages with the Regal waveform, which gives the normal level. If it draws the first page before the
service has switched the colour stage back on, the display then redraws the difference with its automatic waveform, and
that looks stronger. Reproduced with the app paused, by sending the calls in the two orders: 4 of 4 told apart, order
hidden. Making it permanent would take an extra redraw of every page; removing it would take one after opening. The app
does neither.

## Check it yourself, or when it stops working

- `adb shell dumpsys package io.github.antondergunov.neocolorfix | grep enabled=`: `enabled=3` means frozen; see step 2.
- `adb shell settings get secure enabled_accessibility_services`: the service must be listed; see step 3.
- `adb logcat -s NeoColorFix`: expect `reader in front` when a document opens, and `colour adjust: ok` the first time
  (or `untested firmware, not sent`, see the firmware check above).

On firmware 4.2 the cause can be checked without the app. Open a page that looks pale, run
`adb shell service call SurfaceFlinger 1048721 i32 1` and turn a page. Use `0` instead of `1` to make it pale again.
**Do not run this on other firmware**: the number may mean something else there.

## Build and release

`./build.sh` needs the Android SDK (build-tools and a platform) and a JDK; no Gradle. Pushing a tag such as `v1.0.0`
builds, signs and publishes the APK ([release.yml](.github/workflows/release.yml)); the tag must match
`versionName` in `AndroidManifest.xml`, and `versionCode` must grow with every release. Builds you make yourself are
signed with your own debug key and cannot update an installed release.

MIT licence.
