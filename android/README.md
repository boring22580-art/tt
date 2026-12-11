# المنبه (Monbeh) — Android app

Arabic alarm app: you type a command in a chat screen, the app parses the time and
the message, and at that time it rings, reads the message out loud with the phone's
Arabic text-to-speech voice, and keeps repeating it until you press إيقاف.

## What it does

- Chat screen for entering a new command (`صحيني بكرا ١٠ عشان مذاكرة`).
  The parsed time is always shown first with الوقت / التاريخ chips to correct it
  before saving, so a parse miss never silently sets a wrong alarm.
- Exact alarms through `AlarmManager.setAlarmClock`, a foreground service and a
  full-screen-intent notification, so it rings over the lock screen.
- Alarms are saved in SharedPreferences and rescheduled after reboot
  (`BOOT_COMPLETED`) and after an app update (`MY_PACKAGE_REPLACED`).
- Ringing screen: reads the message with Android TTS (ar-EG) in a loop, and can
  also loop a song you pick from the phone (`SAF`, persistable permission).
  You can also pick an image or a video from the phone to show behind the stop button.
- Voice choice: lists the Arabic TTS voices actually installed on the phone,
  plus speech rate. No celebrity or cloned voices, only system TTS voices.
- Separate history screen (السجل) keeps every command with its status
  (منتظر / رن / اتلغى), including after the alarm fires.
- Black UI throughout with a restrained gold accent, RTL.

## Signing (important for updates)

`keystore/monbeh-release.jks` is committed on purpose. Every build is signed with
this one key (alias `monbeh`, store/key password `monbeh2026`), and the
`applicationId` never changes, so a new APK installs **as an update** over the
previous one. Do not regenerate or delete this keystore: Android rejects an update
signed with a different key.

## Releasing a new version

1. Bump `versionCode` (and `versionName`) in `android/version.properties`.
2. Commit and push to `main`.
3. `.github/workflows/android-apk.yml` builds `assembleRelease` on GitHub's
   runners and attaches `monbeh-<versionCode>.apk` to the release
   `monbeh-v<versionCode>`.

Download URL shape:
`https://github.com/boring22580-art/tt/releases/download/monbeh-v<versionCode>/monbeh-<versionCode>.apk`
