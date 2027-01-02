# Changelog

One version covers the whole repository. Both apps are built from `r99.version` in
[`gradle.properties`](gradle.properties), and each release is tagged `v<version>`. See
"Versions and releases" in the [README](README.md#versions-and-releases).

## Unreleased

## 0.5.2 — 2 January 2027

Install **vitals-0.5.2.apk** over your existing copy to keep your readings.
**ring-debugger-0.5.2.apk** is the separate Bluetooth debugging tool.

### Changed

- Ring Debugger uses nested scrolling for the protocol log and Android string resources
  for labels and readings.
- Removed the retired Vitals layout and chart view, simplified preference writes and
  removed compatibility checks for Android versions below the minimum supported version.
- Updated AndroidX libraries, Gradle and Robolectric. The battery optimisation prompts
  and Android target SDK remain unchanged.

## 0.5.1 — 2 January 2027

The link log now shows when Vitals detected a workout and whether it saved the session.
It also records when you turn Bluetooth off or on, even if the ring connection reports no change.

Install **vitals-0.5.1.apk** over your existing copy to keep your readings.
**ring-debugger-0.5.1.apk** is the separate Bluetooth debugging tool.

### Changed

- The log includes the estimated start time, step count, paused minutes and changes to the
  rest limit. It also flags sessions abandoned when the collector stops.
- Debug builds log cadence once a minute during a detected workout. The log still rotates
  at 256 KB and writes no entries for individual step updates.

## 0.5.0 — 30 December 2026

Vitals can now keep a walk or run together through a stretch break. You can also choose
how often it checks whether you're wearing the ring and when it warns you about the battery.

For the everyday app, install **vitals-0.5.0.apk** over your existing copy to keep your
readings. **ring-debugger-0.5.0.apk** is the separate Bluetooth debugging tool.

### Ring settings

- **Battery alerts** use the battery percentage and charging state from the same ring
  reading. The low warning defaults to 20%. Set a charging target if you want a reminder
  to take the ring off the charger. Set either level to zero to turn that alert off.
  Both alerts use the Ring battery notification channel.
- **Wear detection** defaults to Balanced, which checks every 90 seconds once the ring
  settles. Eco checks every three minutes and Fast every 45 seconds. Each mode checks
  more often just after reconnecting or when the wear state changes. Off disables these
  checks, so the ring may record readings while off your finger.

### Workouts

- **Rest before ending** lets you choose a rest limit from 3 to 60 minutes, with a
  default of 10. After two minutes of stillness during a detected walk or run, the
  heart sensor pauses. It resumes when you return to walking or running pace. If you
  reach the rest limit, Vitals ends the workout at your last step.
- A Bluetooth reconnect during a pause keeps the workout sensor off. A shorter rest
  limit takes effect immediately, and isolated steps during a pause no longer extend it.
- Workouts you start yourself keep recording when the app closes. Vitals can resume
  the session after the collector restarts.
- **Optional GPS routes** for manually started walks, runs and rides show distance, moving
  time, splits and pace. The workout screen shows the route and plots pace alongside
  heart rate. You can skip location permission, turn routes off per sport, delete an
  individual route or share it as GPX.
- **Health Connect** can receive workouts, heart rate, distance and, with separate
  permission, routes. Sending a workout again replaces the previous copy.

### Other fixes

- The firmware updater reports a connection error if Bluetooth permission is lost
  or the phone cannot start service discovery.
- Workout heart rate stays with the workout, keeping it out of daily resting averages.
  The workout still captures heart rate when scheduled heart readings are off.
- Pace clears after half a minute without movement.
- Vitals retrieves stored readings on reconnect and every half hour. A future-dated
  reading no longer splits later readings into separate rows. Removing a reading
  also keeps it from returning on the next sync.

Thanks to @Germangalia for the battery alerts, wear detection settings and workout
pause improvements in #2, #3 and #4.

## 0.4.1 — 14 September 2026

The firmware update actually flashes now.

### Fixed

- **Ring firmware updates work end to end.** 0.4.0's flash stalled at the start: the ring will
  not talk to the update channel until an authentication handshake has run, which the update
  library skips by default (the vendor app relies on its main connection having authenticated
  already; Vitals connects fresh, so it must do the auth itself). Turning that on, plus reading
  the progress figure correctly and reconnecting to the ring's loader at the right address, makes
  the flash complete. Proven by re-flashing the installed version on a real ring.

### Added

- **Test update connection** and **Re-flash current version** (Settings → Ring firmware). The
  first runs the auth and reads the ring's info without writing anything — a safe rehearsal. The
  second re-flashes the version already installed, the least risky real write, for proving the
  update works before trusting a genuine upgrade. Both keep the same brick warning: ring on the
  charger, phone beside it.

## 0.4.0 — 14 September 2026

Vitals can update the ring's firmware.

### Added

- **Ring firmware updates**, in Settings → Ring firmware. Vitals checks the maker's server for a
  newer build for this ring, downloads it, and — behind a plain warning — flashes it over
  Bluetooth. The R99 is a JieLi AC632N, so the flash is driven by JieLi's own OTA library
  (bundled in `vitals/libs`) rather than hand-rolled; see [PROTOCOL.md](PROTOCOL.md)'s "Updating
  the firmware". Only the maker's static host is asked, and only when you tap Check.

  **The flash is experimental and not yet proven on hardware.** It rewrites the ring's own
  software, and a Bluetooth link dropped partway through — most likely at the ring's mid-flash
  reboot — can leave it unusable. Keep the ring on its charger and the phone beside it. Note that
  most rings will simply be told they are current: the maker publishes no general update for the
  R11M, only a build gated to specific rings.

### Fixed

- PROTOCOL.md and the README described the ring as a Nordic chip using Nordic DFU. It is a JieLi
  AC632N, and its update path is JieLi's authenticated RCSP OTA over the `ae01`/`ae02`
  characteristics — the "authentication handshake" those docs could not place. Recovered by
  disassembling the firmware; the docs are corrected and the update path documented.
- The JieLi update library would have added external-storage and task-reordering permissions to
  the app; these are stripped in the manifest, so the update feature does not widen what Vitals
  can do — the image is written only to the app's own cache.

## 0.3.0 — 14 September 2026

The ring measures on a timer whether or not it is on a finger, and while it sits in its charging
case, so Vitals now tells a reading of the wearer from one of the case or the air.

### Added

- **Readings pause while the ring is on the charger.** The collector asks every couple of
  minutes; going on or off the charger is written to the history and shown on the notification.
  Heart rate, blood oxygen and blood pressure measured while charging are dropped, and any the
  ring stored meanwhile are dropped when its history is read back. A reading you take yourself is
  always kept.
- **Readings pause while the ring is off your finger.** This firmware answers no wear-status
  command, but a measurement started off the finger is refused in about a second — the one
  on-finger signal it gives over BLE. The collector probes on it every minute off the
  charger and pauses the automatic readings when it comes back unworn. Recovered by
  disassembling the ring's firmware; see [PROTOCOL.md](PROTOCOL.md).
- **The Today page shows whether the ring is on a finger**, beside the battery: a fingerprint
  reading "on finger" or "off finger", hidden while charging or disconnected.

### Fixed

- The `04 0E` measurement-complete frame's second byte is a result code — `01` measured, `02`
  refused for want of a finger — not the literal `01` PROTOCOL.md once recorded from only ever
  having captured successful measurements. The debugger now decodes an off-finger abort as
  "refused — not on a finger", and PROTOCOL.md's finger-detection section is rewritten from the
  firmware rather than from the vendor SDK's command list alone.

## 0.2.2 — 11 September 2026

Setup asks for everything the app needs in one go.

### Added

- **One-time setup when the ring first connects**, one dialog after another: Network and Sensors
  on Android builds that make them permissions you grant (GrapheneOS, for one), then to be left
  off battery optimisation, then Health Connect ("Fitness and wellness"). Anything already
  granted, or not a permission on the phone, is skipped.
- **Check now** asks for the Network permission if it is off, and the update check reports
  "Network permission is off" rather than failing to find GitHub. That was why the first
  background check on a GrapheneOS phone came back "unable to resolve host".

### Changed

- Release downloads are named `vitals-<version>.apk` and `ring-debugger-<version>.apk`, and
  releases are titled "Vitals <version>". The 0.2.0 and 0.2.1 releases were renamed to match.
- The README and its graphics call the project Vitals Smart Ring App. They no longer claim the
  app has no internet permission, and the README explains why the update check needs it.

## 0.2.1 — 11 September 2026

The repository is now **vitals-smart-ring-app**. The app is still Vitals.

### Changed

- The update check and the Settings → About link use the new address,
  `github.com/narey83/vitals-smart-ring-app`. 0.2.0 still finds its updates through GitHub's
  redirect from the old name, and this is the release it will find.
- CI requires the signing key only where releases are published, so builds on the home Gitea
  pass without it.

## 0.2.0 — 11 September 2026

Steps now turn up when they should.

### Fixed

- **The day's step count read zero after the ring's midnight.** The ring resets its counter at
  00:00 UTC, which is 01:00 in British summer time. The app took the day's highest reading minus
  yesterday's last, so the tile, the notification and the Steps headline stayed at nothing until
  you had out-walked yesterday. A day is now the sum of what the counter rose by, with each reset
  counted as one. Health Connect gets the same fix.
- **The background collector could connect and never hear a step.** It sent its Bluetooth
  subscriptions on a timer without checking they took. They now go one at a time, and a watchdog
  subscribes again, or reconnects, when the step count goes quiet.
- **A dropped link could stay dropped for hours.** Reconnecting now waits in the Bluetooth
  controller rather than on a timer that stops while the phone sleeps.
- **Nothing collected after a phone restart or an app update** until the app was opened.

### Added

- The step count is asked for every five minutes, as well as listened for.
- The Steps tab says when nothing has been heard from the ring. The notification says when it
  is out of reach, and a quiet notification follows after two hours.
- A log of what happened to the Bluetooth link, in `files/link-log.txt`.
- A one-time request to be left off battery optimisation, and a Settings row to change it.
- **Update check.** Once a day Vitals asks GitHub whether a newer release is out, and says so in
  Settings and with a quiet notification. It can be switched off. This is the first version with
  the `INTERNET` permission, and the check is the only thing that uses it. No reading ever leaves
  the phone.
- The developer and the source repository in Settings → About.
- One version number for both apps, and this changelog.
- CI on GitHub Actions and on the home Gitea. It tests and builds both apps on every push, and a
  `v*` tag publishes the GitHub release with the APKs, signed with the key that makes them
  install as updates.

## 0.1.0

The first version: the protocol debugger, and Vitals with heart rate, blood oxygen, blood
pressure, steps, sleep and workouts.
