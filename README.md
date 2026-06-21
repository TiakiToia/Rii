# Universal Android Remote Hub

A scaffold for the Universal Android Remote Hub app. **Read `ARCHITECTURE.md`
first** — it explains the design decisions behind every package here and
exactly what's fully implemented vs. stubbed.

## What's real here

- Full Gradle/Hilt/Room project setup (Kotlin, MVVM, Material 3, dark-first)
- The core abstraction the whole app is built around: `RemoteController`
  (`domain/controller/`) and `DeviceDiscoveryService` (`domain/discovery/`)
- A complete, working vertical slice: device list → tap a device → remote
  control screen, fully wired for Chromecast (`ChromecastController`)
- A second, independent protocol adapter: `RokuController` over Roku's ECP
  (plain HTTP), plus `SsdpDiscoveryService` for finding Roku devices (Roku
  doesn't use mDNS) — this is what proves the abstraction generalizes
- Room persistence for devices/remotes/macros, with domain/data mapping

## What's stubbed (real interfaces, TODOs for the implementation)

- Android TV controller — deliberately left stubbed; the protocol phones
  actually use isn't a public Google API (see `ARCHITECTURE.md` §9, step 5)
- Macro executor (sequencing logic is there; failure-policy decision pending)
- Home screen widget (Glance provider + receiver scaffolded)
- Lock screen, floating overlay, Low-Power/AOD mode, foldable layouts —
  see `ARCHITECTURE.md` §7 for why each of these needs a product decision
  before more code is worth writing

## Getting a built APK (no local Android SDK needed)

This repo includes `.github/workflows/build-apk.yml`, which builds a debug
APK using GitHub Actions instead of your own machine. Setup:

1. Push this project to a GitHub repo (create one, then `git init`, `git add .`,
   `git commit`, `git remote add origin <your repo URL>`, `git push -u origin main`).
2. **To build on demand:** repo page → **Actions** tab → **Build APK** →
   **Run workflow** button → wait for the green check → open the run →
   download the `app-debug-apk` artifact at the bottom of the page.
3. **For a direct download link instead:** push a tag —
   `git tag v0.1.0 && git push origin v0.1.0` — and the workflow also attaches
   the APK to a GitHub Release, so anyone can grab it straight from the
   repo's **Releases** page without touching the Actions tab.

This produces a **debug-signed** APK — installable for testing on your own
device (enable "install unknown apps" for whichever app you use to open it),
but not suitable for Play Store submission. A release build needs its own
signing keystore, which is a separate step intentionally not set up here
since it involves a secret you'd manage yourself (e.g. via GitHub Actions
encrypted secrets), not something to generate inside this scaffold.

## Opening this project

This is a standard Android Studio Gradle project layout. To open it:

1. Copy this folder somewhere on disk.
2. Android Studio → Open → select the `UniversalRemoteHub` folder.
3. Let Gradle sync (it will need network access to pull dependencies —
   nothing here has been compiled/verified in this sandbox, since the
   sandbox has no network access or Android SDK). Test the Roku/ECP and
   SSDP code paths against a real Roku before trusting them — see the
   caveat at the end of `ARCHITECTURE.md` §9.

## Suggested next step

The macro engine (`domain/macro/MacroExecutor.kt`) is sequencing-complete but
has one open product decision (what happens when a step fails mid-macro) —
resolving that and wiring up a macro editor UI is the next concrete, scoped
piece of work per `ARCHITECTURE.md` §9.
