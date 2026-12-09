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
* Android Auto support, with these additions in this fork:
  * Open Fermata’s own player in fullscreen at the size Android Auto provides. Use the car keyboard for text entry while the phone display can sleep.
  * Mirror the phone in the regular app area or use the restored **FS Fermata Mirror** for fullscreen mirroring.
  * Run compatible Android apps on a separate **Fermata Desktop** sized to the available car display. Desktop requires Shizuku and can recover its display after interruptions such as the reversing camera.
  * Choose an app at startup or set a shared default app for Mirror and Desktop. Optionally dim the phone display during either session.
  * Group fullscreen navigation controls under a single button. With Xposed on supported Android Auto versions, you can also collapse and restore the sidebar, start with it collapsed, and adjust the fullscreen corner radius.
* Support for Android TV
* Show favorites and playlists on Android TV home screen
* Pluggable media engines: MediaPlayer, ExoPlayer and VLC
* Video player with support for subtitles and audio streams (VLC Engine only)

## Android Auto in this fork

### Before installing: will Android Auto list this APK?

Check **Android Auto → Customize launcher** on the phone for the entry you want to use. Installing the APK is enough to open Fermata on the phone. The car launcher makes its own eligibility decision. Seeing the media entry alone does not establish that Desktop or the fullscreen entries are available. Google documents a trusted-source requirement for real vehicles and explicitly excludes Android for Cars App Library apps from the developer-mode “unknown sources” exception. [Android Auto testing requirements](https://developer.android.com/training/cars/testing#unknown-sources)

A community analysis of **Android Auto 17.7** explains why only **Fermata Media Service** may appear. AA checks that entry as a media service and checks Fermata Auto and Fermata Mirror separately as projection apps. On that version, enabling “Unknown sources” can admit the media service while leaving the projection entries hidden. The same analysis found that a developer head unit can give different launcher results from a production head unit. Verify the entries on the vehicle you intend to use. [Fermata discussion #847](https://github.com/AndreyPavlenko/Fermata/discussions/847)

**Vehicle report · Pixel 7 Pro, Android 17, Android Auto 18.3, BetterKnownInstalled.** After a Fermata update, the maintainer has repeatedly seen only **Fermata Media Service** in the car launcher before rebooting the phone. After the reboot, the usual Fermata entries appeared and the Media Service icon disappeared. If you see only the media icon on this setup, reboot the phone and check the car launcher again. Upstream disabled **FS Mirror** in 2.0.2 because it conflicted with MediaService starting with AA 17.3. This fork re-enables FS Mirror. [Upstream 2.0.2 release notes](https://github.com/AndreyPavlenko/Fermata/releases/tag/2.0.2)

**Choose a method for your phone, Android version and Android Auto version.** The maintenance target for this fork is the maintainer’s rooted Pixel 7 Pro and head unit. Making the fork visible on other configurations is the responsibility of the person installing it. The following compatibility information comes from the respective projects unless marked as a vehicle report.

| Project | Requirements and limits |
| --- | --- |
| AAAD | Root-free catalog installer. Check which Fermata build the catalog offers before assuming it includes this fork. AAAD versions before 2.0 are incompatible with Android 14 and later. Its maintainers describe Android 14+ support in AAAD 2.x as uncertain. [AAAD compatibility notes](https://github.com/shmykelsa/AAAD#readme) |
| AA Mods | The project lists sideloaded car apps as a feature and specifies **Android Auto 17.6**, a rooted phone and Vector. 17.6 refers to Android Auto, independently of the phone’s Android version. [AA Mods requirements](https://github.com/ImNoammm/aa-mods#getting-it) |
| AA Next | Successor to AA Mods for newer AA builds. Requires root and LSPosed or Vector. The project lists AA **18.3.164844**, and the maintainer tested AA **18.3** successfully on the Pixel 7 Pro. Disable the older AA Mods module when switching. Settings are separate and hook compatibility depends on the AA build. [AA Next requirements](https://github.com/rushiranpise/aa-next#getting-it) · [Changelog](https://github.com/rushiranpise/aa-next/blob/main/CHANGELOG.md) |
| BetterKnownInstalled | Boot-time installation metadata module for rooted devices using Magisk, KernelSU or APatch. **On the maintainer’s Pixel, reboot after each Fermata update** for reliable launcher discovery. [BetterKnownInstalled](https://github.com/Pixel-Props/BetterKnownInstalled#readme) |
| KingInstaller | Its releases describe classic system-installer, Shizuku and root options. Which works depends on the device firmware. One community report describes Fermata 2.0.2 on a Galaxy S26 with AA 18.0. That report covers that combination only. [KingInstaller releases](https://github.com/fcaronte/KingInstaller/releases) · [Fermata vehicle reports](https://github.com/AndreyPavlenko/Fermata/discussions/847) |
| UnknownAuto | Offline APK installer using Shizuku and Android’s package installer. Android 11+ supports on-device setup through wireless debugging without root or a PC. On the maintainer’s Pixel 7 Pro (Android 17, AA 18.3), App info showed Google Play Store as the installation source and Fermata appeared in AA. Other launcher modifications were not ruled out in that test. [UnknownAuto requirements and compatibility notes](https://github.com/GitMag/UnknownAuto#readme) |
| XLauncher Unlocked | An older root/Xposed option whose release notes name Fermata. Compatibility with current AA versions is unverified here. This is separate from the Xposed module bundled with Fermata for fullscreen layout. [XLauncher Unlocked releases](https://github.com/Rikj000/Android-Auto-XLauncher-Unlocked/releases) |

**Related project for projecting individual apps.** AA Anything is a proprietary tool for Android 15 and later. Its author describes patching and signing selected apps on the phone without root or a PC, and lists VLC and Firefox as examples. Compatibility with this fork’s Android Auto launcher entries is unverified. [AA Anything](https://github.com/kododake/AAAnything#readme)

**Why a “Play Store” checkbox may be insufficient:** Android tracks the installer of record and the package that requested installation separately. KingInstaller labels these fields **Installed by** and **Requested by**. A Shizuku-backed install can show Google Play Store for the first field and Android Shell (`com.android.shell`) for the second. Modern AA versions can still omit that installation. The wording visible in phone settings varies by firmware. [Android install-source API](https://developer.android.com/reference/android/content/pm/InstallSourceInfo) · [KingInstaller’s compatibility notes](https://github.com/fcaronte/KingInstaller/releases)

**Distribution:** This fork distributes its APK on GitHub. The earlier Play internal-test approach (up to 100 testers) is unavailable for this fork. The maintainer does not offer tester slots, arrange publication through another account, or plan a Play-specific build of the Shizuku and Xposed features. Google still offers internal testing and describes its review conditions separately. [Play Console internal testing](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)

Reports of other working methods are welcome. Include the phone model, Android and AA versions, fork release, root status, installer version, and which entries actually appeared on the head unit. [Report a configuration](https://github.com/dreimer1986/Fermata/issues)

### Which mode should I open?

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

**Steering-wheel controls.** In the maintainer’s Smart #1 with a Pixel 7 Pro (Android 17, Android Auto 18.3), the steering-wheel controls worked in all six modes: Fermata, Mirror and Desktop, each in its regular and fullscreen view. For example, pressing the next-track button advanced to the next YouTube video even with looping enabled. The role of Fermata Media Service in handling that input on this setup is unknown. [Maintainer’s vehicle report](https://github.com/AndreyPavlenko/Fermata/issues/854#issuecomment-7438348211)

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

On the first launch of the Android Auto build on the phone, Fermata checks whether it can reach Shizuku, whether access is granted, and whether the AA host confirms its fullscreen hook. It shows a one-time notice if a feature is unavailable or unconfirmed. A stopped AA host cannot answer the check. You can dismiss the notice and use the player. Desktop shows setup guidance if Shizuku is unavailable. The fullscreen sidebar button appears once the host confirms support.

* **Shizuku** gives the Desktop service the privileges to create and resize the virtual display, launch apps on it and send touch input to that display. Shizuku can run with shell privileges through ADB or with root. If you start it through ADB, start it again after rebooting the phone.
* **Xposed** lets Fermata change the layout drawn by Android Auto. On the tested rooted Pixel, LSPosed loads the Fermata module into Android Auto. In any of the three fullscreen entries, the sidebar button can then collapse and restore the AA navigation bar. The fullscreen corner-radius slider scales the radius AA chooses for each app window. Use 0% for square corners, 50% for half the original radius or 100% for the AA default. Existing square-corner settings migrate to 0%. The hook also halves the opacity of the circular backgrounds behind Fermata's navigation buttons. The bundled AA version codes are `177663684`, `182664604`, `183164844`, `183164954` and `183165004`. The regular and split-screen layouts keep the standard AA bar.
* **Both together** give you the independent Desktop plus the sidebar and corner controls. Shizuku alone gives Desktop the full area AA normally allocates. Xposed alone enables the layout controls in Fermata FS and FS Fermata Mirror. Normal media playback and Fermata's own interface work independently of both.
* **Phone mirroring** uses Android's MediaProjection screen capture. For input into other apps, Fermata can use its accessibility service or forward events through Xposed when enabled for the target app. Capturing the phone screen itself requires neither Shizuku nor Xposed.

#### Updating the AA layout profiles

Fermata includes profiles for the AA builds listed above. When AA updates, Fermata first looks for that exact build, then checks whether an existing profile still matches the layout classes, window types and method signatures. If those checks fail, the fullscreen screens keep AA’s normal layout and the sidebar button stays hidden.

With **Check for updates on startup** enabled, opening Fermata on the phone checks for a missing or newer **Fermata AA Layout Profiles** package at most once per day. Fermata downloads it, checks the package name, version and signing certificate, then opens Android’s installer. Confirm the installation on the phone. Android may ask you to allow Fermata to install apps. Restart Android Auto after installation so its projection process reads the new profile. The profile package contains symbol mappings, needs no Xposed scope of its own and can be updated independently of the player. An offline phone continues to use its installed or bundled profiles.

For maintainers, add the verified names in `layout-profiles/src/main/assets/aa-layout/v1/<AA version code>.properties` and increment `layout-profiles/version.txt`. Build with `./gradlew :layout-profiles:assembleRelease` using the player’s signing key and package suffix. Publish the APK as `fermata-layout-profiles.apk` on a GitHub release tagged `layout-profiles-<version>` before publishing the new version file on `master`. The phone checks the repository configured by `AA_PROFILE_REPOSITORY`. Leave this property unset in builds that do not distribute signed profiles. A change to AA’s layout behavior or to the hook signatures can still require a Fermata code update.

The profile for AA `183165004` lists the layout and button class names, methods, fields, window roles and resource names supported by this player. Store their exact names in UTF-8. Older profiles use the original defaults for omitted optional entries. This build requires player fork release 4 or newer to read the renamed corner-radius method. Changes to parameter types or layout behavior may still require player code changes.

**Whole-phone screen capture over ADB.** For **Fermata Mirror** and **FS Fermata Mirror**, connect the phone to a computer authorized for USB debugging. With this fork’s APK installed, run the following command on the computer to allow screen projection for Fermata.

```sh
adb shell appops set me.aap.fermata.auto.dear.google.why PROJECT_MEDIA allow
```

Open either Mirror entry. If Android asks what to share, select **Entire screen** to keep mirroring when you switch apps. Desktop draws on a separate virtual display and works independently of this permission.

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

The release lint checks cover both the Android Auto and mobile app variants. The current Auto release check reports **0 errors and 241 warnings**. Mobile release reports **0 errors and 221 warnings**. The source documents targeted exceptions for features such as privileged virtual-display flags and legacy receiver registration. Lint checks the code and resources; display layout and touch still need testing on a head unit.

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
