# Scroll Helper

An iOS-style scrollbar for Android: drag it to fly through long lists, and tap the status bar to jump back to the top. It works on Android 10 or newer, takes about 160 KB and has no third-party libraries.

<img src="assets/demo.gif" alt="Scroll Helper demo: the settings screen and the scrollbar moving through a list" width="280">

- **Works where Android hides the bar.** It shows up in X (Twitter) and other Jetpack Compose feeds.
- **Drag to scrub.** Hold the bar until it expands, then move it up or down.
- **Tap for the top.** One tap on the center of the status bar asks the list to go to its first rows (no swipe injection), so it does not trigger pull-to-refresh; swiping down still opens notifications.
- **Stays out of the way.** It skips browsers and apps that already draw a scrollbar, and a **Choose apps** list lets you decide where it appears.
- **Light on battery.** It works only while something is scrolling, with no polling.

## Install

> [!WARNING]
> Scroll Helper needs Android's accessibility service and permission to draw over other apps. Some banking apps complain about accessibility services installed outside the Play Store. Scroll Helper pauses inside the banking apps it knows, and the ADB install below is meant to avoid the complaint.

1. Download `scroll-helper.apk` from the [latest release](https://github.com/pedrosatin/android-ios-scroll/releases/latest), or add `https://github.com/pedrosatin/android-ios-scroll` to Obtainium.
2. Open **Scroll Helper** and grant **Display over other apps**.
3. On Android 13 or newer, tap **Allow restricted settings**, open the `⋮` menu at the top right of the App Info screen, and select **Allow restricted settings**.
4. Tap **Accessibility service** and enable **Scroll Helper**.

<details>
<summary>Install with ADB, recommended if you use banking apps</summary>

Installing with `-i com.android.vending` sets Google Play Store as the installer source so banking apps do not flag the accessibility service as sideloaded:

```bash
curl -sL https://github.com/pedrosatin/android-ios-scroll/releases/latest/download/scroll-helper.apk -o scroll-helper.apk && \
adb install -r -g -i com.android.vending scroll-helper.apk && \
adb shell appops set dev.satin.scrollhelper SYSTEM_ALERT_WINDOW allow && \
EXISTING_A11Y=$(adb shell settings get secure enabled_accessibility_services | tr -d '\r') && \
if [ "$EXISTING_A11Y" = "null" ] || [ -z "$EXISTING_A11Y" ]; then \
  adb shell settings put secure enabled_accessibility_services "dev.satin.scrollhelper/dev.satin.scrollhelper.ScrollAccessibilityService"; \
else \
  adb shell settings put secure enabled_accessibility_services "${EXISTING_A11Y}:dev.satin.scrollhelper/dev.satin.scrollhelper.ScrollAccessibilityService"; \
fi && \
adb shell settings put secure accessibility_enabled 1
```

</details>

Tested at 120 Hz on a Galaxy S25 with Android 17 and One UI 9. It uses standard Android APIs, so other brands should work too.

<details>
<summary>Themes and per-app settings</summary>

- The theme can be Auto, Dark or Light.
- A one-tap switch turns the scrollbar on or off in the app you used last.
- **Choose apps** lists your apps with icons and search.
- The scrollbar pauses inside known banking apps unless you turn that option off.
- Holding the bar expands it, with haptic feedback.

</details>

<details>
<summary>How the scrollbar follows Jetpack Compose feeds</summary>

Jetpack Compose lazy lists (such as the X/Twitter timeline) emit `TYPE_VIEW_SCROLLED` with `fromIndex = -1`, `itemCount = -1`, and a synthetic `maxScrollY` fixed at `scrollY + 100`. Dividing `scrollY / maxScrollY` pins standard scrollbar overlays at 99%.

[`ScrollAccessibilityService.java`](src/dev/satin/scrollhelper/ScrollAccessibilityService.java) detects that constant `50..250 px` gap. Compose derives `scrollY` from the first visible item, so it jumps by hundreds of pixels for a single event whenever an item leaves the screen. The service advances by the median of the last three deltas, which drops those spikes, and drifts back toward the reported value only in the direction of motion. The unknown feed length is mapped with `pos / (pos + 10 screens)`: the thumb moves about a tenth of the track per screen at the top and slows gradually deeper in the feed. The mapping depends only on the position, so the thumb never jumps.

Accessibility scroll events arrive about every 100 ms. The thumb is drawn 120 ms behind real time and interpolated between the two surrounding events inside `Choreographer.FrameCallback`, so it moves on every frame at 120 Hz without overshooting. Because that interpolation is linear between events, its velocity steps at each event; a centred Gaussian average over ±64 ms of the trajectory (already known thanks to the render delay) smooths those steps at the end of a fling. A lone scroll event (an app re-measuring after loading content) does not show the bar; a real scroll sends a second event within 250 ms. Thickness (4 dp), color (36% white or black), and fade (250 ms linear, after the bar has been still for 1 s) follow the native Android scrollbar. Only a small window around the thumb accepts touches, so taps next to it still reach the app. Dragging the thumb maps its travel to pages of the list (at most 15 across the whole track in infinite feeds) and sends them as `ACTION_SCROLL_FORWARD`/`ACTION_SCROLL_BACKWARD`, one at a time once the previous page stops moving. An injected gesture would cancel the finger holding the thumb. Pages that have not been sent when the finger lifts are dropped, so the list stops with the finger.

</details>

<details>
<summary>Battery and performance details</summary>

The service only does work when something scrolls or the thumb is being dragged. The frame loop stops as soon as the thumb settles and fades out; there is no polling, no logging, and no work while the screen is idle. Display metrics, theme, and the per-app exclusion list are cached and refreshed only when preferences or the device configuration change, so the per-event and per-frame paths avoid re-querying resources and preferences.

</details>

<details>
<summary>Build from source</summary>

```bash
./build.sh
```

If you keep a local `res/raw/sensitive_packages_local.txt` list of extra packages to pause in, `./build.sh` refuses to build so the list is not accidentally bundled into `scroll-helper.apk`. Pass `--personal` to build a separate personal APK (`scroll-helper-personal.apk`) instead:

```bash
./build.sh --personal
```

</details>

## License

Made by [@pedrosatin](https://github.com/pedrosatin). [MIT](LICENSE).
