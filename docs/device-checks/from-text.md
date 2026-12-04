# Device check: from a text to an event

PLANNING.md §11, Phase 11 (step 11.7), and ADR 0006. A reader hands Tempo a text through one of
two doors («Create event» in an app's text selection menu, and Share); a sheet over that app
proposes the event read in it; the calendar app's editor saves it; back on the sheet, Tempo finds
the event saved and says so. The tests draw every state and send every intent; what they cannot
see is what other apps do: which of them show the menu's line, what the calendar apps make of
the event handed over, which task the sheet opens in and where Back leads. This check records
it on the owner's phone, before the branch is merged.

It needs the branch's APK from Android CI (`claude/from-text`, the debug build: it installs
beside the release one, as "Tempo" with the `.debug` id). No `adb` is needed: every check is
done by touch. Where a line of `adb` saves time, it is given as an aside.

## Setup

- The debug APK installed, opened once, the calendar permission granted.
- Samsung Calendar and Google Calendar both installed; for check 3, try each as the app that
  takes the new event (the phone asks which, or the default is changed in the system settings).
- The texts below sent to yourself, in Messages and in WhatsApp, and one of them as an email
  with a subject. They are the corpus's shapes; any real message of yours does as well.

  1. `Gentile assistito, si conferma la prenotazione della prestazione VISITA CARDIOLOGICA per il
     giorno 12/12/2026 alle ore 10:30 presso Poliambulatorio San Luca, Via Roma 3.`
  2. `Your appointment: Cardiology visit on 12 December 2026 at 10:30 at San Luca Medical Centre,
     3 Roma Street.`
  3. `Ci vediamo venerdì alle 18 da Mario?`
  4. `Dentist 3/4 at 5pm` (a date of figures alone: the phone's region decides)
  5. `Gita scolastica il 12 dicembre` (a whole day)
  6. `Prima visita il 15/1 alle 9, controllo il 22/1 alle 9.` (two appointments)
  7. `Chiamami quando puoi, grazie!` (no date)
  8. An email with the subject `Bilancio di fine anno` and the body `Ci vediamo il 12/12 alle 10
     in sede.`

## The checks

1. **The two doors.** In Messages (Samsung's and Google's), WhatsApp, Gmail and Chrome: select
   a text, open the selection menu (its overflow, the three dots, if the line is not in the first
   row), touch «Crea evento» / «Create event». Then, from the same apps: Share, and Tempo in the
   share sheet.

   Expected: the line is there in every app that shows the system's selection menu, and the
   sheet comes up over that app, which stays visible behind it. An app that draws a menu of its
   own may leave the line out (some chat apps do for a whole message, and show it for a selection
   inside the message's text): write which. Share → Tempo from Gmail (text 8) proposes the
   subject as the title; from the other apps the title is read in the text. A share of a picture
   or of a file does not offer Tempo at all.

   Aside, with `adb`, the two doors without another app:

   ```bash
   adb shell am start -n com.callbackdev.tempo.debug/com.callbackdev.tempo.FromTextActivity \
     -a android.intent.action.SEND -t text/plain \
     --es android.intent.extra.TEXT "Ci vediamo il 12/12 alle 10 in sede." \
     --es android.intent.extra.SUBJECT "Bilancio di fine anno"
   adb shell am start -n com.callbackdev.tempo.debug/com.callbackdev.tempo.FromTextActivity \
     -a android.intent.action.PROCESS_TEXT -t text/plain \
     --es android.intent.extra.PROCESS_TEXT "Dentist on Friday at 3pm"
   ```

2. **The proposal.** Each text above, with the phone in Italian and then in English (the
   system's language; and once with Tempo alone set to the other one, in the system's per-app
   language).

   Expected: Italian and English texts are read alike whatever the phone speaks. Text 1 and 2:
   the title, 12 December 2026, 10:30, the place, and what the day already holds. Text 3: the
   coming Friday at 18:00, the title in the text's own words. Text 4: with the phone's region
   Italy or the United Kingdom, 3 April, and "Or: 4 March" offered under it; with the region the
   United States, 4 March and the other offered; Tempo's own language changes nothing here. Text
   5: a whole day, «Add a time» in place of the times. Text 6: "1 of 2" and the way to the other.
   Text 7: "I couldn't find a date in this text." and «Choose a date». Never a date that the text
   does not say.

3. **The hand-off.** «Open in calendar» on text 1, to Samsung Calendar and then to Google
   Calendar (and to any other calendar app on the phone).

   Expected: the app's new-event page with the title, the date, the start and the end, the place
   and, with «Attach the message» on, the message in the notes; with the switch off, no notes.
   Nothing is saved until the reader saves it there.

   **The whole day** (text 5), on each app: the editor shows 12 December, marked all day, **one
   day long**. If an app shows **the day before**, or **two days** (12 and 13 December), write
   which app and which of the two: the times handed over are the `atStartOfDay(zone)` pair in
   `CalendarIntents.insert` (`:core:calendar`), one line to turn to `ZoneOffset.UTC` (PLANNING.md
   §4.7, «A whole day handed over»; §15, «Step 11.3 built»). If the two apps disagree, that is a
   question for the owner, not a line to change.

4. **The way back.**

   - Save the event in the calendar app. Expected: the calendar app closes onto the sheet, which
     now says "Done: it's in your calendar." / "Fatto: è nel tuo calendario." with the event **as
     saved** (change the title or the time in the editor before saving: the sheet shows the
     editor's, not its own proposal), «See in calendar» and «Done» / «Fine». «See in calendar»
     opens that event's page. If the sheet still shows the proposal for a moment and then turns
     to «Done», that is the calendar app writing a moment after its page closed: write how long.
     If it never turns (more than a minute), write which app: Tempo looks for a minute. Do this
     once with the phone asking which calendar app to use ("Open with", no default set) and once
     with a default: the sheet takes the first time it is back in front as the return, and the
     chooser must not count as one.
   - Leave the editor without saving (Back, discard). Expected: the proposal again, as it was,
     with the corrections made before; nothing said.
   - With text 6, save the first. Expected: «Done», and under it "There's another appointment in
     the message." with «Propose it», which shows the second.
   - **Back, and the tasks.** From the sheet opened by the selection menu, Back (and «Cancel»,
     and a touch outside the sheet): expected, the app the text came from, the selection as it
     was. From the sheet opened by Share: the same app, on the page it was showing. From «Done»,
     the same. In no case Tempo's Today, and the launcher only if the other app was closed
     meanwhile. Also: with the calendar app's editor open over the sheet, open the recents and
     come back to the editor; save; the sheet is still under it.
   - Rotate the phone with the sheet up, corrected: the corrections stay. Touch «Add a place»,
     rotate before writing: the field is still there. Back from the editor with the event saved,
     rotate on «Done»: it still says «Done».

5. **The recents.** With the sheet up over a message, open the recents.

   Expected: opened from the selection menu, the sheet is part of the other app's card (it
   lives in that app's task), and that card is drawn blank, in the app's colours, while the
   sheet is on top of it; opened from Share, there is no card for it. In neither does a
   thumbnail show the sheet with the message's text in it: write what each card shows.

6. **Without the permission.** Take the calendar permission away from the debug build (system
   settings), then text 1 through a door.

   Expected: the proposal as before, "Tempo can't read your calendar, so it can't show this day."
   in place of the day's sentence, and «Open in calendar» still there. After saving, the sheet
   shows the proposal again and says nothing: without the permission Tempo cannot look.

7. **TalkBack.** The sheet read from the top with TalkBack on.

   Expected: the title's field, the date and the times as buttons that say what they hold, the
   two switches saying on or off, the day's sentence, the notes, and each underlined part of the
   message with its name ("Date: 12/12/2026"). «Done» is announced by itself when the sheet
   turns to it. Write anything read twice, out of order or not at all.

8. **The cold start.** Force-stop the debug build (system settings), then «Create event» from a
   selection.

   Expected: the sheet is there at once, as fast as it is with Tempo already running, with no
   blank or white frame before it. (Nothing of Tempo's own start waits on the main thread on
   this path: PLANNING.md §15, «Step 11.5 built».) If there is a pause one can count, write it.

## Record

For each app tried (name and version), one line for each check: what was seen where it differs
from what is expected. The result goes into PLANNING.md §15, with the phase's pull request.
