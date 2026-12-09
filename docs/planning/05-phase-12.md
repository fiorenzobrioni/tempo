# PLANNING, archive 05: an event written in Tempo, and the 1.2.0, 4 to 9 December 2026

> Frozen on 9 Dec 2026: a closed period of the log, moved here from `PLANNING.md` without
> changing a line. Not edited. The living plan is [`PLANNING.md`](../../PLANNING.md); the index
> of every title is [`README.md`](README.md). Here is the phase the period closed (§11: Phase 12,
> an event written in Tempo, ADR 0007; no box of it left open) and §15's log from 4 to 9 Dec 2026:
> Phase 12 from the owner's answers to its checks on the phone, the reviews before and after its
> merge, «At a glance»'s date as the card's label, and the 1.2.0 made ready to tag, with four
> checks on the phone closed by the owner.

---

## 11. Delivery phases

Each phase ends with a merged PR, green CI and its acceptance criteria met. Phases 1 and 4 need **testing on a physical device** with real accounts: an emulator's calendar has no sync and no second calendar app.

### Phase 12 — An event written in Tempo (owner, 3 Dec 2026; planned on 4 Dec 2026)

The third door of Phase 11's brainstorm (owner, 3 Dec 2026: "poter inserire un testo a mano o
copiato in precedenza mi sembra una bella aggiunta… un fast insert direttamente da una casella di
testo"). Phase 11's sheet opened empty, with a field at its top and the keyboard up: the reader
writes "cena con Marco venerdì alle 20", or pastes what they copied, and the proposal forms under
the words as they are typed, read by Phase 11's parser, with what the day already holds, the
corrections, the hand-off to the calendar app and «Done» as Phase 11 built them. It opens from a
second launcher shortcut, «Write an event», and from a long touch on the new-event button of Today
and of the month. The decisions and their reasons are in ADR 0007 and in §15, «An event written in
Tempo: the owner's answers» (4 Dec 2026), which also lists what the plan decided beyond the
owner's four answers, for the owner to overturn.

**How a step is worked.** One step is one session's work, on the phase's branch,
`claude/typed-event` (created from `main` by step 12.0, used by every step after it). A session
starts by reading: this preamble and its own step; ADR 0007, then ADR 0006; §15's entry of 4 Dec
2026; the entry «Step 12.N built» of every step before it (what the previous one left, the API as
it stands). The sheet, the parser and their tests as Phase 11 built them are in archive 04
(`docs/planning/04-phase-11.md`): its §15 entries «Step 11.4 built» and «Step 11.5 built» are read
before 12.1 and 12.2, found by their line in `docs/planning/README.md`, never by loading the file
whole. Domain tests are written first, for anything that decides a value of the draft or a
sentence. A step ends with `spotlessApply`, then `test`, `:app:lintDebug` and
`:app:checkForbiddenPermissions` green (each its own Gradle run where the memory notes say so), its
screenshots looked at, its box ticked here with one line ("Built on <date>: … in §15, «Step 12.N
built»"), that §15 entry written (what was built, what was measured, what changed from this plan
and why, what the next step finds), the living sections it touched (§2, §4.8, §5, §8, §10,
CLAUDE.md's module table) changed in place, and one local commit, "Step 12.N: <the step's title>".
No push unless the owner asks.

**The phase's rules** (Phase 11's, which every step keeps, with what a field adds; a step that
cannot keep one is stopped and asked):

- No permission and no dependency: the merged manifest's `<uses-permission>` list is the same as
  `main`'s (compared in 12.3's entry). No new intent filter either: the field's door is an
  explicit intent to the activity Phase 11 exported.
- The text is the reader's: held in memory and in the sheet's saved state, never in DataStore,
  never in a file, never in a log line (debug included), never in an exception's message.
- Never a guessed date (ADR 0006, decision 4). A date the reader touches is not a guess: the
  month's chosen day is offered, never taken.
- Nothing runs until the reader opens a door. The text is read after a pause in the typing
  (`TYPING_PAUSE`, 250 ms: a `delay` inside the reading's own coroutine, cancelled by the next
  keystroke and by the sheet's going; no alarm, no work, no timer that outlives the sheet), and
  the calendar is read only when the draft's date changes, as Phase 11 reads it (§9).
- The clipboard is read on the reader's touch of «Paste» and at no other moment. Whether it holds
  a text is asked of its description (`ClipboardManager.getPrimaryClipDescription()`: its kinds,
  never its content; Android shows no notice for it), only while the field is empty and the sheet
  has the window's focus (Android gives the clipboard to no other app). A clip marked sensitive
  (`ClipDescription.EXTRA_IS_SENSITIVE`: a password a password manager copied) is not offered.
- The last word is the reader's, part by part (owner, 4 Dec 2026, answer 4 as refined by the
  plan's review the same day). A correction of the date, the times or the whole day holds while
  the words of its part still say what they said when it was made; when the reader writes that
  part anew, the words win and the correction goes. The title and the place the reader wrote stay
  theirs whatever the words say. Nothing is ignored in silence: a value corrected is not
  underlined, and words that take over are underlined again.
- The sheet hands over only what it has shown: a reading still waiting for its pause when «Open
  in calendar» is touched is made at once, and if it changes what the event would be, the sheet
  shows the new proposal and opens nothing.
- Every string in English and Italian; dates and times through the locale's patterns
  (`DateTimeText`), never a fixed order. The new-event colour is the scheme's second one, as
  `NewEventButton`'s: the accent stays "now".
- No service: a Quick Settings tile was weighed and is out (a `TileService` is a service;
  CLAUDE.md, «Battery first»). No widget touch either: a card's touches are its doors to the day.

- [x] **12.0 The plan in detail, and the owner's answers** (4 Dec 2026). The four questions
  asked and answered (all four proposals, §15, «An event written in Tempo: the owner's
  answers»); archive 04 made, after PR #39's merge; ADR 0007; VISION (System surfaces, the idea
  moved from the post-1.0 list); this plan, which divides the outline's step 12.1 in two (the
  reading as the reader types, then the field) and so numbers the steps after it one higher.
  Reviewed the same day at the owner's request, and corrected in five points (§15, «Phase 12's
  plan reviewed: five corrections»): the hand-off of a reading still pending, a text given again
  unchanged, the last word part by part, the field's layout under the keyboard, and a check on
  the phone after 12.2.

- [x] **12.1 Reading as the reader types** (`:core:domain`, `:feature:fromtext`'s view model; no
  screen). The sheet draws as before; the view model learns a text that changes.
  Built on 4 Dec 2026: `CorrectedDraft` and `DraftCorrection`, `WrittenText`, the view model's
  field and their tests; what changed from this plan (a class in place of `corrected(…)`, real
  time in the view model's tests) and what 12.2 finds in §15, «Step 12.1 built».
  - **The corrections, kept as what they are** (`:core:domain`, `text/DraftCorrection.kt`). Today
    a correction changes the draft in place (`DraftEdit.withDate`, …), so a new reading of the text
    could only start from nothing. A `DraftCorrection`, sealed: `Title(text)`, `Place(text)`,
    `Date(date, over)`, `Start(time, over)`, `End(time, over)`, `WholeDay(on, over)`,
    `Drop(part, over)`. `over` is what the reading said of that part when the correction was made,
    as read and before any correction (the date read, the start read, the end read, the start read
    for the whole day; null where the text said none of it): the words the correction answered.
    A correction is a value, never a movement: where the sheet's `withStart` carries the end along
    (a start moved on a draft with both), the end it carried is recorded too, as its own
    `End(time, over = the end read)`; so a start applied again never moves an end written after
    it. «Or: Fri 13 Dec» (`choose(index)`) is recorded as `Date(that date, over)`: an index means
    nothing to another reading. What a reading draws in the field is what the draft still says
    (`marks()`): a value the reader set by hand stands nowhere in the text (`Chosen.span` null)
    and so is not underlined, which tells the reader at a glance which words still count.
  - **The rule for a text that changes**: `DraftEdit.corrected(read: DraftEdit, by:
    List<DraftCorrection>): Corrected(draft, kept)`, pure. Each correction, in its order, is
    weighed against the new reading (`read`, as the parser gives it): `Title` and `Place` are
    always applied (the reader's own words for them, whatever the text says now); the others are
    applied while the new reading says of their part what `over` says (the same value, however
    it is written: "alle 20" made "alle ore 20" changes nothing), and otherwise dropped, for good:
    the reader wrote that part anew, and their last word is the words (owner, 4 Dec 2026). Applied
    means set as a value (a start set does not carry the end: `withStart`'s carrying is the
    sheet's gesture, recorded as above, not a rule of the replay). `kept` is the list less what
    was dropped, which the view model keeps for the next reading. A correction of a draft that the
    new text no longer has (two appointments typed, then the second erased) goes with it.
    `Drop(part)` is weighed as the others, but only Phase 11's message offers it (its menu); the
    field has no menu: the reader changes the words. For a text handed over, which never changes,
    every `over` holds and every correction is applied, as today.
  - **The text, measured** (`:core:domain`, `text/WrittenText.kt`): `WrittenText.isMessage(text,
    pasted): Boolean`, true when the text came by «Paste», holds a line break, or is longer than
    `SENTENCE_LENGTH` (100 characters): what is more than a sentence typed, which is when «Attach
    the message» is drawn (owner, 4 Dec 2026, question 3). Under it, a short sentence typed is the
    event's title and times already, and nothing is attached.
  - **The view model** (`FromTextViewModel`): its `Reading` keeps the drafts as read and, beside
    them, each draft's corrections (`List<List<DraftCorrection>>`); the draft on screen is the one
    read with its corrections applied. Every `set…` records a correction in place of changing the
    draft. For a handed text the result is the same as today's, and Phase 11's tests pass
    unchanged but for `leaving`'s new argument (below): that is this refactor's proof. New:
    - `write(day: LocalDate?, order: NumericDateOrder)`, called once by the activity for the
      field's door (as `start` is for the other two): an empty text, the `written` door in the
      state, and `day`, the date the month had chosen (null from the shortcut and from Today).
    - `type(text: String, pasted: Boolean = false)`: the field's text, at each change. **The text
      it already has is no change**: the same text given again (the field's flow emits its text
      anew when the sheet is drawn again, after a rotation, after the process came back) does
      nothing at all, so the reader away in the calendar app is still looked for when they come
      back, and «Done» comes as it should. A text that differs is read after `TYPING_PAUSE` (the
      next call cancels a pending one), off the main thread, as `load` reads; the corrections are
      weighed against it (above); the drafts found saved (`Done`) and the reader away
      (`awaiting`) belong to the old text and go. `pasted` stays true once a paste came, until the
      field is emptied.
    - `leaving()` becomes `suspend fun leaving(shown: FilledEvent): FilledEvent?`. **A reading
      still waiting for its pause is made at once** (the pause cancelled, the reading awaited):
      "alle 20" typed and «Open in calendar» touched 100 ms later must not hand over the "alle 2"
      the sheet was still showing. Then: if the event as it now stands is `shown`, the one the
      sheet drew under the reader's finger, the dates around it are read as now and it is
      returned, and the caller opens it; if the reading changed it (its date, its times, its
      title or its place), null: nothing opens, and the sheet draws the new proposal, which the
      reader confirms with a second touch. The sheet never hands over what it has not shown.
      `FromTextRoute` opens what `leaving` returns, not what it was given.
    - `clear()`: «Write another» (12.2): the text, the corrections and what was saved, gone; the
      door and its `day` stay.
    - The saved state keeps the field's door, its `day`, the text (as now: `KEY_TEXT`, under
      `SAVED_LENGTH`) and `pasted`; the corrections are not kept there, as Phase 11's are not (a
      process put away and brought back reads the text again from nothing: said in the entry).
  - **The state** (`FromTextUiState`): every state gains `written: Written?`, null for a text
    handed over, else `Written(day: LocalDate?, attachable: Boolean)` (`attachable` is
    `WrittenText.isMessage`). An empty field is `NoDate` with an empty text: the sheet draws the
    field and nothing under it. `Proposal.filled` attaches the text only where `attach` is on and,
    for the field, `attachable` too.
  - **Tests first** (`DraftCorrectionTest`, `WrittenTextTest`), each case named for what the reader
    did:
    - the text unchanged: every correction applied, in its order (a start, then an end; an end,
      then a start), as Phase 11's sheet gives today;
    - "alle 20", the start corrected to 20:30, then " da Luca" typed: 20:30 kept (its part says
      20:00 still), the place read;
    - "alle 20", corrected to 20:30, then "alle 20" rewritten "alle 21": 21:00, underlined, the
      correction dropped; and "alle 20" rewritten "alle ore 20": 20:30 kept;
    - "alle 20", corrected to 20:30, then " fino alle 22" typed: 20:30 to 22:00 (the start set
      as a value moves no end);
    - "dalle 20 alle 22", the start moved to 20:30 (the end carried to 22:30, recorded as its
      own), then "alle 22" rewritten "alle 23": 20:30 to 23:00;
    - no time in the text, a time added by the chip (`over` null), then words typed with no time:
      kept; then "alle 21" typed: the words win;
    - the whole day set over a timed text, then the time rewritten: timed again, at the new time;
    - a date picked among the alternatives, then the text's date rewritten: the new date, its own
      alternatives;
    - the title and the place corrected, then the words that made them rewritten: the reader's
      title and place kept;
    - a correction for the second draft when the text loses it;
    - `WrittenText`: the measure at 100 and 101 characters, with a line break, with a paste.

    `FromTextViewModelTest`, in virtual time (`runTest`, `advanceTimeBy`): nothing read before the
    pause, one read after a burst of keystrokes; "cena con Marco venerdì alle 20" typed a word at
    a time gives the dinner, Friday, 20:00; the cases above through `type` and the `set…`
    functions; an empty field, then "domani" (a date, all day); the field emptied: `NoDate`,
    empty, `pasted` false; the calendar read once for a date that stays the same through many
    keystrokes (a counting fake source); `clear()`; the door, the day, the text and `pasted` back
    from the saved state. **The two hazards the review found**: "alle 2" read, "alle 20" typed and
    `leaving` called before the pause: null, nothing handed over, the state showing 20:00, and a
    second `leaving` returning the 20:00 event; `leaving` with the event shown and no reading
    pending: that event. And the event handed over, the same text given again by `type` (the
    rotation's emit) while the reader is away, the event added to the fake source, `reread`:
    `Done`. Every Phase 11 test of the view model green, changed only where it calls `leaving`.

- [x] **12.2 The field in the sheet** (`:feature:fromtext`, `:core:designsystem`; in `:app`, the
  door and the shortcut the check on the phone needs, last bullet).
  Built on 4 Dec 2026: the field with its underlines, «Paste», the written proposal's order, «Write
  another», the activity's door and «Write event»; what changed from this plan (no fallback needed
  for the marks, no `imePadding`, the place's field in place of «Add a place») and what 12.3 finds
  in §15, «Step 12.2 built». The owner's check on the phone is next, before 12.3.
  - **The field**: Material 3's `OutlinedTextField` on a `TextFieldState` (the state-based field of
    the Compose in the catalog, foundation 1.12), at the sheet's top under the header «Write an
    event», two lines high to start and growing to five, then scrolling inside itself (a sentence
    takes one or two; the room under it is the proposal's, below);
    `bodyLarge`; sentences capitalised; the keyboard's action «Done» closes the keyboard, so the
    proposal shows whole (never opens the calendar app: a key pressed by mistake hands nothing
    over). Focused as the sheet comes up, the keyboard with it (`FocusRequester` and the
    `SoftwareKeyboardController` once the sheet has settled). The field's text is the field's
    own (`rememberTextFieldState`, kept across a rotation), sent to `type` as it changes
    (`snapshotFlow`); what the view model reads is never written back into the field, so the
    cursor and the keyboard's composition are never disturbed.
  - **The underlines in the field**: what was read, underlined as Phase 11's message is (the scheme's
    second colour, `FontWeight.Medium`, `TextDecoration.Underline`), drawn by an
    `OutputTransformation` (`TextFieldBuffer.addStyle`, which styles and changes no character).
    The spans belong to the text that was read: a mark is drawn only where the field's text, up to
    the mark's end, is still that text, so typing at the end keeps the earlier marks and an edit
    before a mark hides it until the next reading. The word the keyboard is still composing (the
    state's composition range) is not underlined by Tempo: the keyboard draws its own line there,
    and two lines on one word read as a fault. No menu on a mark: a touch in the field puts the
    cursor there, as in every field. **Built first in the step, and pinned by a test before the
    rest**: the transformation reads the marks from snapshot state, and the field must draw them
    again when a reading changes them under a text that did not change (the pause ends after the
    last keystroke). If foundation 1.12 does not run the transformation again on that read, the
    marks go into the transformation's own state keyed by the text, and the entry says which.
  - **Under the empty field**: the example as its placeholder, «Cena con Marco venerdì alle 20» /
    "Dinner with Marco Friday at 8pm"; one quiet line, «Tempo reads the day, the time and the
    place. Nothing is kept.» / «Tempo legge il giorno, l'ora e il luogo. Non conserva nulla.»;
    and «Paste» / «Incolla» (an `AssistChip` with a new `TempoIcons.Paste`, the clipboard drawn in
    the icons' stroke), drawn only when the clipboard's description says it holds text (rules
    above), followed while the sheet is up (`addPrimaryClipChangedListener`, added on resume and
    removed on pause). Its touch reads the clip (`coerceToText`), puts it in the field with the
    cursor at its end, and calls `type(text, pasted = true)`; the keyboard stays.
  - **Under words with no date yet** (`NoDate` with a text, `written`): the title read, quiet, and
    «When? Write it, or choose:» / «Quando? Scrivilo, o scegli:» with Phase 11's buttons as
    `FilledTonalButton`s: «Today», «Tomorrow», the month's day where it is neither («Thu 10 Dec»,
    `DateTimeText`'s short date; its screen reader label the full date) and «Choose a date» (the
    picker opening on the month's day, or on today). Each is a `Date` correction: the words stay
    as the reader wrote them. With a time read and no date, the sentence says it: «At 20:00: which
    day? Write it, or choose:» / «Alle 20:00: che giorno? Scrivilo, o scegli:». Never Phase 11's
    «I couldn't find a date in this text.» under a field being written: it is not finished.
  - **Under a date, in the order a reader with the keyboard up needs it.** With the keyboard up, a
    phone leaves the sheet about 350 to 400 dp; Phase 11's order (the title field first, then the
    chips, all day, the place, and the day's sentence last) would put the day's sentence, the
    reason to write here rather than in the calendar app, under the keyboard, and set a second
    text field right under the one being typed in. For a written text the proposal is ordered:
    1. the date and the times as chips, with «Or: …» (Phase 11's `DateAndTimes` row, without its
       switch);
    2. the day's sentence and the notes (Phase 11's `Day`);
    3. then, under them, what is changed less often: the title field (filled with the title read,
       labelled «Title»), «All day», the place, «Attach the message» where `written.attachable`.

    Header, field, chips, sentence and foot fit the room the keyboard leaves on a phone; the rest
    is a scroll away, and the keyboard's «Done» shows it whole. No «From the message» block: the
    field is the message, underlined in place. A text handed over keeps Phase 11's order: the
    reader there reads the message, and has no keyboard up. The foot, «Cancel» and «Open in
    calendar», stays above the keyboard (`imePadding` on the sheet's content).
  - **How it forms**: the proposal grows under the field (`animateContentSize` with the theme's
    springs, its parts fading in with `TempoMotion.effects`; a plain fade under reduced motion),
    never a jump; the sheet stays expanded (`skipPartiallyExpanded`, as now) and is never taller
    than the window less the keyboard.
  - **«Done» for the field**: Phase 11's, with «Write another» / «Scrivine un altro» (a
    `TextButton` beside «Done»; `clear()`, the field focused again, the keyboard up): several
    events written one after another without leaving the sheet.
  - **What a screen reader hears**: the field labelled «The event, in your words» / «L'evento, a
    parole tue» (the words of the guide's chapter, 12.4); the day's sentence keeps its polite live
    region, so a blind reader hears "That day is free." once the date is understood, after their
    own typing echo; no other live region while typing (the chips would chatter at each pause).
  - **Tests** (`FromTextScreenTest`, from states, the field's added to Phase 11's): the empty field
    with and without «Paste»; the field with marks, and a mark hidden for a text edited before it;
    the marks drawn again when the state's marks change and the text does not; the composing word
    not underlined; `NoDate` written, with the month's day and without it, with a time and
    without; the proposal written, short (no switch) and long (the switch), in its order; «Done»
    with «Write another»; `assertAccessible()`, `walkPage()` at twice the text size, on an open
    foldable and on a phone on its side; the screenshots in both themes, looked at. **The room
    under the keyboard**: the sheet drawn in a window 411 dp wide and 400 dp high (a phone's
    height less its keyboard; Robolectric draws no keyboard, so the window stands for it), "Cena
    con Marco venerdì alle 20" in the field and a day with an event that evening: the field, the
    chips, the day's sentence and «Open in calendar» on screen with nothing scrolled; the same at
    360 dp wide. A Robolectric test of «Paste» with a `ClipboardManager` holding a text, an empty
    one, and a sensitive one. `ContrastTest` gains nothing if the underline's pairing is Phase
    11's (it is the same ink on the same ground).
  - **The field on the phone, before the doors** (owner, 4 Dec 2026, the plan's review). How a
    `ModalBottomSheet` lives with the keyboard (the sheet's height as the keyboard rises, the foot
    above it, no jump as the proposal grows) is what no test here can see, and the riskiest part
    of the phase. So the field must be reachable on the phone at 12.2's end, and the owner's phone
    is on no adb: 12.2 brings forward from 12.3 the activity's door (the `WRITE_EVENT` action,
    the `Door`, `write`) and the second launcher shortcut, the shortcut wearing «New event»'s
    icon until 12.3 draws its own; with their tests (`FromTextActivityTest`: the action gives the
    view model `write`, and the sheet opens empty; `HandedTextTest` becomes the `Door`'s; the two
    shortcuts published in both languages, «New event» first, and published once). Then the branch is pushed and the phase's pull
    request opened as a draft, marked not to merge (Android CI builds the APK for a pull request).
    The owner's checks: the keyboard up at once; the field, the chips, the day's sentence and the
    foot in view while typing; the proposal forming without a jump; the underlines following the
    words and none on the word being composed; «Paste»; a correction by a chip, then that part
    rewritten. What they find is corrected before 12.3, in an entry of its own.

- [x] **12.3 The doors** (`:app`, `:feature:today`, `:feature:month`, `:core:designsystem`). The
  activity's door and the second shortcut are built by 12.2 (for the check on the phone); this
  step gives the month its day, the shortcut its icon, and the two pages their long touch.
  Built on 4 Dec 2026: `EXTRA_DAY`, `ic_shortcut_write_event` (published again by its edition),
  the long touch (`NewEventFab`, every screenshot of Today and the month the same to the pixel),
  the glow after the sheet pinned on both pages; what changed from this plan and what 12.4 finds
  in §15, «Step 12.3 built».
  - **The activity** (`FromTextActivity`, as 12.2 leaves it): a third way in, an explicit intent
    with the action `com.callbackdev.tempo.action.WRITE_EVENT` and, from the month, `EXTRA_DAY`
    (an ISO date; 12.3 adds it). `HandedText.of` became the activity's `Door` (`:app`, `shell/`):
    `Handed(text, subject)` or `Written(day)`; an intent that is neither finishes as now.
    `Written` calls `write(day, order)`; the rest (the theme, the recents, the hand-off, «See in
    calendar») is Phase 11's.
  - **The shortcut** (`NewEventShortcut`, renamed `LauncherShortcuts` by 12.2): two dynamic
    shortcuts, «New event» first (rank 0) as now, then «Write event» / «Scrivi evento», long label
    «Write an event in words» / «Scrivi un evento a parole» (rank 1), its intent the activity's
    action. Published again when either's words are not the app's (as now). 12.3 draws its icon,
    `ic_shortcut_write_event`, an adaptive icon in the shape of `ic_shortcut_new_event`'s (the
    launcher's ground, a white glyph, the themed layer the glyph): the calendar page with a pencil
    where the plus is, drawn in `TempoIcons`' stroke as `TempoIcons.Write` and copied into the
    vector as the plus was; looked at in the launcher's masks on the phone (12.5).
  - **The long touch** (Today's and the month's `NewEventButton`): the button keeps its look and its
    touch (the calendar app's new event), and gains a long touch that opens the field: a surface
    drawn as the `FloatingActionButton` it is (its shape, size, colours, elevation and ripple)
    with `combinedClickable(onClick, onLongClick, onLongClickLabel = «Write an event»)`, so the
    phone's haptic answers the long press and a screen reader says "double-tap and hold to write
    an event". `TodayActions.writeEvent: () -> Unit`, `MonthActions.writeEvent: (LocalDate) ->
    Unit` (the chosen day), wired in `TempoRoot` to the activity's intent. Drawn only where the
    button is (a calendar app takes a new event). **The button must not change by a pixel**: before
    the edit, Today's and the month's screenshots that show it are copied aside (the memory notes'
    way: `cleanTestDebugUnitTest`, `--no-build-cache`), and after it they are compared with PIL,
    pressed state aside; any difference is a fault of the new surface, not a new look.
  - **Over Today, the event made is revealed**: the sheet opened from Today stands in Tempo's own
    task, over the page (its window is translucent: Today is paused, not stopped). The page's
    `onNewEventOpened()` is called as the field opens, so when the sheet goes and Today resumes,
    the event saved is found and glows as after the calendar app's own new event (the reveal's
    window starts at that resume, `TodayViewModel.reread`). The same on the month. A test pins
    it: the page's keys taken at the long touch, the event added while away, the glow at the
    resume.
  - **Tests**: `FromTextActivityTest` gains the month's day (the view model told `write` with it,
    an intent with a bad day read as none; 12.2 pinned the door itself and the two shortcuts); `TodayScreenTest` and `MonthScreenTest`: the long touch calls
    `writeEvent` (with the chosen day on the month), the touch still `newEvent`, the long-click
    label there, `assertAccessible()`. `:app:assembleDebug` installable.
  - **Documents**: §8 gains the third door and the second shortcut; §10 says again that no
    permission came (the merged manifest's `<uses-permission>` lines compared with `main`'s and the
    result written in the entry); `docs/device-checks/write-event.md`, in the shape of
    `from-text.md`: 12.5's checks, each with what is expected.

- [x] **12.4 The guide, the README and the changelog.** Built on 4 Dec 2026; what it says and
  what 12.5 finds in §15, «Step 12.4 built».
  - **The guide**: the chapter «From a message» becomes «From a message, or in your words» / «Da
    un messaggio, o a parole tue» (its first half as it is), its second half the field: the
    shortcut and the long touch; what it reads as you write; that a chip's correction holds until
    you write that part anew, and that the title and the place you set stay yours; «Paste», and that Tempo looks at the clipboard only when you touch it; the
    keyboard's microphone, which writes in the field as in any other (the dictation is the
    keyboard's, not Tempo's); that nothing is kept. Its test and screenshots, in both languages.
  - **The README** (no dashes, the house rule): `docs/screenshots/write-event.png` by
    `ReadmeScreenshots` in `:feature:fromtext` (the field with "Dinner with Marco Friday at 8pm"
    underlined and its proposal, on a day with an event that evening, in English), a row in the
    table with its caption, and the privacy paragraph's sentence on what Tempo reads gaining the
    typed text.
  - **The changelog**: `[Unreleased]`, Added, in the shape of the entries there.

- [x] **12.5 On the phone, before the merge** (owner; the APK of the branch from Android CI).
  Run by the owner on 4 Dec 2026 on the APK of `f32b227`, nothing to correct (§15, «Phase 12
  checked on the phone»); the pull request (#40) out of draft for the owner's merge.
  `docs/device-checks/write-event.md`, in short: (1) the second shortcut from the launcher's long
  press, in the phone's mask and with the themed icons, its own icon now; the sheet over the home
  screen, the keyboard up at once, the foot above it (as checked after 12.2, again on the final
  APK). (2) The long touch on Today's and the month's button, the haptic, the touch still the
  calendar app's; from the month on another day, "alle 20" offers that day. (3) Writing in
  Italian and in English, the phone in both: the proposal forming without a jump, the underlines
  following the words; a chip's correction kept while other words are typed, and given up when
  its part is written anew. (3b) "alle 20" typed and «Open in calendar» touched at once: the
  calendar app opens at 20:00, or the sheet shows 20:00 and waits for a second touch; never 14:00.
  The phone turned while in the calendar app's editor, the event saved: «Done» on the way back.
  (4) «Paste» with a text copied, gone with nothing copied, absent for a password copied from a
  password manager; Android's own notice at the paste and at no other moment. (5) The keyboard's
  microphone into the field. (6) A long text pasted: «Attach the message», and the text in the
  event's notes. (7) Saved: «Done», «Write another»; from Today, the event glowing when the sheet
  closes. (8) TalkBack on the field and the long touch (with the Open box, if a way to run it is
  found). Then the pull request, the phase's title, the owner's merge.

---

## 15. Decisions log and open questions

### Log since 4 Dec 2026, after archive 04

### An event written in Tempo: the owner's answers (owner, 4 Dec 2026; step 12.0)

The owner, the morning after PR #39's merge: "Aggiorna l'ambiente locale del repo e parti con
l'implementazione della fase 12: il punto 12.0. Fai implementazioni premium e di qualità sia per
UI/UX che per codice." The local `main` was 13 commits behind and was brought to `origin/main`;
the branch `claude/from-text`, merged and gone from `origin`, was deleted; `claude/typed-event`,
Phase 12's branch, was made from `main`.

**Archive 04.** The log had reached 97 KB, past «How it is made»'s ~80 KB since step 11.6, and its
box in Open waited for the phase's close and merge. The log from 26 Nov to 4 Dec 2026 and Phase 11
moved to `docs/planning/04-phase-11.md` without changing a line; §11 says where Phase 11 is; the
index was written again; Open was reread. One box changed at the reread: «TalkBack on Phase 10's
new places» gains Phase 11's sheet, step 11.7's check 7, which the owner's word of 4 Dec 2026 did
not name one by one, and Phase 12's field.

**The questions, and the answers.** Step 12.0's three questions were asked with their proposals,
and a fourth that reading the code raised: Phase 11's `FromTextViewModel.read` starts the drafts
again from nothing, which for a message read once loses nothing, and in a field would lose a
correction at the next keystroke. The owner took the four proposals:

1. *Where the field opens*: a second launcher shortcut, «Write event» / «Scrivi evento», beside
   «New event», the sheet over the home screen; and the long touch of the new-event button on
   Today and on the month, its touch staying the calendar app's new event. From the month, a text
   with a time and no date offers the chosen day too, beside today and tomorrow.
2. *The pasted text*: a «Paste» chip, drawn only when the clipboard holds text, which Android
   says from the clip's description without its content and without a notice; the content read
   only on the chip's touch (Android's own notice then says Tempo pasted, as it should); a clip
   marked sensitive, a copied password, never offered.
3. *The attached message*: «Attach the message» drawn only for a text that is more than a
   sentence typed (a line break, or over 100 characters) or came by «Paste»; for "cena con Marco
   venerdì alle 20" the switch is not there and nothing is attached.
4. *A correction while the reader types on*: it stays. What a chip or a picker set holds over the
   words until the reader changes it again; the rest goes on being read as they type, and the
   value corrected is no longer underlined.

**What the plan decided beyond the answers** (each in §11's steps; any of them the owner's to
overturn):

- The outline's step 12.1 is divided in two: 12.1 the reading as the reader types (no screen) and
  12.2 the field; the steps after it are numbered one higher (12.3 the doors, 12.4 the guide, the
  README and the changelog, 12.5 the phone). The reading is where the risk is, and its tests
  should stand before a screen is drawn on it.
- A correction is kept as what it is (`DraftCorrection`, a list per draft) and applied again,
  through `DraftEdit`'s own functions, to each reading of the text: the same rules hold for a
  correction made once and for one replayed, and a text handed over gives exactly what it gives
  today (Phase 11's tests unchanged are 12.1's proof).
- The pause before a reading is 250 ms, the outline's figure: the parser reads each text of
  rule 12's guard in under 1.5 ms (archive 04, «The titles the review had left, corrected»), so
  the pause is for the eye, not the phone (an hour read as "alle 2" while "alle 20" is being
  typed would flicker).
- The underlines are drawn in the field itself, by an `OutputTransformation`: foundation 1.12.1,
  the catalog's, has `TextFieldBuffer.addStyle` (looked up in its jar). A mark is drawn only where
  the field's text up to it is the text it was read in, so a stale span never underlines the
  wrong words. No «Change / Not this» menu in the field: a touch there places the cursor, and the
  reader changes the words.
- The empty field shows an example as its placeholder and one quiet line, «Tempo reads the day,
  the time and the place. Nothing is kept.»: the promise, where the reader is about to type.
- Words with no date yet: «When? Write it, or choose:» with «Today», «Tomorrow», the month's day
  and «Choose a date»; never «I couldn't find a date in this text.», which under a field being
  written would scold an unfinished sentence.
- «Done» gains «Write another», for several events written one after another.
- The keyboard's «Done» closes the keyboard and never hands the event over: one key pressed by
  mistake must not open the calendar app.
- While the reader types, only the day's sentence keeps its polite live region: the chips would
  speak at every pause.
- The long touch is a surface drawn as the floating button it replaces, with `combinedClickable`:
  Material 3's `FloatingActionButton` has no long touch.
- The shortcut's short label is «Write event» / «Scrivi evento» (a launcher may show only the
  short one, which should stay near ten characters), the long one «Write an event in words» /
  «Scrivi un evento a parole»; its icon the calendar page with a pencil where «New event»'s plus is.
- From Today, the sheet stands over the page in Tempo's own task, and the event saved glows on
  Today when the sheet goes, as after the calendar app's own new event. It needs nothing new:
  under a translucent window Today is paused, not stopped, and `TodayViewModel.reread` starts the
  reveal's window at its next resume; 12.3 pins it with a test.
- The guide tells of the keyboard's microphone: dictation into the field is the keyboard's, with
  no permission of Tempo's, and it is the fastest way to write an event.
- Weighed and left out: a Quick Settings tile (a `TileService` is a service, against «Battery
  first»); a widget's touch (a card's touches are its doors to the day); the clipboard read as the
  sheet opens, or pasted by itself; keeping the corrections in the saved state, which Phase 11
  does not do either (a process put away and brought back reads the text again from nothing).

**The documents.** ADR 0007 (the decisions), ADR 0006's «Left out» pointing to it, VISION (System
surfaces gains the field; the idea leaves the post-1.0 list), §11's Phase 12 written in Phase 11's
detail, State.

**What was measured.** Nothing built and no Gradle run: a step of documents. The index is
current (`python tools/planning_index.py --check`).

**What 12.1 finds.** The sheet as Phase 11 left it (archive 04, «Step 11.4 built» and «Step 11.5
built»). `FromTextViewModel`: `start(text, subject, order)` once, `read(…)` in place of the text,
each `set…` changing the draft on screen through `correct { … }`; `Reading(text, drafts, which,
saved)`; `Awaiting` for the way back; the state built by the pure `fromTextState(…)`.
`DraftEdit`: `Chosen(value, span)`, the span null for the reader's own value; `withTitle`,
`withPlace`, `withDate`, `choose(index)`, `withStart`, `withEnd`, `withWholeDay`,
`without(part)`, `marks()`, `times(zone)`, `notes(today, zone)`, `filled(description, zone)`.
`FromTextUiState`: `Proposal`, `NoDate`, `Done`. Nothing of them changed in this step.

### Phase 12's plan reviewed: five corrections (owner, 4 Dec 2026; step 12.0)

The owner, after the entry above: "Fai una review del piano da 12.1 a 12.5 e dimmi se condividi
le implementazioni. Parere onesto e sincero con motivazioni." The review shared the plan's shape
(the reading before the screen, corrections kept as a list, Phase 11's tests as the refactor's
proof, the clipboard's rules, the measure for «Attach») and found two faults the plan would have
built, a hole in the rule of answer 4, a layout the keyboard would have spoiled, and a risk left
to the last step. The owner: "Correggi il piano con tutti i punti da 1 a 5. Anche il 3, cambia
pure la mia decisione se lo ritieni opportuno per migliorare il piano." Corrected in §11, Phase 12
(its rules, 12.1, 12.2, 12.3, 12.4's guide, 12.5's checks), in ADR 0007 (decisions 3 and 4) and
in VISION; the entry above stands as what was answered first.

1. **A reading still pending was handed over stale.** The text is read 250 ms after the last
   keystroke; "alle 20" typed and «Open in calendar» touched at once would have handed over the
   "alle 2" the sheet still showed, 14:00. Now `leaving(shown)` makes a pending reading at once;
   if the event it gives is the one shown, that is handed over; if not, nothing opens and the
   sheet shows the new proposal, which a second touch hands over. Handing over at once what the
   words now say was weighed: quicker, but it would open the calendar app on an event the reader
   never saw on the sheet, and the sheet's promise is that what it shows is what goes.
2. **The same text given again lost the way back.** `type` dropped the event being waited for at
   every call, and the field's flow emits its text anew whenever the sheet is drawn again: the
   phone turned while the reader is in the calendar app's editor would have lost «Done». Now the
   text the view model already has is no change, and a test turns the sheet with the reader away.
3. **The last word, part by part** (the owner's answer 4, refined at their word). As planned, a
   correction held over the words absolutely: the time corrected by a chip to 20:30, then "alle
   20" rewritten "alle 21", and nothing changed, the new words not even underlined, which reads as
   a fault; and a start replayed through `withStart` carried along an end written after it ("alle
   20", corrected to 20:30, then "fino alle 22" typed, gave 22:30). Now a correction of the date,
   the times or the whole day remembers what the words of its part said when it was made (`over`)
   and holds while they still say it, however written; when the reader writes another value
   there, the words win and the correction is dropped. The title and the place the reader wrote
   stay theirs whatever the words: the title read changes with nearly every word typed, so a rule
   on it would drop the reader's title at the next keystroke. Corrections are values, never
   movements: the end a moved start carries is recorded as its own correction. A text handed
   over never changes, so for Phase 11's door nothing changes.
4. **The proposal under the keyboard.** With the keyboard up a phone leaves the sheet about 350
   to 400 dp; Phase 11's order put the title field first and the day's sentence last, under the
   keyboard, with a second text field right under the one being typed in. For a written text
   the order is now the chips, the day's sentence and the notes, then the title field, «All
   day», the place and «Attach»; the field starts two lines high, not three. A test draws the
   sheet in a 400 dp high window (Robolectric draws no keyboard) and asks for the field, the
   chips, the sentence and «Open in calendar» with nothing scrolled. A handed text keeps Phase
   11's order.
5. **The phone sees the field before the doors are built.** How the sheet lives with the keyboard
   is what no test here sees, and the plan left it to 12.5. The owner's phone is on no adb, so
   12.2 brings forward the activity's door and the second shortcut (with «New event»'s icon until
   12.3 draws its own), pushes the branch and opens the phase's pull request as a draft, not to
   merge, for the CI's APK; the owner checks the field, and what they find is corrected before
   12.3.

**The review's smaller points, taken in too.** The field's label is «L'evento, a parole tue», the
guide's words (the plan had «con parole tue»). The word the keyboard is still composing is not
underlined by Tempo (the keyboard underlines it already). The marks must be drawn again when a
reading changes them under an unchanged text: 12.2 builds and pins that first, with a fallback
named. The new-event button rebuilt for its long touch is compared pixel by pixel with the old
one's screenshots. «Paste» stays, as the cheapest piece, and the first to go if the sheet is
crowded. That both new doors are hidden behind a long press (the launcher's icon, the button) was
said to the owner as the cost of drawing nothing new; the guide is their way in.

**What was measured.** Nothing built and no Gradle run: a step of documents.

### Step 12.1 built (owner, 4 Dec 2026)

The owner: "Implementa 12.1". Built on `claude/typed-event`, as §11's step says, with the
review's corrections of the same day.

**What was built.**

- `:core:domain`, `text/DraftCorrection.kt`: `DraftCorrection` (`Title`, `Place`, `Date`,
  `Start`, `End`, `WholeDay`, `Drop`), each with `holds(read)` and `applyTo(draft)`, and
  `CorrectedDraft(read, corrections)`, whose `draft` is the reading with every correction
  applied, whose gestures are `DraftEdit`'s by name, and whose `again(read)` weighs the
  corrections against a new reading (§6). `DraftEdit` gains two internal functions for the replay:
  `startingAt(time)` (the start alone) and `endMovedTo(time)` (the end `withStart` carried, the
  length untouched). `text/WrittenText.kt`: `isMessage(text, pasted)`.
- `:feature:fromtext`: `FromTextViewModel` keeps a `CorrectedDraft` for each appointment; every
  `set…` is a gesture of it. New: `write(day, order)`, `type(text, pasted)`, `clear()`, and
  `leaving(shown): FilledEvent?`; the field's door (`Field`: its day, whether a paste came, the
  numeric order) and its keys in the saved state (`written`, `day`, `pasted`, beside `text` and
  `order`). `FromTextUiState` gains `written: Written?` on every state (`Written(day,
  attachable)`), and `Proposal.filled` attaches the text only where it is a message.
  `FromTextRoute` opens what `leaving` hands back.

**What changed from the plan, and why.**

- **A class, not a function.** The plan named `DraftEdit.corrected(read, by): Corrected(draft,
  kept)`. Built as `CorrectedDraft(read, corrections)`: the reading and its corrections travel
  together, the `over` of each gesture is taken from `read` where the gesture is made (the view
  model no longer needs to know what a part said), and `again` is the plan's rule.
- **Nothing folded.** Every gesture is kept, the title field's keystrokes too. Folding a
  correction into the one before it changes small things (a title typed back to the one read is
  underlined again if folded, not if kept), and the plan's proof is that a text handed over gives
  exactly what the gestures gave. The list grows with the reader's gestures; replaying it costs
  nothing to see.
- **An end with no start to end is no correction.** `withEnd` does nothing on a draft with no
  start, so nothing is recorded: a gesture that changed nothing on screen must not take effect
  later, when the text gains a start.
- **The field emptied forgets its corrections** (the plan said the paste only): an empty field is
  a new event, and a title corrected for the old one must not be the next one's.
- **Real time in the view model's tests.** The suite reads on real threads, its main dispatcher
  `Unconfined` and every test waiting for the state it expects (its own note says why); virtual
  time would not drive the reading's `withContext(Dispatchers.Default)`. The pause is an
  `internal var typingPause`, set by each test as `clock` is: 20 ms where it does not matter,
  300 ms for the burst of keystrokes, an hour where a reading must still be waiting.
- **What `leaving` compares.** The event read at once is the one shown when its title, place,
  begin, end and whole day are; its notes are not compared (where the text goes with it, the
  notes are the text, which has changed by definition), and the event handed over carries the
  text as it now is. With no reading waiting, the event shown is handed over as before.

**What was measured.** `spotlessApply`; then `test` (`:core:domain` 633 tests, `:feature:fromtext`
118, `:app` 34), `:app:lintDebug` and `:app:checkForbiddenPermissions`, each its own run, green.
`FromTextViewModelTest` was run twice more on its own, green both times (it waits on real time).
Every Phase 11 test passes, the only change to them the helper that calls `leaving`.
`DraftCorrectionTest` pins the equivalence over ten gestures and six texts, the 12th of October
read in "10/12" among them. Two of the new tests failed first and were tests' faults, said here
for the next session: "10/12" is also the 12th of October, an alternative (§4.8, rule 2), so the
date cases use days over 12; and a `show(1)` given before a text of two appointments is read is
brought back to 0, so a test waits for the reading before it turns to the second. No screen
changed: no screenshot to look at.

**What 12.2 finds.** The view model's field as above: the sheet calls `write` once (12.2's door,
with `day` null until 12.3 gives the month's), `type(text)` at each change of its field (the
same text again is harmless, so a `snapshotFlow` that emits on every collection is safe), and
`type(text, pasted = true)` from «Paste»; `clear()` for «Write another». The state's `written`
says the sheet is the field's (`written.day` for the month's day button, `written.attachable` for
«Attach the message»); an empty field is `NoDate` with an empty text and `DraftEdit()`. The
sheet draws nothing of the field yet: `FromTextContent` is Phase 11's.

### Step 12.2 built (owner, 4 Dec 2026)

The owner: "implementa 12.2". Built on `claude/typed-event`, after 12.1, as §11's step says. From
here the field exists on the phone: the launcher's long press on Tempo offers «Write event», and
the sheet opens over the home screen on its own field, empty, the keyboard up.

**What was built.**

- `:feature:fromtext`, `FromTextField.kt`: `EventField`, Material 3's `OutlinedTextField` on a
  `TextFieldState` (material3 1.4.0, foundation 1.12.1, the catalog's): labelled «The event, in
  your words» / «L'evento, a parole tue», the example as its placeholder, the promise («Tempo reads
  the day, the time and the place. Nothing is kept.») as its supporting line while it is empty;
  `bodyLarge`, sentences capitalised, two lines high growing to five; the keyboard's «Done» clears
  the focus (the keyboard goes, nothing is handed over); focused with the keyboard as it comes up
  empty. `FieldMarks`, its `OutputTransformation`: `addStyle` only, the scheme's second colour and
  `Medium`, underlined, wherever the field's text up to a mark's end is still the text it was read
  in; over the word the keyboard is composing the colour stays and the underline is left to the
  keyboard. The pure part, `FieldMarks.pieces`, is what the transformation draws.
- `FromTextPaste.kt`: `Clips.offers(description)` (some `text/*`, not `EXTRA_IS_SENSITIVE`),
  `Clips.text` (read on the touch alone), `rememberPasteOffered` (asked only while the field is
  empty and the window has the focus; the listener added on resume, removed on pause), `PasteChip`.
- `FromTextSheet.kt`: the field's text is held in `FromTextContent`, above the proposal and
  «Done», so «Write another» finds it and a rotation keeps it; its changes go to `type` through a
  `snapshotFlow`; «Paste» puts the clip in the field, cursor at its end, and calls
  `type(text, pasted = true)`. `DraftContent` draws, for a written text, the header «Write an
  event» / «Scrivi un evento», the field, then what forms under it (`Forming`: an `AnimatedContent`
  by shape, nothing, the question, the proposal, fading on `TempoMotion.effects` with the height on
  the theme's spring, and `animateContentSize` within a shape; under reduced motion a plain fade
  and the height at once). The proposal in the keyboard's order: the chips (Phase 11's row, its
  switch now `WholeDay` of its own, and no «Add a place»: the place's field is always there
  below), the day's sentence and the notes, then the title field, «All day», the place, «Attach the
  message» where the text is a message. Words with no date: `When`, the title read, quiet, «When?
  Write it, or choose:» or «At 20:00: which day? Write it, or choose:», and «Today», «Tomorrow», the
  month's day where it is neither (said in full to a screen reader) and «Choose a date» (the picker
  on the month's day, or on today). «Done» gains «Write another» / «Scrivine un altro». A handed
  text keeps Phase 11's order, its words and its tests, unchanged.
- `:core:designsystem`: `TempoIcons.Paste`, a clipboard in the icons' stroke.
- `:app`, brought forward from 12.3 for the check on the phone: `shell/Door` in place of
  `HandedText` (`Door.Handed(text, subject)`, `Door.Written(day)`, `ACTION_WRITE_EVENT`); the
  activity gives `Written` to `write(day, order)`; `NewEventShortcut` renamed `LauncherShortcuts`,
  two dynamic shortcuts, «New event» (rank 0) and «Write event» / «Scrivi evento», long «Write an
  event in words» / «Scrivi un evento a parole» (rank 1), on «New event»'s icon until 12.3;
  `publish` returns whether the launcher was told anything. No filter, no permission.
- 8 strings in each language in `:feature:fromtext`, 2 in `:app`. §8 and CLAUDE.md's table say it.

**What changed from the plan, and why.**

- **The marks are read from snapshot state, as the plan hoped**: built first, and pinned by
  `FromTextFieldTest` ("a reading that changes the marks under the same text draws them again"):
  foundation 1.12 runs the output transformation in a derived state, which reads the marks the
  composition updates (`rememberUpdatedState`). The fallback named in the plan was not needed.
- **The composing word keeps its colour.** The plan said it is not underlined by Tempo; it is not,
  but it keeps the read colour and weight, so the word shows as read while the keyboard draws its
  one line under it. A mark the composition crosses is cut in two or three pieces.
- **No `imePadding`.** Material's `ModalBottomSheet` (1.4.0) pads its content by
  `BottomSheetDefaults.windowInsets`, `safeDrawing` on the top and the bottom, which holds the
  keyboard's inset: the foot stands above the keyboard already, and an `imePadding` inside would
  find the inset consumed. Read in the jar, not seen: the phone's check (1) says.
- **The promise is the field's supporting line**, not a line of its own under it: a screen reader
  reads it with the field, and it goes with the first character.
- **No «Add a place» chip for a written text**: the place's field is always drawn, under the title,
  where the keyboard's order puts it. One row of chips fewer, which is what fits the header, the
  field, the chips, the sentence and the foot in 400 dp.
- **«Today» and «Tomorrow» are offered with no time read too**, as the plan's list has them (Phase
  11 offers them only with a time).
- **The "1 of 2" of several appointments is no live region in the field's sheet**: a second
  appointment written would be said over the reader's own typing (the plan's one live region is
  the day's sentence).
- **`Door.Written(day)` has no day yet**: `EXTRA_DAY` is 12.3's, with the month's long touch. An
  app that sent Tempo's action itself would open an empty field and read nothing: no filter names
  it, and the test says none is offered.
- **Tests in a class of their own**, `FromTextFieldTest`, beside `FromTextScreenTest`, which is
  Phase 11's and unchanged; and `FieldMarksTest` for the pure part.
- **The composing word is pinned in the pure part only.** Robolectric's compose tests commit text;
  a composition would need the platform's input connection, which these tests do not drive. The
  phone's check (4) sees it.

**What was measured.** `spotlessApply`; then `test` (1,265 tests, none failing: `:core:domain`
633, `:feature:fromtext` 154, `:app` 41), `:app:lintDebug` and `:app:checkForbiddenPermissions`,
each its own run, green. New: `FieldMarksTest`, 8 (the text as read, typing on at the end, a mark
cut short, an edit before a mark, the composing word, a composition inside a mark, a cursor alone,
nothing read); `FromTextFieldTest`, 28 (the empty field focused, its example and promise; «Paste»
offered and pasting, gone once a character is typed, never for a sensitive clip or a picture; the
marks in the field, kept by typing at the end and hidden by an edit before them, drawn again when a
reading changes them under the same text, gone from a value corrected; the text sent to `type`;
the question with no date, with a time, with the month's day and without it, in Italian; the
proposal in its order, the switch only for a message, the notes only for a message; Italian, dark;
«Done» with «Write another», the field empty and focused after it; twice the text size, an open
foldable, a phone on its side; and the real sheet in a window 411 dp and 360 dp wide by 400 dp
high, the field, the date and time chips, the day's sentence and «Open in calendar» on screen with
nothing scrolled). `:app`: `DoorTest` (was `HandedTextTest`), 12; `LauncherShortcutsTest`, 4 (the
two, in order, in both languages, published once, «Write event»'s intent); `FromTextActivityTest`,
18 (3 new: the action opens the sheet on its field, empty and focused; words typed through the real
activity read and proposed under it; no filter offers the action). Every Phase 11 test unchanged
and green. The screenshots looked at (`write*.png`, and Phase 11's `from-text*.png` as they were).
The manifest is untouched by this step: the merged permissions are compared in 12.3, as planned.

**For the phone, now** (the owner's check before 12.3; the APK of the draft pull request): (1) from
the launcher's long press, «Write event»: the sheet over the home screen, the keyboard up at once,
the foot above it; (2) "Cena con Marco venerdì alle 20" typed: the field, the chips, the day's
sentence and «Open in calendar» in view while typing; the proposal forming without a jump; (3) the
underlines following the words, and none drawn twice on the word being composed; (4) «Paste» with a
text copied, absent with nothing copied and for a password from a password manager; Android's
notice at the paste only; (5) a chip's correction (the time to 20:30), more words typed (kept), then
"alle 20" rewritten "alle 21" (the words win, underlined again); (6) «Open in calendar» at once
after a keystroke: never the time before it; (7) saved: «Done», «Write another», the field empty
and the keyboard up again. What the owner finds is corrected before 12.3, in an entry of its own.

**What 12.3 finds.** `Door.Written(day)` and `FromTextActivity` give `write(day, order)`: 12.3 reads
`EXTRA_DAY` there (an ISO date; a bad one read as none). `LauncherShortcuts` publishes both; 12.3
draws `ic_shortcut_write_event` and sets it on rank 1 (the labels' comparison does not see an icon:
12.3 must make the icon's change publish again, by an id or a version in the comparison). The
sheet's `written.day` already draws the month's day button and opens the picker on it. Nothing of
Today's or the month's button is touched yet.

### Step 12.2 on the phone: nothing to correct (owner, 4 Dec 2026)

The owner installed the APK of the draft pull request (#40) and ran the seven checks of «Step 12.2
built», «For the phone, now»: "ho fatto i test e mi sembra tutto ok". The keyboard, the sheet's
height as it rises, the underlines on the word being composed and «Paste» behave on the phone as
the tests assumed; nothing is corrected before 12.3, which starts from 12.2's code as it is. The
same checks are run again on the final APK (12.5, item 1).

### Step 12.3 built (owner, 4 Dec 2026)

On «Procedi con l'implementazione del punto 12.3», after the owner's check of 12.2 on the phone.

**What was built.** The field's door as the plan has it, with what 12.2 had not done yet:

- **The month's day** (`:app`, `Door`): `EXTRA_DAY`, an ISO date, read into `Door.Written(day)`;
  a string that is no date, or an extra of another kind, opens the field with none.
  `Door.writing(context, day)` builds the explicit intent, for the shortcut and for the pages.
- **The shortcut's icon** (`:core:designsystem`, `:app`): `TempoIcons.Write`, the calendar page
  with a pencil where the plus is (its point at the lower left, centred on the plus's centre,
  drawn in the icons' stroke), copied into `ic_shortcut_write_event_foreground.xml` and its
  adaptive icon in `ic_shortcut_new_event`'s shape (the launcher's ground, the white glyph, the
  glyph as the themed layer). Looked at in a drawing of its own at 48 px before it was written.
- **Published again for an icon** (`LauncherShortcuts`): the launcher gives an app its shortcuts
  back without their icons, so the comparison 12.2 left (the labels alone) could never see one.
  Each shortcut now carries an edition, `LOOK` (2), in its extras; a published one of another
  edition, or of none (12.2's), is published again. Raised by hand with the next drawing.
- **The long touch** (`:core:designsystem`, `:feature:today`, `:feature:month`): `NewEventFab`,
  shared by the two pages in place of each one's `FloatingActionButton`. Material 3 1.4's button
  was read in its bytecode and drawn again part for part (a `Box` with
  `minimumInteractiveComponentSize`, `graphicsLayer` with the 6 dp shadow and the shape,
  `background`, `clip`, a ripple, a 56 dp box inside; 8 dp under a pointer's hover, as Material's
  elevation has it), with `combinedClickable` where it has `clickable`: the haptic is the
  default's, the long touch is offered as «Write an event» / «Scrivi un evento»
  (`agenda_write_event`). `TodayActions.writeEvent: () -> Unit`, `MonthActions.writeEvent:
  (LocalDate) -> Unit` (the chosen day); the routes call the page's `onNewEventOpened()` and then
  `onWriteEvent`, which `TempoRoot` gives `Door.writing`.
- **The glow after the sheet**: from a page the sheet opens in Tempo's task, over the page (a
  start from an activity, without `NEW_TASK`, keeps the caller's task whatever the affinity), so
  the page is paused, not stopped, and its resume when the sheet goes starts the reveal's window.

**What changed from the plan.**

- The surface is not Material's `Surface` with a click of its own (it has no long one) nor a
  `combinedClickable` around Material's button (two clickables, the ripple outside the shape),
  but Material's own modifier chain written out; the tonal elevation is left out, as it tints
  only a ground of the scheme's `surface`, and Material's internal `childSemantics` with it.
- The test that pins the glow drives the real route and view model (`TodayWriteEventTest`,
  `MonthWriteEventTest`): it needed a provider, and the sheet's tests had one of their own, so
  `FakeCalendarProvider` moved from `:feature:fromtext`'s tests into `:core:testing` (with
  `:core:model` beside it), and the three modules read through the same one. `:core:calendar`
  keeps its own, which misses columns and revokes the permission. `:feature:today` and
  `:feature:month` gain `datastore-preferences` as a test dependency, as the sheet's tests have.
- The icon's edition in the extras, above: the plan said "by an id or a version"; a version it
  is.

**What was measured.** Before the buttons were touched, Today's and the month's tests were run
clean (`cleanTestDebugUnitTest`, `--no-build-cache`) and their 59 and 17 screenshots copied aside;
after `NewEventFab`, the same run, and every one of the 76 compared with PIL: identical to the
pixel (`ImageChops.difference(...).getbbox()` none), the button in every one that draws it.
Then `spotlessApply`; `test` (1,235 tests counted from this run's results, by module: `:core:domain`
633, `:feature:fromtext` 154, `:feature:today` 120, `:widget` 105, `:app` 47, `:core:calendar` 42,
`:feature:month` 33, `:core:designsystem` 31, `:feature:settings` 31, `:core:data` 14,
`:feature:onboarding` 14, `:feature:guide` 10, `:core:model` 1; none failing. 12.2's entry says
1,265, a count over the result folders that was not split by module; the two are not compared
here), `:app:lintDebug`, `:app:checkForbiddenPermissions` and `:app:assembleDebug`, green. New:
`TodayScreenTest` and `MonthScreenTest`, one each (the long touch calls `writeEvent`, on the month
with the chosen day, then with another day chosen; a touch is still `newEvent`; the long touch's
label «Write an event»; the role a button; `assertAccessible()`); `TodayWriteEventTest` and
`MonthWriteEventTest`, one each (the real route and view model over `FakeCalendarProvider`: the
long touch, the page paused, the event saved meanwhile, no reveal while paused, the reveal of that
event at the resume, on the month with its date). Today's was seen to fail with the route's
`onNewEventOpened()` taken out, and to pass with it back. `:app`: `DoorTest` 14 (2 new: the
month's day through `Door.writing`, a day that is no date or of another kind),
`LauncherShortcutsTest` 6 (2 new: each its own icon, read from the published shortcut; 12.2's
shortcuts, the same words on the old icon, published again once and then left alone),
`FromTextActivityTest` 20 (2 new: the month's day given to `write`, a bad day read as none).
**The manifest**: the merged debug manifest's `<uses-permission>` are `READ_CALENDAR`,
`ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK` and the
build's `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`: `main`'s six, nothing added; no intent filter
added either (§10).

**What 12.4 finds.** The chapter of the guide is still «From a message» alone; its second half
can name the shortcut «Write event» and the long touch on the plus (`agenda_write_event`'s words
are what TalkBack says), and that from the month the field opens on the chosen day. The README's
picture is `ReadmeScreenshots` in `:feature:fromtext`, which today draws Phase 11's sheet; the
written sheet's states and samples are in `FromTextSample` (`DINNER_WRITTEN`, `drinks`,
`written(...)`). `docs/device-checks/write-event.md` is 12.5's list; the changelog's
`[Unreleased]` has nothing of Phase 12 yet.

### Step 12.3 on the phone (owner, 4 Dec 2026)

The owner installed the APK of the draft pull request (#40) after 12.3's push and ran the four
checks its description listed (the shortcut's own icon in the launcher, the long touch on Today's
and the month's button with the short touch unchanged, the month's day in the proposal, the glow
on Today after saving from the sheet): "Ho fatto tutte le prove". Nothing to correct; 12.4
starts from 12.3's code as it is. The whole list runs again on the final APK (12.5).

### Step 12.4 built (owner, 4 Dec 2026)

On «Procedi con il punto 12.4», after the owner's check of 12.3 on the phone.

**What was built.**

- **The guide** (`:feature:guide`): the chapter «From a message» is «From a message, or in your
  words» / «Da un messaggio, o a parole tue». Its first half is Phase 11's, unchanged; its second
  half is a paragraph with the example ("Dinner with Marco Friday at 8pm" / «Cena con Marco venerdì
  alle 20») and three features: «Where to write it» (the shortcut «Write event», the long touch on
  the + of Today and of the month, the month's day at hand), «As you write» (the underlines, the
  proposal's order, «When?» with today and tomorrow, a chip's correction holding until that part is
  written again, the title and the place set by the reader staying theirs), «Paste, or speak»
  («Paste» only with a text copied, the clipboard looked at only on the touch and Android saying
  so; the keyboard's microphone, the keyboard's dictation, no microphone asked by Tempo). The
  chapter's last feature, «The message stays yours», now names the words written in the field
  among what Tempo reads, and stays last, for both halves. The guide's words "event" in English
  and «impegno» in Italian, as the rest of the guide.
- **The README** (no dashes): `docs/screenshots/write-event.png`, drawn by `ReadmeScreenshots` in
  `:feature:fromtext` (`writeEvent`: "Dinner with Marco Friday at 8pm" underlined, the proposal on
  Friday 4 December with drinks before it, in English, US formats); a row of its own in the table,
  «In your words: the event read as you type it»; the privacy paragraph names the field among what
  Tempo reads.
- **The changelog**: `[Unreleased]`, Added, «An event in your words», first.

**What changed from the plan.** The README's picture is drawn in a window 600 dp high, not the
phone's 852: the sheet and a band of a stand-in home screen above it (a wallpaper in the scheme's
own colours, no launcher's look). At the phone's height half the picture was the scrim over
nothing, the empty space the owner does not want in a README; on the phone the keyboard stands
where the picture ends. The same run drew `from-text.png` and the guide's `guide.png` again: the
same files (`git status` shows no change but the new picture).

**What was measured.** `spotlessApply`; `test` (1,238 tests counted by module, none failing:
`:feature:guide` 12, two new: the field's half in English, each of its lines found and the
chapter `assertAccessible()`, and in Italian; `:feature:fromtext` 155, the new README picture
skipped without `-PupdateScreenshots`), `:app:lintDebug`, `:app:checkForbiddenPermissions`,
green. The guide's screenshots looked at (`guide-written*.png`, `guide-message*.png`, both
languages), and the README's new picture. No code of the app changed but the guide's page.

**What 12.5 finds.** `docs/device-checks/write-event.md`, its eight checks, on the APK of the
branch as it stands after this step (the pull request #40, a draft). Then the pull request's
title and body as the phase's, out of draft, and the owner's merge.

### Phase 12 checked on the phone (owner, 4 Dec 2026; step 12.5)

The owner installed the APK Android CI built for the pull request (#40) at `f32b227`, the branch
as step 12.4 left it, and ran the eight checks of `docs/device-checks/write-event.md`: "Ho fatto
tutte le prove del 12.5, procedi". Nothing reported to correct: the second shortcut with its own
icon, the sheet over the home screen with the keyboard up; the long touch on Today's and the
month's button, the month's day in the proposal; writing in Italian and in English with a chip's
correction kept and then given up (3b, the touch on «Open in calendar» right after a keystroke,
among them); «Paste» and Android's notice; the keyboard's microphone; a long text pasted and
attached; «Done», «Write another» and the glow on Today; TalkBack on the field and the long touch.
The owner's word names the list as a whole, not each check's result, as for Phase 11 (archive
04, «Phase 11 checked on the phone»); what was seen check by check is not written here because it
was not told.

Then, as the plan's last line says: the pull request (#40, «Phase 12: An event written in
Tempo») out of draft, its description the phase's, for the owner's merge. Phase 12's log stays in
`PLANNING.md` until the next archive (at a release, or past ~80 KB: it is about 40 KB now).

### The review before the merge (owner, 4 Dec 2026)

On «Prima che faccio merge fai una review di controllo delle implementazioni fatte in questa PR»:
two readers over the pull request's code (the domain, and the sheet with its doors), each finding
then checked in the code. Six were real; the owner chose the fixes («correggi 2, 3, 4 e 5» and the
first as recommended, the ADR changed where it must); the sixth is in Open.

- **An end set, over a start the words moved** (`DraftCorrection.End`; ADR 0007, decision 3,
  amended). An end the reader set held while the words of the end and the length stayed, whatever
  the words then said of the start: "alle 20" ended at 22:00 with the chip, then written "alle
  23", gave 23:00 to 22:00 of the next day, an event of 23 hours. The three ways out: drop the end
  (the words win, but the reader's word on the length is lost and the calendar app's default
  length comes back), keep the clock time (the fault), or keep the length. Recommended and built:
  the length, which is what the sheet's own gesture does with a start moved on its chip
  (`DraftEdit.withStart`, "what every calendar app does"), so 23:00 to 01:00. `End` remembers
  `from`, the start it was set or carried for: on that start it is applied as before; over another
  one, an end the reader set is the new start plus its length (`lasting`, shared with `withStart`),
  and an end the sheet carried is not applied, as it belonged to the start the reader moved, a
  correction gone with the words. `DraftCorrectionTest`, four cases: an end over a start written
  anew, later and earlier; an end over a start the reader had added; the carried end gone with its
  start; an end then a start moved, over a start written anew. For a text that does not change
  nothing differs (the test over every gesture passes unchanged).
- **A whole page pasted** (`FromTextField.kt`, `FromTextSheet.kt`). The field had no limit, and
  `rememberTextFieldState` saves its text with its history of changes (each paste a whole text
  again: seen in `TextFieldState.Saver`'s bytecode, foundation 1.12.1). The sheet saves its state
  as it goes behind the calendar app, and Android carries it in a transaction of a bounded size:
  a page of a few hundred thousand characters would have closed Tempo with an error at that
  moment. The field now holds at most `FIELD_LENGTH`, the view model's `SAVED_LENGTH` (50,000):
  `InputTransformation.maxLength`, which leaves a keyboard's paste beyond it unmade, and «Paste»
  puts in the clip's beginning. It is saved as its text and cursor alone (`FieldSaver`), no
  history. Two tests in `FromTextFieldTest`.
- **The month's day from another app** (`Door`). `FromTextActivity` is exported (its two doors
  for a text), so any app can write `WRITE_EVENT` with any `EXTRA_DAY`. The review said
  Material's date picker throws for a year outside 1900 to 2100; its bytecode (material3 1.4.0,
  `BaseDatePickerStateImpl`) says otherwise: it opens on today with nothing selected. What does
  fail is the end of time: `+999999999-12-31` has no next day, and a whole day ends there. A day
  outside the month's pages (`MonthPages.FIRST` to `LAST`, which no page of Tempo's leaves) now
  opens the field with none. `DoorTest`.
- **Notes the sheet never offered** (`FromTextViewModel.leaving`). The reading made at once on the
  way out hands its event over when it is the same event, notes aside; but a last keystroke that
  makes the text a message (a new line, the hundred and first character) brings notes the sheet
  had not offered, «Attach the message» being on in the settings. The same event is now the same
  with notes or without (their words may still be the text as it now is). `FromTextViewModelTest`.
- **A file copied** (`Clips`). «Paste» was offered for any `text/*`, `text/uri-list` among them:
  a file copied in a file manager put its `content://` address in the field, or, for a text file,
  the whole file, read by `coerceToText` on the main thread. Offered now for plain and styled text
  alone (`MIMETYPE_TEXT_PLAIN`, `MIMETYPE_TEXT_HTML`), and the words read are the item's text, or
  a styled text's words, never what an address points to. A text file copied that a file manager
  describes as `text/plain` is still offered, and the chip then pastes nothing: rare, and better
  than a file read whole. Two tests in `FromTextFieldTest`.

Judged not to be faults, in the code: an underline kept over a figure still being typed ("alle 2"
becoming "alle 20": the keyboard's composing word carries no underline of Tempo's, and the next
reading draws it again); a reading made on the way out overwriting a newer one (no keystroke
reaches the field while the calendar app opens); the window's name, «Create event», on the field
opened by «Write event» (the selection menu's, and right there too).

Left open, in §15's Open: a correction belongs to the appointment's place among those a text
names, not to the appointment, so a text of several in which one is written before the one
corrected moves the correction onto another. In a field written by hand, rare.

### A correction follows its appointment (owner, 4 Dec 2026)

On «Fai una review delle implementazioni fatte nella ultima PR che è già mergiata in main» and,
on its two findings, «Si sistemali»: a review of PR #40 after its merge, the code read whole and
the suite, spotless, the forbidden permissions and lint run on `main`, all green. Two findings,
both fixed on `claude/review-fixes`.

- **A correction moved onto another appointment** (§15's Open, from «The review before the
  merge»; `reread` in `DraftCorrection.kt`, used by `FromTextViewModel.readField`). The field's
  readings matched the drafts to the last reading's by their place: of two appointments written,
  the first deleted, the one left took the first's corrections (a title and a place hold whatever
  the words say, so they showed) and lost its own, the ones the reader was looking at. Built as
  the Open box proposed, its two ways together: while the text names as many appointments as
  before, each continues the one in its place (the reader is writing within them: a date or a
  time written anew is theirs again, as before); where it names more or fewer, an appointment
  continues the one read with the same date and start, and one that matches none starts with no
  correction, dropped rather than moved. The one on screen follows its appointment. Pure, in
  `:core:domain`: four cases in `DraftCorrectionTest` (the first deleted; one written before the
  one corrected; one matching none; as many as before, a date written anew), and one in
  `FromTextViewModelTest`, which failed on the code before.
- **The styled clip's branch** (`Clips.text`). It read `item.text`, else, for a styled text,
  `coerceToText`. Android 37's `ClipData.Item` refuses an item with styles and no plain text, so
  the second branch was never taken; and `coerceToText` ignores the styled text anyway and reads
  what the item's address points to, which the comment promised never to do. Now the item's text
  alone; `a styled text copied is pasted as its words` passes unchanged.

Then, on «Sì, aggiorna State e pushalo sulla PR #41»: State still said PR #40 waited for the
owner's merge and Phase 12 was in progress. Phase 12 is now under «Closed since 1.1.0, not yet
released», nothing is in progress, and §11 says Phase 12 is closed. Not archived: the log is 46
KB, under «How it is made»'s ~80 KB, and no release has come since 1.1.0; archive 05 comes with
the next one.

On the pull request's first CI run, «Una delle due CI in corso è fallita»: `the words are read
once the typing pauses, and a burst of keystrokes once` (`FromTextViewModelTest`) failed with the
last state missing from its list, `[""]`, though the test had just waited for that state. The
list is filled by a collector resumed on the reading's thread, the test's wait on its own, and
the test read the list before the other thread had added to it: a race in the test, which
PR #40's runs had won. It now waits for the list too before weighing it.

### The date of «At a glance» stands as the card's label (owner, 7 Dec 2026)

On a screenshot of the owner's home screen, the family's four cards side by side («A colpo
d'occhio» two by two among them): «la data si potrebbe scrivere con lo stesso stile di font usato
nella scritta Spesa in Tetto, se sei d'accordo? Sarebbe più omogeneo con gli altri. Inoltre se si
potrebbe scrivere l'iniziale del giorno in maiuscolo sarebbe ancora più omogenea e penso starebbe
meglio graficamente (so che il default per la data breve in italiano è minuscola ma ti chiedo il
parere di questa cosa, dimmi la tua)».

- **On a tall card the date is Medium in the strong ink** (`WordsParts.dateFace`; `WordsFit`'s
  rank table, rank 4). There it stands at the top of the card, where each card of the family writes
  its label in the strong ink (Tetto's «Spesa» in Medium, Chiaro's place since the same day), and Tempo's was the
  one in the quiet ink, Regular: on the home screen it read as a caption, not as the card's label.
  «Agenda» already sets a date with no clock over it so. On a row (the four-by-one, the cell) the
  date keeps Regular in the quiet ink: there it is a fact at the far edge, beside the title, and not
  a label at the top.
- **The second clock under it follows the date's face** (ADR 0003, decision 15: «in the face of the
  card's date»): Medium on a tall card, in the quiet ink, as on «Agenda».
- **The fit measures the date in the face it is drawn in** (`dateEms`, `dateTwoLineEms`,
  `secondEm`): a Medium date is a few percent wider, and where the longest style no longer fits
  the card takes the shorter one, or two lines, as for any date; nothing is cut.
- **The day's initial stays as the locale writes it, «lun 7 dic»: the owner's question, answered
  no.** The date is the system's `TextClock` (ADR 0003, decision 2), so that it turns at midnight
  exactly with no wake of Tempo's: a `TextClock` writes its pattern and cannot change a letter's
  case, and no pattern of the locale's gives a capital. A capital would need a date written by
  Tempo, redrawn at midnight by a non-wakeup inexact alarm (§9), which on a phone asleep comes
  late: past midnight the card would say yesterday, which is worse than a small letter. The
  locale's case is also what Android's own lock screen writes, and Today, where Tempo writes the
  date itself, already capitalises it.

Verified: `:core:domain`'s and `:widget`'s tests, spotless, and the widget gallery looked at
(the tall forms, the long dates, the second clock); the README's widget pictures regenerated and
looked at.

### 1.2.0, ready to tag (owner, 9 Dec 2026)

**Where it comes from.** The owner approved version 1.2.0 and asked for its release commits on a
local branch, `release/v1.2.0` from `main` (`f4e2be8`, after PR #42), with no push, no tag and no
pull request: the push, the pull request's CI, the merge and the tag are the owner's. The same day
the owner confirmed four checks on the phone done, the four boxes of Open below.

**Done.**

1. **1.2.0, a minor version**, by Semantic Versioning, which `CHANGELOG.md` says Tempo follows:
   features added since 1.1.0 (Phases 9 to 12: the month, Today's two grounds and its compact
   bar, the month under the clock on a tablet, an event from a message and in the reader's words,
   the widgets' finishes); nothing taken away but the month button's switch, which the notes say
   («Changed», first entry). `tempo.versionName=1.2.0`; versionCode 10200, derived.
2. **`CHANGELOG.md`**: Unreleased becomes `## [1.2.0] - 2026-12-09`, the day it was readied (to
   change if the tag comes another day), with two lines at its head as 1.1.0's (what it brings;
   it installs over 1.1.0 with the same key), and an empty Unreleased above it. Reread as the
   body of the release page, for somebody arriving there, and changed only where it read wrong:
   - «Added» begins with the month, then the message and then the reader's words: the words'
     entry came first and leaned on the sheet the message's entry introduces, and it said the
     guide's chapter "is now" «From a message, or in your words», a rename inside the release
     itself. The message's entry no longer names a chapter; the words' says the guide's one
     chapter covers both.
   - «In words» is now «At a glance» without "the name of the clock-face widget in all the apps of
     the family", which the release page's reader cannot follow (as 1.1.0 dropped "the same sizes
     the family's other cards use").
   - A blank line between two entries of «Changed», as between the others; "widget's" with the
     straight apostrophe of the rest (the setting's name, «The day’s note», as the app writes it).
   Nothing else: the owner's entries keep their words. No known fault is in the notes.
3. **`README.md`**: Features "For 1.2", and a line for the event written in Tempo's field (the
   introduction and the pictures had it already, from step 12.4); the Roadmap gains Phases 9 to
   12, the 1.2. No dash.
4. **Open: four boxes closed** on the owner's word of today, which names them as done and not
   each check's result (as for Phases 11 and 12): Today's review on the phone (10 and 11 Nov
   2026); TalkBack on Phase 10's new places, with Phase 11's sheet (Phase 12's field was done on 4
   Dec 2026); the month opened the morning after; «At a glance»'s date as the card's label, on
   the phone (7 Dec 2026). Still open: 1.1's battery check on the phone (with Phase 9's check 9,
   which needs adb), the question on the two-row «In words», the Baseline Profile, «Join».
5. **Archive 05**, at the release as «How it is made» says: this entry is the last of the period.
   The log since 4 Dec 2026, this entry with it, and Phase 12 from §11 go to
   `docs/planning/05-phase-12.md`; Open is reread; the index is written again.

**Not done, and why.** No Gradle run and no review of the code: no code changed since `main`,
whose CI ran on every merge; the pull request's CI runs the release's gates again (formatting,
permissions, tests, lint, the APKs). The README's pictures are not redrawn here: the last change
to what they show (7 Dec 2026, «At a glance»'s date) redrew the widgets' own.

**The owner's.** The push and the pull request, its CI green, the merge; the release workflow's
rehearsal on `main` if wanted (Actions, Release, "Run workflow"); the tag `v1.2.0` on `main`.
Then, as at 1.1.0 (`cf12456`), the entry «1.2.0 released» at the head of the new log and State's
"Released" line.
