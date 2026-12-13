# Prefix Call Blocker

Android app that auto-rejects incoming calls whose number starts with a prefix you choose
(e.g. `140` telemarketing numbers in India, a foreign country code like `+92`, etc.).

Uses Android's official `CallScreeningService` API, so no root and no default-dialer change needed.

## Build & install
1. Open this folder in Android Studio (Ladybug or newer) and let Gradle sync.
2. Plug in your phone (USB debugging on) and press Run, or Build > Build APK(s).
3. Open the app and tap **Set as call screening app**, then pick it in the system dialog.
4. Add prefixes. Use the **Test a number** box to check matching.

Requires Android 10 (API 29) or newer.

## How prefix matching works
- `140` or `0140` matches the national number: `+91 140…`, `0140…`, `140…`.
- `+92` (with a plus) matches the full international number only.
- Spaces, dashes and brackets are ignored. Set your country code in the app (defaults to 91).

## Notes
- Blocked calls are rejected before ringing, kept in the system call log, and listed in the app.
- On Android 11+, the system may skip screening for numbers saved in your contacts.
- Only one app can hold the call-screening role at a time (e.g. Truecaller may hold it).


### I literally wrote create a call blocking app which blocks with certain prefix to claude, then gave some suggestions and also gave it some domain access and it build the app for me too. I have no experience in mobile development and don't wanna learn it too right now.
