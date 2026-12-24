# ADR 0007: An event written in Tempo (Phase 12)

- Status: accepted
- Date: 2026-12-04; decision 1 changed on 2026-12-24 (below, «The button's touch»)

## Context

Phase 11 (ADR 0006) gave Tempo two doors for a text the reader hands over: «Create event» in
another app's selection menu, and Share. Its brainstorm found a third, kept for later (owner, 3 Dec
2026): a field in Tempo where the reader writes "cena con Marco venerdì alle 20", or pastes what
they copied earlier, and gets the same proposal. A text that is not in any app yet (a plan made on
the phone, a date said aloud) has no selection to start from; nor has one copied from an app
whose text cannot be selected.

Phase 11 left it possible on purpose: its parser reads whatever text it is given, as often as it
is given, and its sheet is a function of a state that holds no assumption that the text came from
outside. What a field adds is a text that changes under the reader's fingers while the proposal
stands under it, and a reader who corrects the proposal while still writing.

## Decisions

1. **One sheet, a third door.** The field is Phase 11's sheet opened empty, its text at the top,
   focused, with the keyboard up. It opens from:
   - **a second launcher shortcut**, «Write event» / «Scrivi evento», beside «New event»: the
     sheet over the home screen, none of Tempo's pages under it;
   - **a long touch on the new-event button**, on Today and on the month. The touch stays what it
     is, the calendar app's new event; the long touch is said to a screen reader by its label.
     From the month, a text with a time and no date offers the day chosen there, beside today and
     tomorrow, as a touch: never taken for the reader.

   An explicit intent to the activity of ADR 0006, which is exported already: no new filter, no
   permission.

2. **Read as it is written.** The text is read after a short pause in the typing (250 ms), off the
   main thread, by Phase 11's parser; the calendar is read when the draft's date changes, as
   before. What was read is underlined in the field itself, as in Phase 11's message, wherever
   the words it was read in are still there. A pause is a coroutine's `delay`, cancelled by the
   next keystroke and by the sheet's going: no timer outlives the sheet (PLANNING.md §9).

3. **The last word is the reader's, part by part.** A value set with a chip or a picker holds
   over the words until the reader changes it again (owner, 4 Dec 2026), and writing that part
   anew is changing it again (the plan's review, the same day). A correction of the date, the
   times or the whole day remembers what the words of its part said when it was made, and holds
   while they still say it ("alle 20" made "alle ore 20" changes nothing); when the reader writes
   another value there, the words win and the correction goes, so a time typed is never ignored
   in silence. The title and the place the reader wrote stay theirs whatever the words say.
   Corrections are kept as values (a start moved and the end it carried, each its own), weighed
   against each reading, so a correction replayed never moves a value written after it.
   An end the reader set says how long the event lasts as much as when it ends: where the words
   then start the event at another time, it keeps that length and moves with the start, as a start
   moved with its chip moves it ("alle 20" ended at 22:00, then written "alle 23", ends at 01:00,
   never at 22:00 of the next day). An end the sheet carried along with a start the reader moved
   goes with that start. (The review before the merge, PLANNING.md §15, 4 Dec 2026.)

4. **Only what was shown is handed over.** A reading still waiting for its pause when «Open in
   calendar» is touched is made at once; if it changes the event, the sheet shows the new
   proposal and opens nothing, and a second touch hands it over.

5. **The clipboard only on the reader's touch.** A «Paste» chip is drawn in the empty field when
   the clipboard holds text, which Android tells from the clip's description without its content
   and without a notice. The content is read only when the chip is touched, and Android then says
   that Tempo pasted. A clip marked sensitive is not offered, nor one that holds no words (a
   file copied in a file manager, described as a list of addresses): only plain or styled text,
   whose words are pasted and never what an address in the clip points to. The field holds what
   the saved state keeps (`SAVED_LENGTH`): a longer clip is pasted as its beginning.

6. **The message goes with the event only when it is a message.** «Attach the message» is drawn
   for a text that is more than a sentence typed (a line break, or over 100 characters) or came
   by «Paste»; a short sentence typed is the event's title and times already, and nothing is
   attached.

7. **Everything else is Phase 11's**: never a guessed date, the day as it already is, the hand-off
   to the calendar app's editor, the way back checked and «Done», nothing stored, the text in no
   file and no log.

## Consequences

- No permission, no dependency, no intent filter, no background work: the data safety form of
  Phase 7 stays "no data collected, no data shared".
- `:core:domain` gains `DraftCorrection` and `WrittenText`; `FromTextViewModel` keeps
  corrections as a list beside the drafts as read; `FromTextUiState` says which door a text came
  by. A text handed over is read and corrected exactly as before.
- The launcher's shortcuts become two; Today's and the month's new-event buttons gain a long
  touch, drawn as the button they were.
- Dictation comes with the keyboard: its microphone writes in the field as in any other, with no
  permission of Tempo's.

## The button's touch (owner, 24 Dec 2026)

This changes decision 1, which left the new-event button's touch to the calendar app and gave the
field its long touch. Nobody finds a long touch on a floating button: the guide alone named it, and
the one thing no calendar app does as well was the one thing the page did not show. The two are
exchanged, on Today and on the month:

- **a touch opens the field**, with the month's chosen day at hand as before. In «When?» that day
  is now offered first, before today and tomorrow: the reader chose it. Still never taken for them;
- **a long touch opens the calendar app's new event**, as a long touch on a date of the month does;
- **under the empty field stands «Use your calendar's form»**, the same page a touch away for a
  reader who would rather fill it in. It opens where the button's touch used to (the next half
  hour, or the chosen day), and the sheet goes with it. Drawn while the field is empty and only
  then, and only where a calendar app takes a new event.

The free row and the launcher's «New event» stay the calendar app's: the first knows its time.

## Left out

- A Quick Settings tile: a `TileService` is a service, which Tempo does not run (CLAUDE.md,
  «Battery first»).
- A widget's touch: a card's touches are its doors to the day.
- Reading the clipboard as the sheet opens, or pasting by itself.
- A menu on the underlined words in the field («Change», «Not this»): a touch in a field places the
  cursor, and the reader changes the words.
