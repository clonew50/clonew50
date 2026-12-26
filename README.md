<h1 align="center">
	<img src="fastlane/metadata/android/en-US/images/icon.png" width="25%" /> <br>
	clonew50
</h1>

> **Fork notice.** This is a personal build of [deniscerri/ytdlnis](https://github.com/deniscerri/ytdlnis),
> rebranded *clonew50* (`com.clonew50.ytdl`) with its own set of features, fixes and docs. All credit for
> the original app goes to Denis Cerri. See [IMPROVEMENTS.md](IMPROVEMENTS.md) for the complete list of
> changes over upstream.

<div align="center">
	English
	&nbsp;&nbsp;| &nbsp;&nbsp;
	<a href="https://github.com/deniscerri/ytdlnis/blob/main/docs/README-sq.md">Shqip</a>
	&nbsp;&nbsp;| &nbsp;&nbsp;
	<a href="https://github.com/deniscerri/ytdlnis/blob/main/docs/README-az.md">Azərbaycanca</a>
	&nbsp;&nbsp;| &nbsp;&nbsp;
	<a href="https://github.com/deniscerri/ytdlnis/blob/main/docs/README-tr.md">Türkçe</a>
	&nbsp;&nbsp;| &nbsp;&nbsp;
	<a href="https://github.com/deniscerri/ytdlnis/blob/main/docs/README-id.md">Indonesia</a>
	&nbsp;&nbsp;| &nbsp;&nbsp;
	<a href="https://github.com/deniscerri/ytdlnis/blob/main/docs/README-pt.md">Português</a>
	&nbsp;&nbsp;| &nbsp;&nbsp;
	<a href="https://github.com/deniscerri/ytdlnis/blob/main/docs/README-es.md">Español</a>
	&nbsp;&nbsp;| &nbsp;&nbsp;
	<a href="https://github.com/deniscerri/ytdlnis/blob/main/docs/README-ja.md">Japanese</a>
	&nbsp;&nbsp;| &nbsp;&nbsp;
	<a href="https://github.com/deniscerri/ytdlnis/blob/main/docs/README-zh_CN.md">简体中文</a>
	&nbsp;&nbsp;| &nbsp;&nbsp;
	<a href="https://github.com/deniscerri/ytdlnis/blob/main/docs/README-ro.md">Română</a>
	&nbsp;&nbsp;| &nbsp;&nbsp;
	<a href="https://github.com/deniscerri/ytdlnis/blob/main/docs/README-ar.md">العربية</a>
	&nbsp;&nbsp;| &nbsp;&nbsp;
	<a href="https://github.com/deniscerri/ytdlnis/blob/main/docs/README-ru.md">Русский</a>
</div>

<h3 align="center">
	YTDLnis is a free and open source video/audio downloader using yt-dlp for Android 7.0 and above.
</h3>
<h4 align="center">
	Created by Denis Çerri
</h4>

<div align="center">

[![GitHub Releases](https://custom-icon-badges.herokuapp.com/badge/Download-blue?style=for-the-badge&logo=download&logoColor=white)](https://github.com/deniscerri/ytdlnis/releases/latest)
[![F-Droid](https://custom-icon-badges.herokuapp.com/badge/FDroid-violet?style=for-the-badge&logo=download&logoColor=white)](https://f-droid.org/en/packages/com.deniscerri.ytdl)
[![IzzyOnDroid repository](https://custom-icon-badges.herokuapp.com/badge/IzzyOnDroid%20Repo-red?style=for-the-badge&logo=download&logoColor=white)](https://apt.izzysoft.de/packages/com.deniscerri.ytdl)
[![Uptodown](https://custom-icon-badges.herokuapp.com/badge/UpToDown-green?style=for-the-badge&logo=download&logoColor=white)](https://ytdlnis.en.uptodown.com/android/download)

![CI](https://github.com/deniscerri/ytdlnis/actions/workflows/android.yml/badge.svg?branch=main&event=pull)
[![Preview release](https://img.shields.io/github/release/deniscerri/ytdlnis.svg?maxAge=3600&include_prereleases&label=preview)](https://github.com/deniscerri/ytdlnis/releases) 
[![Downloads](https://img.shields.io/github/downloads/deniscerri/ytdlnis/total?style=flat-square)](https://github.com/deniscerri/ytdlnis/releases) 
[![Translation status](https://hosted.weblate.org/widgets/ytdlnis/-/svg-badge.svg)](https://hosted.weblate.org/engage/ytdlnis/?utm_source=widget) 
[![community](https://img.shields.io/badge/Discord-YTDLnis-blueviolet?style=flat-square&logo=discord)](https://discord.gg/WW3KYWxAPm) 
[![community](https://img.shields.io/badge/Telegram-YTDLnis-blue?style=flat-square&logo=telegram)](https://t.me/ytdlnis)
[![community](https://img.shields.io/badge/Telegram-Updates-red?style=flat-square&logo=telegram)](https://t.me/ytdlnis_updates)
[![website](https://img.shields.io/badge/Website-orange?style=flat-square&logo=youtube)](https://ytdlnis.org)
![GitHub Sponsor](https://img.shields.io/github/sponsors/deniscerri?label=Sponsor&logo=GitHub)

### Only the links above are the only trusted sources of YTDLnis. Everything else is not related to me.

</div>

## ✨ Animations

clonew50 animates the whole interface: controls react to touch, screens build themselves
element by element, lists cascade and navigation slides. Every preview below is rendered from
the same timings that ship in the app — the renderer is
[`docs/animations/generate_previews.py`](docs/animations/generate_previews.py), the runtime code
is [`AnimationUtil.kt`](app/src/main/java/com/clonew50/ytdl/util/AnimationUtil.kt) and
[`res/anim`](app/src/main/res/anim).

<table>
<tr>
<td width="50%" align="center">
<img src="docs/animations/app-open-build-in.gif" width="240" alt="Element by element build-in"><br>
<b>1. App open — the UI builds itself</b><br>
<sub>Home, History, Queue, Active downloads and the Settings shell fade and rise in one after
another: 24 dp rise, 380 ms, 45 ms stagger, FastOutSlowIn.</sub>
</td>
<td width="50%" align="center">
<img src="docs/animations/press-feedback.gif" width="240" alt="Press feedback"><br>
<b>2. Press feedback on everything</b><br>
<sub>Every clickable view scales to 0.95 in 90 ms on touch and springs back in 160 ms.
Scroll containers, sliders, switches and players keep their own gestures.</sub>
</td>
</tr>
<tr>
<td align="center">
<img src="docs/animations/list-cascade.gif" width="240" alt="List cascade"><br>
<b>3. Lists cascade in</b><br>
<sub>Rows fall + fade 320 ms in order, 8% stagger capped at 360 ms, and the cascade
is played once when the first data arrives — later pages and scrolls never re-trigger it.</sub>
</td>
<td align="center">
<img src="docs/animations/fab-pop-in.gif" width="240" alt="FAB pop-in"><br>
<b>4. Floating buttons pop in</b><br>
<sub>The Home FABs scale from 0 with an overshoot in 380 ms at 180/260/340 ms offsets.</sub>
</td>
</tr>
<tr>
<td align="center">
<img src="docs/animations/navigation-transition.gif" width="240" alt="Navigation transition"><br>
<b>5. Navigation slides</b><br>
<sub>All 30 navigation actions: enter slides 6% from the right + fade (260 ms), exit fades
(180 ms), pop reverses it (240 ms).</sub>
</td>
<td align="center">
<img src="docs/animations/splash-exit.gif" width="240" alt="Splash exit"><br>
<b>6. Splash hands over to the app</b><br>
<sub>The launch icon scales to 2.0× and fades over 320 ms while the first screen builds
under it.</sub>
</td>
</tr>
</table>

### Where each animation is wired

| Piece | Entry point |
|---|---|
| Staggered build-in | `AnimationUtil.staggerChildrenIn(view)` in `onViewCreated` of Home, History, Queue, Active downloads and in `SettingsActivity`; each element gets its own animator, FABs are left to pop-in |
| Press feedback | `AnimationUtil.applyPressAnimations(...)` on the activity decor view, every fragment root and in all 26 list adapters |
| FAB pop-in | `AnimationUtil.popInWhenVisible(fab, delay)` for `copied_url_fab`, `download_all_fab`, `download_selected_fab` — pops when the FAB actually becomes visible |
| List cascade | `AnimationUtil.installListEntrance(recyclerView)` (one-shot sequential cascade on the main RecyclerViews) |
| Navigation | `app:enterAnim` / `exitAnim` / `popEnterAnim` / `popExitAnim` on every `<action>` in `nav_graph.xml` |
| Splash | `installSplashScreen().setOnExitAnimationListener` in `MainActivity.onCreate` |
| Bottom navigation | `AnimationUtil.animateIn(navigationBarView, 220L, 380L)` — slides up behind the splash so it arrives with the rest of the build-in |
| Empty state pop-in | `AnimationUtil.popInWhenVisible(noResults)` on the "no results" panel in History, Queue, Active, Cancelled, Errored, Saved and Scheduled — overshoot reveal instead of just appearing |

Want to tweak the feel? Every duration and offset is a constant in
[`AnimationUtil.kt`](app/src/main/java/com/clonew50/ytdl/util/AnimationUtil.kt) or a value in
[`res/anim`](app/src/main/res/anim); the previews can be regenerated with
`python3 docs/animations/generate_previews.py`.

## 🎬 Cut scenes

Every destructive or rewarding action plays a full-screen, non-touchable overlay scene that
grabs a live snapshot of the card and animates it away while the real action runs mid-scene:

- **Delete** (single, swipe or multi-select) → 8 classic snatch scenes (kraken, dire wolf, wraith
  vortex, UFO, spider, rex, tidal wave, mecha crane) + 12 anime snatch scenes (shadow dash, titan
  hand, spirit fox, mecha arm, energy dragon, shadow hands, rasengan vortex, kamui spiral, raikiri
  claw, chain yank, paper seal, wind tornado) + 8 giant whole-list anime scenes (meteor strike,
  demon mask roar, susanoo cleave, divine tornado, dragon breath, shadow legion, celestial seal,
  thunder judgment).
- **Cancel** (queued, running or selected) → 8 classic slice scenes (katana, dual blades, laser
  horizon, lightsaber, chainsaw, giant scissors, shuriken, battle axe) + 12 anime slice scenes
  (water wheel, thunder flash, crimson barrage, three-sword, ice shatter, getsuga wave, lightning
  lance, black-world slash, reaper scythe, air flick, flame arc, light spears).
- **Download started / scheduled** → 4 classic bursts + 10 anime power-up scenes (power aura,
  cherry-blossom storm, haki burst, chakra flare, summoning circle, spirit fireworks, speed star,
  thunder god, ember crown, spirit bolt).
- **Pause / resume / copy** → 2 classic + 5 anime stasis/awaken effects each and 3 classic + 5
  anime clone/copy scenes.

Scenes rotate through variants so consecutive actions never repeat, and live in
[`util/cutscene/`](app/src/main/java/com/clonew50/ytdl/util/cutscene/).

## 💡 Features

### ⬇️ Downloading
- Download audio, video or run custom yt-dlp commands on [1000+ websites](https://github.com/yt-dlp/yt-dlp/blob/master/supportedsites.md)
- Share a link to the app and download straight from the bottom card, no need to open the app
- Quick download mode to start instantly without waiting for data to load, plus an optional share menu entry that downloads right away
- Playlists and bulk downloads: edit every item separately or bulk edit type, format, path and filename template for all of them, sort by author, duration, title or date
- Feed a `.txt` file of links, playlists or search queries and the app processes them all
- Queue, schedule by date and time, and run multiple downloads at the same time, then search through what's queued
- Pause / resume, re-download failed or cancelled items with swipe gestures
- Observe sources: watch playlists and channels and automatically download new uploads, with optional sync
- Duplicate checking, failed data fetches are saved so you can retry them later
- Uploads to cloud providers (e.g. Nextcloud) when your download path is an external storage provider
- Android 16 live notifications for every running download
- Recently used download folders are remembered for quick access

### ✂️ Editing your files
- Cut videos by timestamps or chapters with unlimited cuts, and optionally merge the cuts into one file
- Crop videos right from the download card
- Split items into separate files by chapters
- Remove or mark SponsorBlock segments as chapters
- Embed subtitles, metadata, chapters and thumbnails
- Full metadata editor for audio and video: title, artist, album, album artist, track, disc, genre, composer and more, with autofill or the option to leave any tag out
- Replace clickbait YouTube titles with community titles from [DeArrow](https://dearrow.ajay.app)
- Burn subtitles into the video
- Search lyrics from lrc.red, YouTube Music, KuGou, LRCLIB, Musixmatch and NetEase as plain, line-by-line or word-by-word synced, preview and adjust their timing, then embed them or save them as `.lrc`
- Compatible mode to re-encode into widely supported formats
- Filename templates with live preview, or simple subfolders by playlist, website or download type

### 🧑‍💻 For power users
- Full terminal with bash, where yt-dlp, Python, pip, FFmpeg and the other bundled tools are ready to use
- Command templates with syntax highlighting that you can back up and share. `--exec` commands can call the bundled tools (ffmpeg, python...) by name
- Cookies support: log in through the built-in browser and download private or premium content
- Generate YouTube PO tokens automatically with the built-in BGUtils or NewPipe WebView providers
- Choose NewPipe or yt-dlp as the data fetching extractor
- Python with curl-cffi bundled, plus JS runtimes (QuickJS, Deno, NodeJS) for website challenges
- Custom yt-dlp sources and automatic yt-dlp updates
- Stable, beta and nightly app update channels, with optional background checks for app, package and yt-dlp updates
- Install app and package updates with the system installer, Shizuku or an installer app of your choice
- Intents for automation with apps like Tasker

### 🎨 App
- Material 3 Expressive design with Material You theming and a customizable bottom navigation
- Incognito mode so no history or logs are saved
- Download logs, search history and a detailed download history with different card layouts
- Drag to select multiple items in lists
- Open results in an external video player
- Backup and restore almost everything, right from the welcome screen too, where you can also pick the app language
- Files manager to clear caches and leftovers

## 🧩 Plugin Support

YTDLnis orchestrates plugins so users can freely upgrade and downgrade components such as:
- Python
- JS Runtimes (NodeJS, Deno)
- FFmpeg
- Aria2c

By default the app uses the newer of the bundled and downloaded version of each package.
You can install ytdlnis packages from this repository [ytdlnis-packages](https://github.com/deniscerri/ytdlnis-packages/) or through the updating section in the application.
<br>For more information refer to the repo's README.

## 📲 Screenshots

<div>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/05.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/06.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/07.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/08.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/09.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/10.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/11.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/12.png" width="30%" />
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/13.png" width="90%" />
</div>

## 💬 Contact

Join our [Discord](https://discord.gg/WW3KYWxAPm) or [Telegram channel](https://t.me/ytdlnis) for announcements, discussion and releases.

## 😇 Contributing

Please read the [contributing](CONTRIBUTING.MD) section if you would like to contribute.

## 📝 Help translate on Weblate
<a href="https://hosted.weblate.org/engage/ytdlnis/">
<img src="https://hosted.weblate.org/widgets/ytdlnis/-/strings/open-graph.png" alt="Translation status" />
</a>


<a href="https://hosted.weblate.org/engage/ytdlnis/">
<img src="https://hosted.weblate.org/widgets/ytdlnis/-/multi-auto.svg" alt="Translation status" />
</a>

## 🔑 Connect with third-party apps using the package name

The app's package name is "com.deniscerri.ytdl".

## 🔍 Verify application signature

The app should contain the signature below. The github workflow action uses it, and the releases are based on it to make it a reproducible build.
If the signature is different, your third party distributor has modified the application. Please use the app with the original signature.
```
Signer #1 certificate DN: CN=Denis Cerri, OU=Personal, O=Personal, L=Albania, ST=Albania, C=AL
Signer #1 certificate SHA-256 digest: 263645cb5272eb290759fe1f59149ae24df6ce171e9f6666eead981d3fc64c95
Signer #1 certificate SHA-1 digest: 2fec9c2fcef68d29a60857e185c795fec5f56fb6
Signer #1 certificate MD5 digest: 429d0c6315d2f99650f66cc44cf5a794
```


## 🤖 Connect with third-party apps using intents

You can use intents to push commands to the app to run downloads without user interaction.
Accepted variables:

<b>TYPE</b> -> it can be: audio,video,command <br/>
<b>BACKGROUND</b> -> it can be: true,false. If its true the app won't show the download card no matter what and run the download in the background <br/>

### An example of downloading an audio item in the background with Tasker
1. Create Send Intent task
2. Action: android.intent.action.SEND
3. Cat: Default
4. Mime Type: text/*
5. Extra: android.intent.extra.TEXT:url (instead of "url" write the URL of the video you want to download)
6. Extra: TYPE:audio
7. Extra: BACKGROUND:true

## 📄 License

[GNU GPL v3.0](https://github.com/deniscerri/ytdlnis/blob/main/LICENSE)

Except for the source code licensed under the GPLv3 license, all other parties are prohibited from using the "YTDLnis" name as a downloader app, and the same is true for its derivatives. Derivatives include but are not limited to forks and unofficial builds.

## 😁 Donate


[<img src="https://raw.githubusercontent.com/WSTxda/WSTxda/main/images/BMC.svg"
alt='Donate with BMC'
height="80">](https://www.buymeacoffee.com/deniscerri)

## 🙏 Thanks

- [decipher3114](https://github.com/decipher3114) for the app's icon
- [dvd](https://github.com/yausername/dvd) for being an example youtubedl-android implementation
- [seal](https://github.com/JunkFood02/Seal) for certain design elements and features I wanted to have in this app when I started developing it
- [youtubedl-android](https://github.com/yausername/youtubedl-android) for porting yt-dlp to Android
- [yt-dlp](https://github.com/yt-dlp/yt-dlp) and its contributors for making this tool possible. Without it this app wouldn't exist


and to a lot of other people, such as contributors.
