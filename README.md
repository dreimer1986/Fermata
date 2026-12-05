## !!!Be aware of scam!!! The sites like https :// fermata-auto . com  are 100% scam. This app is free and opensource!


## Fermata Media Player
[![Download the latest APK](https://img.shields.io/github/v/release/dreimer1986/Fermata?label=Download%20APK&logo=github&style=for-the-badge)](https://github.com/dreimer1986/Fermata/releases/latest)

## About
Fermata Media Player is a free, open source audio, video and TV player with a simple and intuitive interface. It is focused on playing media files organized in folders and playlists.

Supported features:

* Play media files organized in folders
* IPTV addon with support for XMLTV EPG and Catchup
* Remembers the last played track and position for each folder
* Support for favorites and playlists
* Support for CUE and M3U playlists
* Support for bookmarks
* Audio effects: Equalizer, Bass/Volume Boost and Virtualizer
* Configure audio effects for individual tracks and folders
* Configure playback speed for individual tracks and folders
* Customizable titles and subtitles
* Support for Android Auto
* Support for Android TV
* Show favorites and playlists on Android TV home screen
* Pluggable media engines: MediaPlayer, ExoPlayer and VLC
* Video player with support for subtitles and audio streams (VLC Engine only)

## Android Auto in this fork

The launcher entries differ in what they draw and where they draw it. The table assumes Android Auto already lists Fermata on the head unit. [Download a fork release](https://github.com/dreimer1986/Fermata/releases/latest).

| Entry | What you see | Required for this mode |
| --- | --- | --- |
| Fermata Auto | Fermata's player, folders and add-ons in the regular AA app area. | Neither module |
| Fermata FS | Fermata draws its own interface at the size of the fullscreen AA surface. Text fields can use the AA keyboard. The phone display can sleep. | Neither module |
| Fermata Mirror | The phone screen, scaled to fit the regular AA app area. | Android screen capture permission |
| FS Fermata Mirror | The same phone screen, scaled to fit the fullscreen AA surface. Text sharpness still depends on the phone image and scaling. | Android screen capture permission |
| Fermata Desktop | A separate Android display with its own app picker. Apps such as Home Assistant render at the dimensions AA supplies. Home returns to the picker. | Running Shizuku with access granted to Fermata |

### The same film in three modes

Upstream 2.0.2 offers phone mirroring in the regular AA pane. Its source includes the fullscreen mirror service, but disables the template declaration used to expose it. This fork restores that entry and adds two ways to draw directly at the car surface size: **Fermata FS** for the player itself, and **Fermata Desktop** for independently launched Android apps.

![The same 16:9 test film occupies part of a split pane in Mirror, a larger rectangle in FS Mirror, and almost the entire head unit in Desktop.](docs/images/mirror-modes.webp)

| Mode | When to choose it | Trade-off |
| --- | --- | --- |
| **Fermata Mirror** | Keep the current phone app and a second AA pane, such as navigation, visible together. | The smaller pane and the phone's aspect ratio both limit the picture. The phone display stays active. |
| **FS Fermata Mirror** | Continue the same phone session on a larger surface. Android screen capture works without Shizuku. | The head unit still receives the whole phone image, including any black bars around the video. |
| **Fermata Desktop** | Give an app a separate Android display at the size reported by AA. A 16:9 video can fill the available 16:9 area. | Requires Shizuku and an app that supports launching on a secondary display. The app opens on the desktop as a separate task. |

The emulator phone was **3120 × 1440** in landscape. A 16:9 video fits into **2560 × 1440** on that phone. Fitting the entire phone into a **1919 × 1080** car surface produces a video about **1575 × 886**. Desktop gives the player **1919 × 1080** to lay out the video and its text directly. A lower-resolution source video still has its original level of detail.

![Two equal-sized crops of the small player text, enlarged two times with nearest-neighbour scaling so the source pixels are visible.](docs/images/mirror-text-detail.png)

The figures use an original 1080p test clip with text drawn by the Android player used for this comparison. The phone-mirror images were captured using Android MediaProjection with the same virtual-display settings as Fermata. The desktop images came from this fork's Shizuku desktop service. The gray areas show space outside the app on a **1920 × 1080** head unit. The split pane is an illustrative **1152 × 1050**. The fullscreen sizes below were measured in the vehicle. The captures precede AA transport encoding, which can also affect sharpness.

### What Shizuku and Xposed enable

* **Shizuku** gives the Desktop service the privileges to create and resize the virtual display, launch apps on it and send touch input to that display. Shizuku can run with shell privileges through ADB or with root. If you start it through ADB, start it again after rebooting the phone.
* **Xposed** lets Fermata change the layout drawn by Android Auto. On the tested rooted Pixel, LSPosed loads the Fermata module into Android Auto. In any of the three fullscreen entries, the sidebar button can then collapse and restore the AA navigation bar. A separate setting makes the app corners square. The hook also halves the opacity of the circular backgrounds behind Fermata's navigation buttons. The supported AA version codes are `177663684`, `182664604` and `183164844`. The regular and split-screen layouts keep the standard AA bar.
* **Both together** give you the independent Desktop plus the sidebar and corner controls. Shizuku alone gives Desktop the full area AA normally allocates. Xposed alone enables the layout controls in Fermata FS and FS Fermata Mirror. Normal media playback and Fermata's own interface work independently of both.
* **Phone mirroring** uses Android's MediaProjection screen capture. For input into other apps, Fermata can use its accessibility service or forward events through Xposed when enabled for the target app. Capturing the phone screen itself requires neither Shizuku nor Xposed.

In fullscreen, tap **⋯** to show the available navigation buttons and tap it again to hide them. The menu works without Xposed and does not request a sidebar resize. Turn off **Group fullscreen controls under one menu button** in the Android Auto interface settings to keep the buttons visible.

**Start fullscreen with the Android Auto sidebar collapsed** sets the initial position for the three fullscreen entries. It defaults to off and uses the same optional Xposed hook as the sidebar button. A manual toggle takes priority during the session and for 90 seconds after leaving fullscreen, so returning from the reversing camera restores your choice. Entering a regular Fermata mode clears this temporary choice.

On the phone, open Fermata's Android Auto interface settings to choose **Start app for mirroring**. Both phone mirrors and Desktop open the app picker by default and share the same optional startup app. **Dim phone display to minimum while mirroring** applies to those same three entries. Grant Android's permission to modify system settings to use dimming. Fermata restores the previous brightness settings after the session.

When AA returns from a reversing camera or another temporary interruption, Desktop requests a fresh drawing surface if needed. While visible, it checks the virtual display and output every four seconds. A surface replacement can preserve the running app. If the virtual display itself has disappeared, Fermata creates another one and starts the desktop launcher. These recovery cases were exercised in the Android emulator.

### How much fullscreen space is available?

These are desktop surface sizes measured on a Pixel 7 Pro connected to a 1920 × 1080 head unit. Other displays and AA layouts can supply different dimensions.

| Desktop configuration | Measured size |
| --- | --- |
| AA sidebar visible | 1785 × 1050 px |
| Sidebar collapsed, with AA's previous padding | 1904 × 1050 px |
| Sidebar collapsed, with padding removed | **1919 × 1080 px** |

![Desktop with the AA sidebar open and collapsed. The gray region at the left of the first frame shows the space reserved by AA.](docs/images/desktop-sidebar.webp)

Both panels use the same head-unit scale. With the sidebar open, AA reserves a strip on the left and padding on three sides. Collapsing it through the Fermata Xposed module returns that space to the app. Shizuku then resizes the running desktop to the new bounds.

Removing the padding recovered 15 columns and 30 rows compared with the earlier collapsed layout. The remaining column belongs to AA's sidebar window. On the tested AA layouts the window validator requires a positive size, so Fermata leaves that window one physical pixel wide (one pixel high for a bottom bar). An experiment that closed the window entirely caused repeated redraws and the sidebar reappeared in the vehicle. The one-pixel window keeps the sidebar toggle reversible.

### Android Lint

The release lint checks cover both the Android Auto and mobile app variants. The current Auto release check reports **0 errors and 242 warnings**. Mobile release reports **0 errors and 221 warnings**. The source documents targeted exceptions for features such as privileged virtual-display flags and legacy receiver registration. Lint checks the code and resources; display layout and touch still need testing on a head unit.

## Building the project
* Download and install the latest Android SDK or Android Studio from https://developer.android.com/studio/
* Set the environment variable ANDROID_SDK_ROOT pointing to the SDK directory
```bash
export ANDROID_SDK_ROOT=<path to android SDK>
```

### Clone the repository
```bash
git clone --recurse-submodules https://github.com/AndreyPavlenko/Fermata.git
cd Fermata
```

### Build AAB
```bash
./gradlew bundleAutoRelease -PAPP_ID_SFX=.type.your.pkg.sfx.here
find $PWD -name *.aab
```

### Build APK
```bash
./gradlew bundleAutoRelease -PAPP_ID_SFX=.type.your.pkg.sfx.here
find $PWD -name *.apk
```

### Building in docker
```bash
docker run -ti --name Fermata andreypavlenko/fermata
```
Enter the requested key alias and password, when prompted.
Build the required package using the above commands.
To copy the built package to the host machine, open a new terminal and run:
```bash
docker cp Fermata:/home/mobiledevops/Fermata/fermata/build/outputs/bundle/autoRelease/ .
```


## Donation
If you like the application, please consider making a donation:

[PayPal](https://www.paypal.com/donate/?hosted_button_id=NP5Q3YDSCJ98N)

[CloudTips](https://pay.cloudtips.ru/p/a03a73da)

[Yandex Money](https://money.yandex.ru/to/410014661137336)
