# YTDLnis W50 — improvements over upstream

This fork tracks upstream `deniscerri/ytdlnis` and adds its own fixes and features.
Everything below is additive: default behaviour stays the same unless a new setting is enabled.

## Identity

- Application id changed to `com.clonew50.ytdl`, so it installs next to the original app
- Version code offset by `+500000` and version name suffixed with `-clonew50` (e.g. `1.9.1.1-clonew50`)
- App label renamed to *clonew50*; APK output names use the `clonew50-` prefix

## Features

### Proxy presets (upstream issue #1531)

Upstream only keeps a single `proxy` preference, so switching network (VPN region, hotel wifi,
office) means retyping the same URLs over and over. W50 adds *Settings → Downloading → Proxy
presets*: a list where each entry can be activated with one tap, plus *add* and *remove* actions.
Selecting a preset simply writes it to the existing `proxy` preference, so everything upstream
reads `--proxy` from works unchanged, including command templates and the terminal.

### Stall watchdog (upstream issue #1441)

A stalled yt-dlp never prints another line: the foreground notification freezes, the queue is
blocked forever and the only way out is cancelling by hand. W50 adds *Settings → Downloading →
Stall watchdog* (default **on**, 15 minutes). If yt-dlp produces no output at all for the
configured number of minutes the process tree is destroyed and the download is marked **failed**
with a clear error instead of sitting at a stale percentage. Errored downloads can be retried from
the queue, and setting the value to `0` restores the old wait-forever behaviour.

### Bundled python fallback shell (upstream issue #1519)

The bundled python's `subprocess.py` ships with
`unix_shell = "/data/data/com.termux/files/usr/bin/sh"`, which only exists on termux. Every
`subprocess.Popen(shell=True)` that reaches the fallback shell — yt-dlp plugins, `--exec`
commands — dies with `PermissionError`. On startup W50 rewrites that constant in the extracted
python to point at the bash bundled with the terminal, extracting bash first if the terminal has
never been opened, and drops the stale `subprocess.pyc` so the patched source is the one that runs.

### aria2c arguments (faster direct downloads)

Upstream passes `--downloader libaria2c.so` when aria2c is enabled but lets aria2 use its own
defaults, which for a plain file download means **one** connection at a time. W50 adds *Settings →
Downloading → aria2c arguments* (only visible when aria2c is on). The default is
`-x16 -s16 -j16 -k1M` — up to 16 connections per server, 16 splits, 16 parallel jobs, 1 MB
chunks — which is where most of the speed comes from for direct downloads. Comma-less, one entry
per argument; leave it empty to restore the previous behaviour. Whatever is typed is normalised
first (control characters become spaces, so newline-separated options are safe) and passed as a
single argv token `libaria2c.so:<args>`, so no shell quoting is involved.

### More concurrent fragments

`concurrent_fragments` (DASH/HLS fragment splitting) used to default to **1**. W50 keeps the
SeekBar unchanged but starts from **4** and caps the value at 32, which is enough parallelism for
slow hosts without flooding the device with processes.

### yt-dlp user plugins (site coverage)

yt-dlp covers ~1800 sites out of the box, and the app ships its own bundled plugin folder. But a
site that is missing, or a patched extractor a user needs, previously required a full yt-dlp
build. W50 adds a **user plugin folder** — `Downloads/YTDLnis/Plugins` — that is created on first
startup and passed to yt-dlp with `--plugin-dirs` after the bundled one. Drop any yt-dlp extractor
plugin (`.py`) in there and it is loaded by every download, from the terminal and from the queue
alike. *Settings → Downloading → yt-dlp user plugins* shows the path again, including the exact
value resolved for this device.

### Built-in media player

Downloaded videos and songs used to leave the app and open in whatever player the system
picked. W50 plays them inside the app: the *Open file* button of a history item now starts
`ui/player/PlayerActivity`, a full-screen ExoPlayer surface (the same player config the result
preview already used — `util/VideoPlayerUtil.buildPlayer`) that accepts the list of files a
download produced (chapters, merged audio+video outputs). Audio-only files play with the same
controls, and the last position of every file is remembered so playback resumes instead of
restarting. Files that are not media still go to an external app, and
*Settings → Downloading → Built-in player* turns the whole behaviour back off.

### Fast metadata fetching

Fetching video information for a link or a search query was spending a large part of its time on
parsing the YouTube webpage HTML, which answers none of the questions yt-dlp actually asks.
W50 adds `--extractor-args youtube:player_skip=webpage` to every metadata fetch (search results
and the download card alike) through *Settings → Downloading → Fast metadata fetching*
(default on). Turn it off if a video ever reports missing formats.

The remaining cost of a metadata fetch is the JavaScript runtime that has to decrypt YouTube's
player signature. The app orders `--js-runtimes` node → deno → quickjs, so the bundled QuickJS is
only used when neither NodeJS nor Deno is installed, and it is by far the slowest of the three
(upstream issue #1088, 54-81s vs 17-20s). The *Fast metadata fetching* summary therefore tells the
user to install the NodeJS package from *More → Packages*, which the ytdlnis maintainer names as
the fix for the same complaint.

### Fetch failures that come from throttling, not cookies

YouTube's guest session (no cookies) is capped at roughly 300 videos per hour by connection
reputation, and answers with `Sign in to confirm you're not a bot`, `HTTP Error 403` or
`This content isn't available`. Those bare messages look like a missing-cookies problem and are not
fixable by adding cookies alone (an exhausted guest budget resets on its own). W50 detects those
failures and appends the documented troubleshooting order to the error the app shows:
install a JS runtime (More → Packages → NodeJS), add cookies (More → Settings → Cookies),
change the player client, or switch network / turn off the VPN. Unrelated errors keep their
original message.

## Fixes

- Animation hang / skip fixes: press feedback uses its own AnimatorSet instead of cancelling every
  property animation on the view, each build-in element gets a single animator (parent containers are
  no longer animated twice), cancelled/detached animations snap to their final alpha/translation/scale,
  RecyclerView rows reset scale when recycled, the list cascade is one-shot, and Home FAB pop-ins wait
  until the GONE buttons are actually shown.
- High-quality download crash fixes: file moves/copies from cache to Downloads run on `Dispatchers.IO`
  instead of the main thread (a multi-GB 4K file no longer blocks the UI), download logs are bounded to
  200k chars with throttled UI updates and live-log writes instead of one coroutine + DB write per
  yt-dlp output line, and stderr capture is bounded.
- Smoothness pass (1.9.1.3): aria2c/ffmpeg progress lines no longer bypass the update throttle, progress
  noise is dropped from the live log before it is ever stored, and the log is persisted with a direct
  SQLite write (`LogRepository.updateContent`) instead of the dedup/regex read-modify-write path.
- Launch feel (1.9.1.3): the splash lifts after 320 ms and the home build-in starts behind it so the
  element-by-element entrance is actually visible; the bottom navigation slides in with it; empty-state
  panels pop in with an overshoot; cards/menus/sheets use rounder 24/32 dp shapes.
- `FileUtil.convertFileSize` crashed with `ArrayIndexOutOfBoundsException` on files past 1 TB
  (`digitGroups` ran past the units array). The unit index is now clamped to TB.
- Playlist items of non-YouTube sites (upstream issue #1490, "did not pass the filter error"):
  a queued playlist entry with no playlist index used to build the command
  `--match-filter "id~='null'"` — a filter that can never match — because the video id is
  only extracted for YouTube URLs. yt-dlp then failed *every* download of such an entry.
  The url/index/match-filter decision is now made by a dedicated pure helper
  (`util/PlaylistRequestUtil.kt`): entries without an addressable id or index download
  their own url instead of an unmatchable playlist filter.

## Tests

New plain-JVM unit tests, no device needed:

- `ProxyUtilTest` — proxy preset normalisation, dedupe, removal and active-preset bookkeeping
- `FileUtilTest` — human-readable file size formatting, including the >1 TB clamp
- `PlaylistRequestUtilTest` — the playlist url / item url / match-filter / playlist index
  decision, including the #1490 fallback
- `DownloadTuningUtilTest` — aria2c argument normalisation (including the newline-separated case)
  and the concurrent-fragment clamp
- `FileUtilMediaTest` — which extensions the built-in player claims (video containers,
  standalone audio) vs what it leaves to external players
- `PlayerResumeUtilTest` — the resume rules of the built-in player (what position is
  worth remembering, near-end reset, unknown duration)
- `DownloadStallUtilTest` — the stall watchdog timing (limit conversion, disabled by 0,
  fresh output protects the download)
- `FetchErrorUtilTest` — which fetch failures are throttling/cookie-shaped and get the
  troubleshooting hint appended (and which unrelated errors never do)
  standalone audio) and what stays with an external app

Run with `./gradlew :app:testGithubDebugUnitTest`.

## Motion and identity

- **Press feedback everywhere**: `AnimationUtil.applyPressAnimations` walks the view tree at app start,
  in every fragment and in each list adapter bind, giving every clickable control a spring scale-down on
  touch and a bounce back on release (gesture views, sliders, players and scroll containers are skipped).
- **Element-by-element build-in**: `AnimationUtil.staggerChildrenIn` fades and rises a screen's elements
  one after another when the fragment appears (Home, History, Queue, Active downloads, Settings shell),
  and the home floating buttons pop in with an overshoot.
- **Lists animate as they fill**: `AnimationUtil.installListEntrance` plays a one-shot sequential
  cascade (320 ms fall+fade, 8% stagger capped at 360 ms) when the first rows arrive, then removes the
  controller so Paging updates and scrolling never re-trigger it.
- **Navigation transitions**: all 30 navigation actions in `nav_graph.xml` use the nav_* enter/exit/pop
  animations, and the splash screen icon zooms and fades into the UI on launch.
- **New identity**: the launcher icon is an original AI-generated bitmap (default red, plus blue, green,
  dark and light variants), wired as the adaptive-icon background with the old vector glyph kept as the
  monochrome layer for themed icons; legacy PNG mipmaps cover API 24/25.

## Notes

- Package name references in the app are already dynamic (`packageName` / `${applicationId}`),
  so the fork is fully side-by-side installable with upstream
- Memory limits in `gradle.properties` were lowered to build on machines with 8 GB of RAM
- This fork is a personal variant: no upstream feature was removed, security or behavioural
  defaults are untouched