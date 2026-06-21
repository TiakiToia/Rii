# Universal Android Remote Hub — Architecture & Technical Design

## 1. Purpose of this document

The product spec describes a very large surface area (10+ device protocols, widgets,
lock screen, AOD, floating overlay, foldables, macros, Play Store readiness). This
document translates that spec into a concrete engineering plan: module boundaries,
key abstractions, data flow, and a build order. Code in this scaffold implements the
foundation and one complete vertical slice; everything else is stubbed with real
interfaces and TODOs so the shape of the system is unambiguous.

## 2. Module structure

Single Gradle module (`app`) for now, organized in packages that mirror what would
become separate Gradle modules later if the app grows:

```
com.remotehub.android
├── di               – Hilt modules (DB, network, discovery)
├── data
│   ├── local        – Room entities + DAOs + Database
│   └── repository   – Repository implementations (data layer detail hidden from domain)
├── domain
│   ├── model        – Plain Kotlin models used across layers (Device, Macro, RemoteCommand)
│   ├── repository   – Repository interfaces (what domain/presentation depend on)
│   ├── controller   – RemoteController interface + per-protocol implementations
│   ├── discovery    – DeviceDiscoveryService interface + mDNS/Cast implementations
│   └── macro        – Macro execution engine
└── presentation
    ├── devicelist   – Device list screen (ViewModel + Compose UI)
    ├── remote       – Remote control screen (ViewModel + Compose UI)
    ├── macro        – Macro editor (stub)
    ├── widget       – Home screen widget provider (stub)
    └── theme        – Material 3 theme, dark-first / OLED-friendly
```

Rationale: domain layer depends on nothing Android-specific where avoidable, so
controller logic can be unit-tested without an emulator. Presentation depends on
domain interfaces, never on `data` directly — standard MVVM + repository pattern.

## 3. The core abstraction: `RemoteController`

Every supported device (Chromecast, Android TV, Roku, Samsung/LG TV, AVR, projector)
is wrapped behind one interface:

```kotlin
interface RemoteController {
    val capabilities: Set<RemoteCapability>
    suspend fun connect(device: Device): Result<Unit>
    suspend fun send(command: RemoteCommand): Result<Unit>
    fun observeState(): Flow<DeviceConnectionState>
    suspend fun disconnect()
}
```

This is the single most important design decision in the app: the UI and macro
engine never know whether they're talking to a Cast SDK session, an Android TV
Remote Service binding, a Roku ECP HTTP call, or a manufacturer SDK. Each protocol
gets one adapter implementing this interface. Adding a new device type later means
writing one new adapter class — nothing else changes. `RemoteCapability` is a sealed
set (e.g. `Power`, `Volume`, `Navigation`, `MediaTransport`, `AppLaunch`) so the UI can
hide buttons a given device doesn't support instead of showing dead controls.

This scaffold implements `ChromecastController` against the Cast SDK and
`RokuController` against Roku's ECP (plain HTTP) as two real, independent
adapters — deliberately different protocols, to prove the interface doesn't
quietly assume Cast-SDK-shaped semantics. `AndroidTvController` remains
stubbed: see §9, step 5, for why.

## 4. Discovery

`DeviceDiscoveryService` is the analogous abstraction for finding devices:

```kotlin
interface DeviceDiscoveryService {
    fun startDiscovery(): Flow<List<DiscoveredDevice>>
    fun stopDiscovery()
}
```

Three implementations are composed, not branched on: `MdnsDiscoveryService`
(NSD manager, generic mDNS/Bonjour for AVR/generic devices), `CastDiscoveryAdapter`
(wraps `MediaRouter`/Cast SDK device scanning for Chromecast/Google TV — still a
stub pending live-network verification), and `SsdpDiscoveryService` (Roku's SSDP
search target `roku:ecp` — fully implemented, since Roku doesn't advertise over
mDNS at all). `CompositeDiscoveryService` merges all three flows via `combine`
and de-dupes by address. This keeps discovery battery-friendly: each scan runs
only while the discovery screen is open and collecting the flow, never in the
background (see §8, Battery).

## 5. Data layer

Room database with four entities:

- `DeviceEntity` — saved devices/remotes (name, type, IP/identifier, room, icon, favorite flag)
- `RemoteEntity` — user-named remote presets that map to a device + layout preference
- `MacroEntity` — ordered list of macro steps (FK to device + command params, stored as JSON)
- `CustomButtonEntity` — user-defined buttons (label, icon, action payload)

Repositories sit between Room and domain: `DeviceRepository`, `MacroRepository`.
Domain and presentation never see `DeviceEntity` — they see `Device`, the plain
domain model — so swapping persistence later (e.g. adding cloud sync) doesn't
ripple upward.

## 6. Vertical slice implemented in this scaffold

Device List screen → tap a device → Remote Control screen, wired end to end for
Chromecast:

1. `DeviceListViewModel` collects `DeviceRepository.observeDevices()` and a
   `DeviceDiscoveryService` flow, merges saved + discovered devices for display.
2. Selecting a device navigates to `RemoteControlViewModel`, which resolves the
   correct `RemoteController` for that device's type via a small factory
   (`RemoteControllerFactory`), connects, and exposes `DeviceConnectionState` +
   available capabilities to the screen.
3. `RemoteControlScreen` (Compose) renders only the button groups the connected
   capability set supports, dispatches taps as `RemoteCommand`s.

This slice is the proof that the controller/discovery abstractions are sufficient
for the rest of the device matrix — extending to Roku/Android TV is "implement the
adapter," not "redesign the app."

## 7. Stubbed but interface-complete (not implemented in this pass)

These have real interfaces/classes in the scaffold with TODOs, because they're
either large independent features or depend on Android version checks better made
once the core works:

- **Macro engine** (`domain/macro/MacroExecutor.kt`) — sequential execution over
  multiple `RemoteController`s with per-step delay/error handling.
- **Widgets** (`presentation/widget/RemoteWidgetProvider.kt`) — Glance-based widget
  provider stub; real implementation needs a per-widget device binding stored via
  `GlanceStateDefinition`.
- **Lock screen** — use `MediaSessionCompat` + a custom `PlaybackState` so the
  system lock screen surfaces transport controls; this is the only lock-screen
  mechanism Android reliably allows for non-media apps acting as a remote, so the
  UX framing should be "media-style controls," not a full custom remote.
- **Always-on display** — there is no public Android API for arbitrary third-party
  AOD content on most OEM skins. The realistic implementation is the spec's own
  fallback: a "Low-Power Remote Mode" — a dim, high-contrast activity the user
  pins via `setShowWhenLocked`/screen timeout override — not true AOD integration.
  Flag this to stakeholders early; it's the one spec item with no general solution.
- **Floating overlay** — needs `SYSTEM_ALERT_WINDOW`, which requires special Play
  Store review and an explicit user grant flow; stub left in place pending a
  decision on whether that permission's review risk is acceptable for launch.
- **Foldable layouts** — handled via `WindowSizeClass` at the Compose navigation
  root, not per-screen; not yet wired since it only matters once more than one
  screen exists.

## 8. Battery & background-activity policy

- No `WorkManager`/foreground service polling devices on a timer. State updates
  come from the Cast SDK's own session callbacks or short-lived discovery scans
  the user explicitly triggers (opening the device list).
- `MdnsDiscoveryService` registers/unregisters its `NsdManager` listener tied to
  the discovery screen's lifecycle — never runs while the app is backgrounded.
- The lock-screen `MediaSessionCompat` is the only thing alive while backgrounded,
  and only while a device is actively connected, mirroring how media apps behave
  (this is also why it's exempt from most battery restrictions).

## 9. Suggested build order

1. ✅ Gradle/module scaffold, Room layer, domain models (this pass)
2. ✅ `RemoteController` + `DeviceDiscoveryService` abstractions, Chromecast adapter
3. ✅ Device list + remote control vertical slice
4. ✅ Roku ECP adapter + SSDP discovery (proves the abstraction generalizes to a
   second, unrelated protocol — HTTP/SSDP instead of the Cast SDK)
5. Android TV Remote Service adapter — deliberately still a stub. The control
   protocol Android TV phones actually use is not a publicly documented Google
   API; it's a reverse-engineered TLS+protobuf protocol (the same one tools
   like `androidtvremote2` implement). Worth a deliberate decision on whether
   to depend on a reverse-engineered protocol before investing real time here.
6. Macro engine + macro editor UI
7. Lock screen media session integration
8. Home screen widget (Glance)
9. Low-Power Remote Mode (the realistic AOD substitute)
10. Floating overlay (pending the `SYSTEM_ALERT_WINDOW` decision)
11. Foldable-aware navigation, remaining device adapters (Samsung/LG/AVR/projector)
12. Play Store hardening: privacy policy, crash reporting, analytics hooks, permission rationale flows

**Caveat on everything marked ✅:** this was all written and reviewed in a
sandbox with no Android SDK and no network access, so none of it has been
compiled or run against real devices. The Roku/ECP and SSDP code paths in
particular should be tested against an actual Roku on the network before
being trusted — protocol details were written from documentation/knowledge,
not verified against a live device.

## 10. Open product questions worth resolving before going further

- Samsung/LG smart TV control mostly requires manufacturer-specific SDKs with their
  own developer agreements — worth confirming those are obtainable before
  committing to them in marketing copy.
- AOD: see §7 — needs a stakeholder decision on framing ("Low-Power Mode" vs. true AOD).
- Floating overlay's permission requirement may affect Play Store review timelines.
