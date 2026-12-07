# GlucoGuard: diabetes companion for phone and watch

GlucoGuard helps people with diabetes in these ways:

- **Low or high sugar warnings**: the watch vibrates and tells the patient exactly what to do.
- **Medicine reminders**: they appear on the watch, and tapping "Taken" there updates the phone.
- **Activity prompts**: the app suggests a walk only when it is safe. It never suggests exercise when sugar is low or falling.
- **Diet chart**: South-Indian, low-GI meals, with the next meal shown on the watch.
- **Family SOS**: if sugar drops below 70, phone and watch ask "Are you OK?". With no answer in 60 seconds, every family contact gets an SMS with the sugar level and a Google Maps link to the patient's location.
- **Map (phone and watch)**: the watch shares its GPS position with the phone. The phone's **Map** tab shows the watch (red pin) and the phone (blue dot) on OpenStreetMap, and the watch shows its own position on a small map. The SOS text uses the watch's position if it is less than 10 minutes old.
- **English and Irish (Gaeilge)**: tap *English / Gaeilge* at the top of the Today tab. The phone, the watch, notifications and the SOS text all switch language.
- **Patient data protection**: see [Security](#security) below.
- **Family SMS check-in**: a saved family member texts **STATUS** (or **STÁDAS**) to the patient's phone and gets an automatic reply with the latest sugar, today's medicines and a map link. Texts from other numbers are ignored, and each family member gets at most one reply every 2 minutes.
- **Missed-medicine escalation**: if a dose is not marked Taken, the app reminds again (60 s in the demo), then texts the family (120 s). A real product would use 30 and 60 minutes (`MissedDoseTracker` in `shared/`).
- **Spoken alerts**: the speaker button next to EN/GA turns on spoken warnings, medicine reminders and the SOS prompt. The watch speaks when it is connected; otherwise the phone does. Irish is spoken if the device has an Irish voice, English otherwise.
- **Fasting / festival mode**: on the Diet tab, choose Ekadashi, Navratri or Ramadan. The meal plan, the advice and the low-sugar warnings follow the IDF-DAR fasting guidelines (break the fast below 70 or above 300 mg/dL, recheck at 70–89, no walks below 120), and medicines that cause lows while fasting get a warning.
- **Professional design**: a calm teal-and-navy brand, a glucose gauge with time-in-range and average, icon cards on every screen, a branded lock screen and an app icon. The watch has a matching arc gauge and coloured action chips.

### How the family SOS works

1. Sugar goes below 70 mg/dL. The phone and watch vibrate and show a big **"I'm OK"** button with a countdown.
2. If the patient taps "I'm OK" on the watch, the phone or the notification, the alert stops and the app doesn't ask again until sugar is back above 70.
3. If nobody taps within 60 seconds, the phone texts every contact in the **Family** tab, for example: *"GlucoGuard SOS: Lakshmi's sugar is LOW (58 mg/dL) and there was no response for 60 seconds… Location: https://maps.google.com/?q=53.34400,-6.25700"*. The text tells the family to call 112 if they cannot reach the patient.
4. If sugar recovers before the timer ends, the alert is cancelled.

The timer is set to 60 seconds for demos. A real product would use about 5 minutes; change `Sos.WAIT_SECONDS` in `shared/`.

## How it works

```
Glucose sensor (simulated for now)
        │
        ▼
Phone app (the brain)  ── Wearable Data Layer ──►  Wear OS watch app
• alert rules                                      • big sugar number + trend arrow
• medicine schedule                                • vibrating alerts
• diet chart                                       • "Take Metformin" → Taken ✓
• demo controls                                    • 10-min walk timer, next meal
        ◄──────────── "Taken" message ─────────────
```

| Module | What it contains |
|---|---|
| `shared/` | Plain Kotlin logic used by both apps: glucose ranges, the safety rules (`HealthAdvisor`), the sensor simulator, medicines and the diet plan. It has unit tests. |
| `shared/Strings.kt` | Every piece of text in English and Irish. |
| `mobile/` | The phone app (Jetpack Compose, Material 3) with five tabs: Today, Medicines, Diet, Map and Family, plus the Security Centre. `ui/Design.kt` holds the colours and shared components; `DeviceIntegrity.kt` holds the anti-hacking checks. |
| `wear/` | The watch app (Compose for Wear OS). It receives data in `PhoneListenerService` and sends its position from `LocationShareService`. |

Glucose ranges in mg/dL: below 55 is urgent low, 55–69 is low, 70–180 is in range, 181–250 is high, and above 250 is very high.

## Security

Patient data stays on the patient's own phone and watch. There is no server and no cloud account, so there is no database for anyone to break into.

| Threat | Protection |
|---|---|
| Someone picks up the unlocked phone | **App lock**: fingerprint, face or the phone's PIN is needed to open the app (Android `BiometricPrompt`, strong class). It locks again after 60 seconds in the background. The app refuses to open on a phone with no screen lock. Only the "Are you OK?" SOS button works while locked. |
| Someone copies the app's files (rooted phone, lab tool) | **Encryption**: contacts, the patient's name and settings are encrypted with AES-256-GCM. The key is kept in the **Android Keystore** hardware (StrongBox when available) and can never be exported. GCM also detects changed data. |
| Data leaking through backups | Cloud backup and device-to-device transfer are turned off (`allowBackup=false` and `dataExtractionRules`). |
| Screenshots, screen recording, recent-apps preview | `FLAG_SECURE` is on in **release** builds. It is off in debug builds so you can take demo screenshots. |
| Snooping on the network | Plain-HTTP traffic is blocked (`network_security_config.xml`). Only system certificate authorities are trusted. The only network use is downloading map tiles. |
| Fake data sent to the app | Phone↔watch messages only reach apps with the same package and signing key. The values are still range-checked: sugar must be 20–600 and a location must be a real coordinate. |
| Reading data off the lock screen | Notifications are *private*: on the lock screen they show only "GlucoGuard: Are you OK?". |
| Reverse-engineering the app or reading logs | Release builds are shrunk and obfuscated with R8, every class is moved into one package with short names, and debug logs are removed. Phone numbers are never logged. |
| Hacking tools (Frida, Xposed, LSPosed, Substrate) | Runtime self-protection (`DeviceIntegrity.kt`) checks the app's memory map, known hook classes, hacking apps and Frida's default port. If one is found, **all health data is hidden**; alerts and SOS still work. |
| Modified ("repackaged") copy of the app | The app checks its own signing certificate (SHA-256) against the one built in. Set `glucoguard.releaseCertSha256` in `gradle.properties` for release builds. |
| Debugger attached | A release build that is debuggable or has a debugger attached hides all data. |
| Rooted phone | Detected (su binaries, Magisk, KernelSU) and shown as a red warning in the Security Centre. |
| Fake overlays / tapjacking | Other apps' overlays are hidden while GlucoGuard is open (`setHideOverlayWindows`), and touches through overlays are ignored. |
| Malware using accessibility to read the screen | The screen is marked accessibility-sensitive (Android 14+); only real assistive tools such as TalkBack can read it. |
| Phone left unlocked | Locks immediately when the screen turns off, after 5 minutes without a touch, and after 1 minute in the background. A **Lock now** button is in the Security Centre. |
| Keyboard learning private data | Autocorrect / learning is off in name and phone fields. |
| Watch with no screen lock | The watch shows a warning asking the user to set one. |

**Security Centre:** tap the green **Protected** badge on the Today screen to see every check live (pass / warning / fail) and re-run them.

**Emulator note:** the phone emulator's screen-lock PIN is **1234**. You need it to open the app.

What this does **not** cover, honestly:
- No app is unhackable. A phone that is already rooted or has malware can still watch the screen while the app is open.
- SMS is not encrypted. The SOS text, with the sugar level and location, passes through the mobile network as plain text.
- Map tiles are downloaded from OpenStreetMap, so their servers can see roughly which area you are viewing.
- For a release, sign the APKs with your own key. Add Play Integrity checks and certificate pinning once a server is added.

## Setup (one time)

1. Install **Android Studio** from https://developer.android.com/studio. Choose the Apple Silicon version.
2. In Android Studio, choose **File → Open** and select this `GlucoGuard` folder. Wait for the Gradle sync to finish. The first sync downloads a lot.
3. Open **Device Manager** (the phone icon on the right side) and create two emulators:
   - **Phone**: Pixel 8 with an API 34 or 35 image that has the **Google Play** icon. Google Play is required for the watch connection.
   - **Watch**: Wear OS Large Round with an API 34 image.

## Run it

**Quickest demo, watch only:** choose the `wear` run configuration and the watch emulator, then press ▶. With no phone connected, the watch runs in **demo mode**. It loops through a normal reading, a meal spike and a low-sugar alert, and shows a Metformin reminder.

**Full demo, phone and watch synced:**
1. Start both emulators.
2. Pair them using **Device Manager → ⋮ next to the watch → Pair Wearable** and follow the assistant. It installs the Wear OS companion app on the phone emulator.
3. Run `mobile` on the phone emulator, then run `wear` on the watch emulator.
4. On the phone, open **Today** and tap **Going low**. Within about 20 seconds the watch vibrates with "Low sugar – eat now".
5. On the phone, open **Medicines** and tap **Remind**. The reminder appears on the watch. Tap it on the watch and the phone shows "✓ Taken today".

Demo speed: one sensor reading every 5 seconds, where each reading stands for 5 minutes.

## Try the version 3 features on the emulator

```bash
adb emu sms send 15555215556 STATUS
```

This sends STATUS from a saved family number; the reply appears in the Alert history on the Family tab. Fasting mode is on the Diet tab, spoken alerts are the speaker button on Today.

## Run the logic tests

In Android Studio, right-click `shared/src/test` and choose **Run Tests**.

## Next steps

- Real sensor data from the [Dexcom Developer API](https://developer.dexcom.com/) sandbox, which gives free simulated CGM data. Later, use a FreeStyle Libre or a Bluetooth glucometer.
- Have a native speaker review the Irish text.
- Run the missed-medicine checks in a foreground service so Android cannot stop them, and check Google Play's SMS policy before publishing the STATUS check-in.
- Remote tracking, so family can see the map from their own phones. This needs a secure server with end-to-end encryption.
- Call the family as well as texting them, and detect falls with the watch.
- Save medicines with Room so they survive an app restart, and add a weekly PDF report for the doctor.
- Read steps and heart rate from the watch sensors.

> ⚠️ GlucoGuard is a student project, not a medical device. The advice is general guidance and does not replace a doctor.
