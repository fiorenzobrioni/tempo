# Device check: an event written in Tempo

PLANNING.md §11, Phase 12 (step 12.5), and ADR 0007. The reader writes the event in Tempo's own
field, opened by the launcher's second shortcut («Write event» / «Scrivi evento») or by a long
touch on Today's and the month's new-event button; what was read is underlined as they type, the
proposal forms under the words, and the calendar app's editor saves it, as for a text handed over
(`from-text.md`). The tests draw every state, type into the field and send every intent; what
they cannot see is the phone: the launcher's masks and themed icons, the keyboard and its
composing word, the haptic, the clipboard's notice, the keyboard's microphone. This check records
it on the owner's phone, before the branch is merged.

It needs the branch's APK from Android CI (`claude/typed-event`, the debug build: it installs
beside the release one, as "Tempo" with the `.debug` id). No `adb` is needed: every check is
done by touch. Where a line of `adb` saves time, it is given as an aside.

## Setup

- The debug APK installed, opened once (its first start publishes the shortcuts), the calendar
  permission granted.
- A calendar app that takes a new event (Samsung Calendar or Google Calendar), and on the coming
  Friday an event at 19:30 or so, so the day's sentence has something to say.
- A password manager with any entry, for check 4.

## The checks

1. **The second shortcut.** Long press on Tempo's icon in the launcher.

   Expected: «New event» first, then «Write event» / «Scrivi evento», each with its own icon: the
   calendar page with a plus, the calendar page with a pencil, white on the app's ground, in the
   shape the launcher gives every icon (try the phone's other icon shapes, if it has any), and in
   the themed icons' colours with themed icons on. An APK of step 12.2 installed before this one
   wore «New event»'s icon twice: the new one is published again at the first start. Touch
   «Write event»: the sheet over the home screen, the keyboard up at once, the sheet's foot above
   it (as checked after 12.2, again on this APK). Drag the shortcut to the home screen: it opens
   the same.

   Aside, with `adb`, the field's door without the launcher:

   ```bash
   adb shell am start -n com.callbackdev.tempo.debug/com.callbackdev.tempo.FromTextActivity \
     -a com.callbackdev.tempo.action.WRITE_EVENT --es com.callbackdev.tempo.extra.DAY 2026-12-18
   ```

2. **The long touch.** On Today, then on the month, a long press on the new-event button (the
   plus at the bottom corner).

   Expected: the phone's haptic as the press is recognised, then the field's sheet over the page,
   empty, the keyboard up. A short touch is still the calendar app's new event, at the next half
   hour, as before. The button looks as it did (its colour, its shadow, the ripple under the
   finger, clipped to its shape). On the month, choose another day (say the 18th), long press,
   write "Cena alle 20": the proposal is on the 18th, and «When?» offers the 18th among its
   buttons when no day is written. From Today, "Cena alle 20" with no day asks «At 20:00: which
   day?».

3. **Writing.** With the phone in Italian, then in English: "Cena con Marco venerdì alle 20",
   "Dinner with Marco Friday at 8pm".

   Expected: the proposal forms under the words without a jump; the underlines follow the words
   as they are read, none on the word still being composed (the keyboard's own underline only).
   Correct the time on its chip (20:30), type more words after the text: the 20:30 stays. Then
   rewrite "alle 20" as "alle 21": the words win, 21:00, underlined again.

   **3b.** Type "alle 20" and touch «Open in calendar» at once, before the pause: the calendar app
   opens at 20:00, or the sheet shows 20:00 and waits for a second touch; never 14:00 or the time
   before the last keystroke. In the calendar app's editor, turn the phone, then save: on the way
   back, «Done».

4. **Paste.** Copy a text from any app, open the field.

   Expected: «Paste» / «Incolla» beside the field; touch it: the text in the field, and Android's
   notice that Tempo read the clipboard, then and only then (not on opening the sheet, not while
   typing). With nothing copied: no «Paste». With a password copied from the password manager:
   no «Paste» either. «Paste» goes as soon as a character is typed.

5. **The keyboard's microphone.** The microphone key of the keyboard, "cena con Marco venerdì
   alle venti".

   Expected: the words in the field as the keyboard writes them, read as typed words are. The
   dictation is the keyboard's: Tempo asks for no microphone.

6. **A long text.** Paste a message of several lines (one of `from-text.md`'s, text 1).

   Expected: «Attach the message» appears, as for a text handed over; on, the text in the event's
   notes in the calendar app's editor; off, no notes. A short line written by hand never offers it.

7. **Saved.** Save the event in the calendar app.

   Expected: back on the sheet, «Done» with the event as saved, and «Write another» / «Scrivine
   un altro»: the field empty again, the keyboard up. From Today (check 2), close the sheet after
   saving: the event made is brought into view on Today and glows once, as after the calendar
   app's own new event. The same on the month, on its day.

8. **TalkBack.** With TalkBack on: the field, then the new-event button on Today and the month.

   Expected: the field read as «The event, in your words» / «L’evento, a parole tue», the day's
   sentence announced once the date is understood (after the typing's own echo), the chips not
   chattering while typing. On the button: "New event, button, double-tap and hold to write an
   event" (or the phone's words for it; in Italian «Scrivi un evento»), and the hold opens the
   field. If a way to run the Open box is found, the same there. Write anything read twice, out
   of order or not at all.

## Record

One line for each check: what was seen where it differs from what is expected, with the phone,
the launcher and the keyboard (name and version). The result goes into PLANNING.md §15, with the
phase's pull request.
