# NeoReader Color Fix

A small Android app that stops NeoReader from showing PDF colours pale on a Boox Tab X C. It needs no root, does
not modify NeoReader or the firmware, and has no internet permission.

Tested on Tab X C, firmware 4.2 (build 2026-05-14), NeoReader 38720, with PDFs. Other models and formats are untested.

## The problem

When NeoReader opens a document, pictures appear in full colour for a moment, then blink and turn very pale. Text
and the PDF itself are fine, and EInkWise settings do not help.
The same complaint on Reddit: [Faded colors on Neo reader after latest firmware](https://www.reddit.com/r/Onyx_Boox/comments/1tw4qjb/faded_colors_on_neo_reader_after_latest_firmware/).

## The cause

NeoReader calls `EpdController.disableColorAdjust()` whenever a document opens or becomes active
(`SystemColorFilterHandler`). It is a SurfaceFlinger transaction, code 1048721, that switches off a colour stage of the
e-ink display, below the framebuffer, so screenshots look normal. NeoReader turns it back on when it loses focus.

## The fix

An accessibility service sees that NeoReader is in front and sends the opposite call: every 250 ms for the first
5 seconds after a document opens, then every 2 seconds. It only receives window changes (which app is in front) and
cannot read the screen.

## Install

1. `./build.sh` (needs the Android SDK with build-tools and a platform, and Android Studio's JDK; no Gradle).
2. `adb install -r build/neocolorfix.apk`
   If Play Protect warns about an app for an older Android version, the target SDK in `AndroidManifest.xml` is too old:
   raise it rather than dismissing the warning.
3. On the tablet, under **Settings → Apps & Notifications**:
   - **App Startup**: turn it **on** for *NeoReader Color Fix*.
   - **Freeze Settings**: turn freezing **off** for *NeoReader Color Fix* (and unfreeze it if it is frozen).

   Without this, Boox freezes the app, at the latest at the next boot, and Android drops its service.
4. Open the app, tap **Open Accessibility settings** and turn the service on. Or, by adb, keeping the services that
   are already on:

   ```
   adb shell 'cur=$(settings get secure enabled_accessibility_services); settings put secure enabled_accessibility_services "$cur:com.anton.neocolorfix/com.anton.neocolorfix.ColorFixService"'
   ```

Updating with `adb install -r` kept the freeze setting and the service. Uninstalling the app undoes everything.

## If it stops working

1. `adb shell dumpsys package com.anton.neocolorfix | grep enabled=`: `enabled=3` means it is frozen; redo step 3.
2. `adb shell settings get secure enabled_accessibility_services`: the service must be listed; redo step 4.
3. `adb logcat -s NeoColorFix`: `reader in front` appears when a document opens, and `colour adjust: <error>` if the
   call fails. A firmware update that renumbers the transaction may fail silently; find the new value of
   `ENABLE_COLOR_ADJUST` in `android.onyx.ViewUpdateHelper` (framework.jar) and change it in `Epd.java`.

To test the call by hand, with the PDF open: `adb shell service call SurfaceFlinger 1048721 i32 1`, then turn a page
(use `0` to make it pale again).

A firmware update does not normally remove installed apps, but this has not been tested.

## Known limits

- **No strength control.** The fix restores the normal level; pale originals (pastel diagrams) stay fairly pale.
  EInkWise saturation made no visible difference with the fix on, and the hidden saturation factor (1048712) gave
  inconsistent results.
- **Stronger colour is possible only through adb, and is lost on reboot.** Compositor saturation applies to the whole
  system and is capped at 2.0: `adb shell service call SurfaceFlinger 1022 f 2.0` (`1.0` restores it). A colour matrix
  (code 1015) went further: 4x gave very strong colours but some text was harder to read, and 5x turned the screen green.
- Two early observations are unexplained: one direct call appeared to do nothing, and a page screenshot looked pale in
  Gallery too. Later tests with the order hidden matched the cause above.

## How it was verified

The state was hidden from the observer, who reported strong or pale:

- Direct call by adb, on/on/off/on: 4 of 4 correct.
- The installed app, on/off/on/off, one state at a time, with the calls confirmed in the log: 4 of 4 correct. (An earlier
  run did not match; the service kept running while switched off, which was then fixed.)
- After a reboot with the settings of step 3: good colour. Without them: pale.
- Version 1.2, without the extra refresh: good colour on opening and on page turns, two PDFs.
