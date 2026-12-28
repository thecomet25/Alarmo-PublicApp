# Alarmo

A personal, no-fluff alarm clock for Android: alarms, a math wake-up mission, and settings. Nothing else.
No sleep tracking, no "morning" feed, no reports, no ads, no accounts. The only network use is a check, every few hours,
for a newer build on GitHub (it asks GitHub for the latest build number; nothing about you or your alarms is sent).

It's an original app, written from scratch, with a familiar layout: an Alarm tab and a Settings tab.

## Features

**Alarm tab**
- "Next alarm in …" countdown (to the second in the last two minutes)
- Alarm cards with repeat days, a big time, label, math icon and on/off switch
- ⋮ menu: Delete, Preview, Skip once (or Cancel skip), Duplicate
- The + button opens **Quick alarm** or **Alarm**
- Quick alarm: tap +1 / +5 / +10 / +15 / +30 min or +1 hour (up to 24 h), and it rings exactly that long
  from now. It remembers your last sound, volume and vibration, can't be edited, and deletes itself after ringing
- A banner warns if a permission alarms need has been switched off
- When a newer build is out, a card offers it with a Download button; after updating, "What's new" shows once
- Linked alarms (Settings › Advanced, off by default): ⋮ › Link to alarm above joins alarms into a group shown
  indented under its first alarm, with a tag to fold them away. Moving one moves it and the ones after it by the same
  amount; whichever ends up earliest leads. Linked alarms repeat with the first; switches, skip once, sound and snooze
  stay their own

**Alarm editor**
- Alarm name
- Rolling hour / minute / AM-PM wheels that carry over like a clock (59 → 00 moves the hour, 11 → 12 flips AM/PM)
- Repeat days with an "Every day" shortcut; no days = rings once, then turns off
- Math mission: Easy (single digits) or Normal (double digits), optional subtraction (never negative), 1–10 problems
- Sound: your phone's alarm sounds, or any audio file; preview button
- Per-alarm volume (0 = silent, vibrate only) and vibration
- Gentle wake-up (volume ramps up over 10 s – 5 min)

**Ringing**
- Takes over the screen, even over the lock screen or while you're using the phone ("Appear on top")
- Opening Alarmo while an alarm is ringing goes straight to it, and pressing Home or the app switcher brings it right back
- "Start Mission" mutes the alarm while you solve (up to a limit), with a keypad and an idle timer;
  stop answering and the alarm comes back
- Without a mission, one "Dismiss" tap stops it
- Optional per-alarm snooze: 1 to 30 minutes, 1 to 5 times; a math alarm skips the math until it rings again (quick alarms never snooze)
- Survives restarts: alarms are set again before the phone is first unlocked, and an alarm that was due
  during the restart rings as soon as the phone is back up

**Look**
- Light and dark themes (dark by default, or match the phone), with a black & white, orange, pink or rainbow unicorn accent (faint unicorn silhouettes in the background), or any custom color from a color wheel
- Outline icons, Inter typeface (SIL Open Font License, see `licenses/`)

**Settings tab**
- Default settings for new alarms (sound, volume, vibration, gentle wake-up, mission)
- Advanced: next-alarm notification, auto dismiss, mute during mission + limit, mission idle timeout
- Permissions checklist: notifications, exact alarms, full-screen alarm, appear on top, battery optimization

## Install on your phone

Every push to `main` builds a signed APK and attaches it to a release named **Alarmo build N**
(see *Releases*).

1. On the phone, open [the latest build](../../releases/latest/download/Alarmo.apk) to download it
   (or pick one from *Releases*; take `Alarmo.apk`, not the `.aab`).
2. Open it. Android asks to allow installs from your browser or files app the first time, and
   Google Play Protect may offer to scan it, since it doesn't come from the Play Store.
3. Open Alarmo → Settings → **Permissions** and fix anything that isn't green.
   On Samsung, also check *Settings › Battery › Background usage limits* and keep Alarmo out of
   "Sleeping apps" / "Deep sleeping apps".

New versions install over old ones and keep your alarms. Android switches the full-screen alarm
permission off after each update; the banner on the alarm list will tell you.

## Build locally

Requires JDK 17+ and the Android SDK (platform 36). Without the official signing key, builds are signed
with the debug key: they run fine, but can't install over an official release. Run `./gradlew recordPaparazziDebug -Pscreenshots` to render every screen, light and dark, into `app/src/test/snapshots/images/`.

```
./gradlew testDebugUnitTest assembleRelease
```

The APK is at `app/build/outputs/apk/release/app-release.apk`.

## Layout

```
app/src/main/java/com/alarmo/
  data/    Alarm model, JSON-file storage, app settings
  alarm/   Scheduling (AlarmManager.setAlarmClock), ringing service, notifications, math problems
  ring/    The full-screen ringing + mission screen
  ui/      Alarm list, editor, mission sheet, settings, reliability checklist
```
