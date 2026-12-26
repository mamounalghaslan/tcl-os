# A custom home screen for a TCL Google TV, without root

This replaces the Google TV home screen with a small launcher of your own (logo, date, clock and three apps) and turns off the preinstalled extras. Everything is done over Wi-Fi with ADB, and one script undoes it.

![Dots gathering into the logo, the date and the clock](docs/images/intro.gif)

*Rendered on a computer from the launcher's own animation code. Below is a capture from the TV.*

![The home screen on the TV](docs/images/final-on-tv.png)

- **Launcher:** plain Java, about 700 lines, with no libraries, no permissions and no Gradle.
- **Debloating:** 25 packages, disabled in four batches. Nothing is uninstalled.
- **Undo:** restores the stock home screen and every package the scripts turned off.

## Before you start

**Tested on one TV:** a TCL that reports itself as `Smart TV Pro` (`G03_4K_GB` / `BeyondTV4`), Android 11, firmware `V8-R51MT05-LF1V652`. To check yours:

```bash
adb shell getprop ro.software.version_id
```

The launcher should run on other Android 11+ TVs. **The package list is a different matter:** on another model or firmware, turning off the wrong package can break inputs, the remote or startup. The scripts stop if the firmware doesn't match.

**What this can't do:** change the TCL logo shown at power-on. It sits on a verified, read-only partition behind a locked bootloader.

You need:

- `adb`, a JDK (17 or newer) and `zip`
- Android SDK build-tools and one platform
- JetBrains Mono, or any font you like

On Arch, `jdk21-openjdk` is in the official repos. The rest is in the AUR: `android-sdk-cmdline-tools-latest`, `android-sdk-platform-tools`, `android-sdk-build-tools` and `android-platform`.

## Steps

On the TV, open Settings, find the build number on the About page and press OK on it seven times. Then turn on **USB debugging** in Developer options. This firmware then accepts ADB over Wi-Fi on port 5555.

```bash
export TV_HOST=192.168.1.50        # your TV's address

scripts/backup.sh                  # save the current state; approve the prompt on the TV
launcher/build.sh                  # build and sign the launcher
scripts/install.sh                 # install it next to the stock home screen, and open it
```

Try it with the remote. The Home button still opens Google TV at this point. When you're happy with it:

```bash
scripts/turn-off.sh 1              # tracking and promos
scripts/turn-off.sh 2              # TCL content and extras
scripts/turn-off.sh 3              # Prime Video and the partner app installer
scripts/turn-off.sh 4              # make the launcher Home, then turn off the stock one
```

Read [`apps-off.txt`](scripts/apps-off.txt) first and remove anything you use. It includes the USB media player and the screen reader. Check your apps, Settings and inputs after each batch, and restart the TV at the end.

Turn USB debugging off when you're done. To go back, turn it on again and run:

```bash
scripts/undo.sh
```

## Make it yours

| To change | Edit |
|---|---|
| Apps | `NAMES` and `PACKAGES` in [`MainActivity.java`](launcher/src/tv/mg/home/MainActivity.java), and `<queries>` in [`AndroidManifest.xml`](launcher/AndroidManifest.xml) |
| Logo | `LOGO` in [`Glyphs.java`](launcher/src/tv/mg/home/Glyphs.java), a list of rectangles 16 units tall; `test/logo.svg` to match; and `res/drawable/banner.xml` |
| Colors | the constants at the top of [`HomeView.java`](launcher/src/tv/mg/home/HomeView.java) |
| Intro timing | `GATHER`, `TILES_IN` and `END` in `HomeView.java`, `TRAVEL` and `SPREAD` in [`Dots.java`](launcher/src/tv/mg/home/Dots.java) |

Keep the `launcher/signing.jks` that your first build creates. Android refuses to update the launcher if it's signed with a different key.

## How it works

### Taking over Home without root

Any Android app can declare the `HOME` category, but the stock launcher declares it with a higher priority and keeps winning. So the stock one has to be disabled for the current user:

```bash
adb shell cmd package set-home-activity tv.mg.home/.MainActivity
adb shell pm disable-user --user 0 com.google.android.tungsten.setupwraith
adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
```

`setupwraith` is Google's setup wizard. It also declares `HOME`, and takes over as soon as `launcherx` is gone, so both have to go. `turn-off.sh 4` then checks what Home resolves to, and rolls back if it isn't the launcher.

> **On Wi-Fi?** Some owners lost their saved network when `setupwraith` was disabled, because the wizard had created it. If you joined Wi-Fi during first setup, forget the network and join it again from Settings before batch 4.

### Drawing 2,400 dots on a TV processor

The logo, date and clock are sampled into cells, and each cell becomes a dot with a random start and a curved path. A dot begins as a small circle and squares up as it lands, so the finished dots tile the shape exactly.

The first version called `drawRoundRect` once per dot, and about 46% of frames missed their deadline. The GPU was mostly idle; the cost was recording thousands of draw calls. [`DotPainter`](launcher/src/tv/mg/home/DotPainter.java) now sends each shape as one `drawVertices` call: two triangles per dot, all sharing one small texture of a circle. The circle turns into a square by moving the texture coordinates toward its solid middle, so there's no extra geometry.

| Intro on the TV | One call per dot | One call per shape |
|---|---|---|
| Late frames | about 46% | 0 to 1% |
| 95th percentile frame time | 36 ms | 9 ms |

*Measured with `dumpsys gfxinfo`. The second column is the current, shorter intro.*

### A moving background that stays cheap

About 110 faint stars drift behind everything. In the first version they shared a view with the clock and tiles, so every star movement redrew the lot, and an idle home screen used 48% of a core.

Now the stars have [their own view](launcher/src/tv/mg/home/SkyView.java) at 20 frames a second. The view in front switches to a hardware layer whenever nothing in it is moving, so it's composited as a finished picture. Idle use dropped to 12% of one core, on a processor with four. The stars stop while another app is open.

### Waking up without a flash

On waking, Android resumes the launcher and draws it, and only then broadcasts `SCREEN_ON`. Starting the intro on that broadcast showed the finished screen for a moment first.

The launcher now clears itself as the TV goes to sleep, so the first frame after waking is empty. [`WakeGate`](launcher/src/tv/mg/home/WakeGate.java) decides what happens next: play the intro, show the finished screen (if the TV woke into another app), or wait. If the broadcast never comes, a timeout makes sure the screen isn't left dark.

Android may also close a launcher to save memory. To avoid replaying the intro each time, the launcher compares `Settings.Global.BOOT_COUNT` with the last value it saw.

### Why there's no exit animation

I tried playing the intro backwards on power-off. This is one power press on this TV:

| Time | Event |
|---|---|
| 0 ms | Power key arrives |
| 25 ms | TCL's window manager injects its own key, code 4000 |
| 230 ms | The system starts going to sleep |
| 850 ms | The launcher's surface is destroyed |
| 1,100 ms | Backlight off |
| 1,300 ms | `SCREEN_OFF` is sent to apps |

`SCREEN_OFF` is far too late. Triggering on key 4000, or on being paused while the system is no longer interactive, looked possible on paper, but nothing showed on the TV and I dropped it.

## Tests

Neither needs a TV:

```bash
launcher/test/run.sh               # shapes, dots, navigation and standby logic
scripts/test.sh                    # the scripts, against a pretend adb
```

The scripts here are a tidied version of the ones used on the real TV. The current `backup.sh`, `turn-off.sh` and `undo.sh` have only been run against the pretend one.

## Credits

- [CleanYourTV](https://cleanyourtv.wiki/tv/tcl/) and [its repo](https://github.com/Gathin23/cleanyourtv), for package lists tested on this same firmware.
- Built with [Claude Code](https://claude.com/claude-code).

This project isn't affiliated with TCL, Google, or the apps it opens. The code is under the [MIT license](LICENSE).
