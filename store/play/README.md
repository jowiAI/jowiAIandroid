# Google Play submission — workis 1.0 (ledger 168)

What goes into the Play Console for `ai.workis.jowi`, so the listing says what the iOS 1.0
listing says. Texts live beside this file (`en-US/`, `tr-TR/`), images in `graphics/`.

## The bundle

    JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew bundleRelease
    → app/build/outputs/bundle/release/app-release.aab   (signed with keystore/jowi-release.jks)

`jowi-release.jks` becomes the UPLOAD key; accept Play App Signing on the first upload. Bump
`versionCode` for every upload (Play and Firebase App Distribution share the number line).

Merged release manifest, checked 2026-12-04 (1.0 / 28): INTERNET, USE_BIOMETRIC, POST_NOTIFICATIONS
(the app's own) + USE_FINGERPRINT (androidx.biometric), ACCESS_NETWORK_STATE, WAKE_LOCK,
`c2dm.permission.RECEIVE` (firebase-messaging) and androidx.core's own receiver permission. All
"normal"; no camera, microphone, location, storage, contacts, no `AD_ID`. Camera and photo picker
are the system's (no permission of the app's own).

## Store listing

| Field | Value |
|---|---|
| App name | `workis` (both languages) |
| Default language | Turkish (tr-TR); add English (en-US) |
| Short / full description | `*/short-description.txt` (≤ 80) · `*/full-description.txt` (≤ 4000) |
| Icon | `graphics/icon-512.png` — drawn by `graphics/build.py`: the launcher icon as a phone shows it |
| Feature graphic | `graphics/feature-1024x500.png` — drawn by `graphics/build.py`: the `/workis` wordmark |
| Phone screenshots | `graphics/phone/` — Android's own screens, 1080×2160 (Play refuses taller than 2:1), 2–8 per language |
| Category | Business · app (not a game) |
| Contact | e-mail `support@workis.ai` · website: leave empty (workis.ai is behind the holding screen) |
| Privacy policy | `https://workis.ai/legal/privacy/` |
| Countries | all, China excluded (as on iOS) |
| Price | free, no in-app purchases, no ads |

The icon and the feature graphic wear the installed app's colours (`res/values/colors.xml`: ground
`ic_launcher_background`, slash `workis_kiremit_500`); when one of them changes, run
`python store/play/graphics/build.py` and upload both again in the Play Console.

Rules for the text and the images: no promise of blocked / secured payment (off in this version,
ledgers 163 · 165); no "team seats" sentence while `WORKIS_TEAM_SEATS` is off; a real seller's
name never appears in a store image (the review demo firm's invented sellers, or "ABC").

## App content

- **App access:** all functionality is restricted — sign-in required. Give the review account and
  the note of Django `docs/APP_STORE_REVIEW_ACCESS.md` › "The review note" as written (e-mail
  `workisreview@jowi.ai` + the fixed six-digit code from the environment; valid while
  `APPLE_REVIEW_UNTIL` holds). In the note, "tap the round arrow button" and the tab names are the
  same on Android; drop the iPhone / iPad sentence.
- **Ads:** no ads. **Advertising ID:** not used (no `AD_ID` in the manifest).
- **Content rating (IARC):** category "Utility, Productivity, Communication or other". Users can
  interact / exchange content: YES (firms write to each other inside a quote request or an order).
  User-generated content shared with others: YES, moderated — listings and messages are tied to
  approved companies, reportable to support@workis.ai, removable by the Workis team. Everything
  else (violence, sexuality, language, drugs, gambling, location sharing, purchases of digital
  goods): NO.
- **Target audience:** 18 and over. Not directed at children.
- **News app:** no. **Health / financial features / government:** none ("My app doesn't provide
  any financial features" — the app takes no payment).
- **Data safety** — see below.
- **Account deletion:** in-app path `Hesap › Güvenlik › Hesabımı sil` (ledgers 162 · 166); web
  address `https://workis.ai/legal/delete-account/` (TR `…/yasal/hesap-silme/`) — Django's page,
  repeats privacy §6. Live since 2026-12-05 (200) and entered in the Data safety form.

## Data safety

Collected: YES. Shared with third parties: NO (Firebase is a service provider). Encrypted in
transit: YES. Users can request deletion: YES (the address above).

The seven types of the iOS App Privacy answers — each: collected, not shared, required, purpose
**App functionality** (+ Account management for the first three), linked to the account:

| Play type | iOS answer |
|---|---|
| Personal info › Name | name |
| Personal info › Email address | e-mail |
| Personal info › Phone number | phone |
| Personal info › User IDs | user ID |
| Photos and videos › Photos | photos / videos (asking with a photo, product pictures) |
| App activity › Other user-generated content | other user content (messages, lists, catalogue) |
| Financial info › Purchase history | purchase history (orders, invoices) |

Android carries two things the iOS build does not, and the form must say so:

| Play type | Why | Purpose |
|---|---|---|
| App info and performance › Crash logs, Diagnostics | Firebase Crashlytics | Analytics (crash reporting); not tied to the account — no user id is set |
| Device or other IDs | Firebase installation id (Crashlytics) and the FCM push token (stored with the account only when the person turns notifications on) | App functionality |

No location, contacts, calendar, audio, files, health, web history, no tracking, no ads, nothing sold.
