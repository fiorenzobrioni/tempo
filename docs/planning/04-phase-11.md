# PLANNING, archive 04: the widgets' finishes, and from a text to an event, 26 November to 4 December 2026

> Frozen on 4 Dec 2026: a closed period of the log, moved here from `PLANNING.md` without
> changing a line. Not edited. The living plan is [`PLANNING.md`](../../PLANNING.md); the index
> of every title is [`README.md`](README.md). Here is the phase the period closed (§11: Phase 11,
> from a text to an event, ADR 0006; TalkBack on its sheet, step 11.7's check 7, not said one by
> one, is carried to the Open list of `PLANNING.md` §15) and §15's log from 26 Nov to 4 Dec 2026:
> the review's fixes checked on the phone, the widgets' finishes and a card's settings, the CI
> through Google's mirror, and Phase 11 from the owner's answers to its checks on the phone.

---

## 11. Delivery phases

Each phase ends with a merged PR, green CI and its acceptance criteria met. Phases 1 and 4 need **testing on a physical device** with real accounts: an emulator's calendar has no sync and no second calendar app.

### Phase 11 — From a text to an event (owner, 3 Dec 2026)

The reader selects a text in any app and picks «Crea evento» / «Create event», or shares it to
Tempo; a sheet over that app proposes the event Tempo read in it, with what the day already holds;
the reader corrects or cancels; the calendar app's editor saves it; back in the sheet, Tempo finds
the event saved and says «Done». The decisions and their reasons are in ADR 0006 and in §15,
«From a text to an event: the owner's answers» (3 Dec 2026), which also says what was weighed and
left out (reading SMS by itself, above all).

**How a step is worked.** One step is one session's work, on one branch for the phase,
`claude/from-text` (created from `main` by step 11.1, used by every step after it). A session
starts by reading: this preamble and its own step; ADR 0006; §15's entry of 3 Dec 2026; the entry
«Step 11.N built» of every step before it (what the previous one left, the API as it stands).
Domain tests are written first, for anything that decides a date, a time or a sentence. A step
ends with `spotlessApply`, then `test`, `:app:lintDebug` and `:app:checkForbiddenPermissions`
green (each its own Gradle run where the memory notes say so), its screenshots looked at, its box
ticked here with one line ("Built on <date>: … in §15, «Step 11.N built»"), that §15 entry written
(what was built, what was measured, what changed from this plan and why, what the next step
finds), the living sections it touched (§2, §4, §5, §8, §10, CLAUDE.md's module table) changed in
place, and one local commit, "Step 11.N: <the step's title>". No push unless the owner asks.

**The phase's rules** (each step keeps them; a step that cannot is stopped and asked):

- No permission and no dependency: the merged manifest's `<uses-permission>` list is the same as
  `main`'s (compared in 11.5's entry). Intent filters only.
- The text is the reader's: held in memory and in the sheet's saved state, never in DataStore,
  never in a file, never in a log line (debug included), never in an exception's message (the
  debug builds' crash page shows messages).
- Never a guessed date (ADR 0006, decision 4): what the parser is not sure of is shown and asked.
- Nothing runs until the reader picks a door; the sheet observes the calendar only while visible
  (§9). No timer: nothing on the sheet disappears by itself.
- Every string in English and Italian; dates and times through the locale's patterns
  (`DateTimeText`), never a fixed order. The new-event colour is the scheme's second one, as
  `NewEventButton`'s: the accent stays "now".

- [x] **11.0 The decisions** (3 Dec 2026). ADR 0006; VISION (System surfaces, Key decisions, Out
  of scope, Possible post-1.0 ideas); this plan; §15's entry; the third door (a typed sentence) a
  box in Open.

- [x] **11.1 Reading dates and times** (`:core:model`, `:core:domain`; no Android, no screen).
  Built on 3 Dec 2026: the model, the reader and its tests; the rules as built are §4.8, what
  changed from this plan and what 11.2 finds in §15, «Step 11.1 built». Rule 5 below changed the
  same day, by the owner's answer: §15, «An hour from 1 to 6 is the afternoon's, with its minutes
  too».
  - **The model** (`:core:model`, `TextDraft.kt`; the shape is the plan's, a better one found while
    building is written in the entry): `TextSpan(start, end)`, character offsets into the text as
    received, end exclusive; `Found<T>(value, span)`; `EventDraft(date: Found<LocalDate>?, start:
    Found<LocalTime>?, end: Found<LocalTime>?, length: Duration?, dateAlternatives:
    List<Found<LocalDate>>, notes: Set<DraftNote>, title: Found<String>?, place: Found<String>?)`
    (`title` and `place` stay null until 11.2; all day = a date and no start); `DraftNote`, a
    sealed type: `NoDate`, `NoTime`, `TimeWithoutDate`, `VagueTime(span)`, `WeekdayMismatch(said:
    DayOfWeek)`, `Past`, `SkippedByClocks` (a time the clocks skip that night), `Cut` (the text
    was longer than the cap); `TextReading(drafts: List<EventDraft>)`.
  - **The reader** (`:core:domain`, package `text`): `TextDates` finds every date and time with its
    span; `TextEvent.read(text: String, subject: String?, today: LocalDate, zone: ZoneId, order:
    NumericDateOrder): TextReading`, pure, with every input explicit (no `Locale`, no clock
    inside). `NumericDateOrder` is `DayMonth` or `MonthDay`; 11.5 derives it from the phone's
    locale (`DateFormat.getBestDateTimePattern(locale, "dM")` putting the month first). In this
    step `read` gives at most one draft and ignores `subject`.
  - **What it reads**, in Italian and English always, whatever the phone's language (an Italian
    message on a phone in English is read), case and accents ignored:
    - dates: `12/12`, `12/12/2026`, `12-12-26`, `12.12.2026`, `2026-12-12`; "12 dicembre", "12 dic",
      "12 dicembre 2026", "giovedì 12 dicembre", "gio 12/12", "il 12"; "December 12", "Dec 12th",
      "12th December", "Thursday, December 12"; "oggi", "domani", "dopodomani", "stasera",
      "stamattina", "today", "tomorrow", "tonight", "this evening"; a weekday alone ("giovedì",
      "lunedì prossimo", "on Monday", "next Monday"); "tra/fra 3 giorni", "tra una settimana", "in
      3 days", "in two weeks";
    - times: `10:30`, `10.30`, `10,30`, `ore 9`, "alle 9", "alle ore 9", "alle 9 e mezza", "alle 9 e
      un quarto", "alle 10 meno un quarto", "alle 3 del pomeriggio", "alle 9 di sera", "a
      mezzogiorno", "mezzanotte"; `3pm`, `3:30 pm`, "at 3", "noon", "midnight"; ranges "dalle 15
      alle 16", "15-16", "tra le 9 e le 13", "from 3 to 4pm", "3-4pm"; a length: "durata 30
      minuti", "per un'ora", "for 45 minutes", "1 hour".
  - **Its rules** (written in a new §4.8, «Reading a text», as built: the living specification of
    the parser, beside §4.6's edge cases):
    1. No year: this year if the date is no more than 30 days behind today (then `Past`: a receipt
       or a reminder of something gone, never moved a year ahead), otherwise next year. A year
       given is kept, and a date before today with it is `Past`.
    2. Numbers: `d/m` unless `order` is `MonthDay`; when both readings are valid dates, the other
       one is the first alternative. One over 12 decides. An impossible date (31/11, 29/02 in a
       year without it) is not a date.
    3. A weekday alone: the first one after today; when today is that weekday, today is an
       alternative. A weekday with a date that disagrees: the date first, `WeekdayMismatch`, the
       nearest date with that weekday an alternative.
    4. Several dates: one after a date label (rule 13) beats every other; then one followed by a
       time beats one alone; one after a deadline's words
       ("entro", "disdetta", "disdire", "annullare", "scadenza", "by", "cancel", "before",
       "deadline") gives way to any other; otherwise the earliest from today on. Up to three others
       are alternatives.
    5. A bare hour 1 to 6 ("alle 3"; no minutes, no leading zero, no am/pm, no "del mattino") is
       the afternoon's; 7 to 12 is as written. "di/del pomeriggio", "di sera", "pm" add 12 to a
       morning hour.
    6. A range sets `end`; a length sets `length`; neither leaves both null (the door adds an hour,
       `CalendarIntents.NEW_EVENT_LENGTH`). A length needs its word ("durata", "dura", "per",
       "for", "lasting", "length"): "20 minuti di anticipo", "15 minuti prima", "arrive 10
       minutes early", "48h before" are never a length, nor a time.
    7. Vague words ("mattina", "mattinata", "pomeriggio", "sera", "in giornata", "morning",
       "afternoon", "evening") are never an hour: `VagueTime` with their span. "stasera" and
       "tonight" give today's date and `VagueTime` unless a time comes with them.
    8. A date and no time: all day, `NoTime`. A time and no date: `TimeWithoutDate` (the sheet asks
       today or tomorrow). Neither: `NoDate`.
    9. A time the clocks skip on that date in `zone` (the spring night): `SkippedByClocks`.
    10. Not dates, not times: a number after "n.", "nr", "n°", "numero", "prot", "pratica",
        "codice", "code", "#", "ref"; a phone number (seven digits or more, their groups split by
        spaces, dots, dashes or slashes: "800.123.123", "02-1234567", "+39 333 123 4567"); an
        amount ("12,50 €", "€ 12", "$12.50"); four digits alone ("1030"); an hour over 23 with
        "h" or "ore" ("48h", "72 ore"); anything after a «not a date» label to the end of its
        line (rule 13). A run of digits and separators is read whole or not at all, never a
        piece of it ("800.123.123" holds no "23.12").
    11. The text is read up to 4,000 characters (`Cut` past them). Unicode is normalized before
        reading (NFC, non-breaking and thin spaces, typographic apostrophes as in "l’11", the
        emoji variation selector U+FE0F, the chat apps' markup around words: `*bold*`,
        `_italic_`, `~struck~`, three backticks), links and email addresses are set aside before
        any date is looked for (a link's "/2027/04/19/" is not a date), and every span points
        back into the text as received.
    12. No regular expression with nested quantifiers over unbounded input: a test reads 4,000
        characters of mixed words and figures well under 100 ms on the JVM, a guard against
        backtracking, not a benchmark.
    13. **Labels.** Messages written from a template put a marker before a value: an emoji or a
        word with a colon. A table (`TextLabels`, both languages, small and general: no
        sender's template in it) gives each marker a role. Date: 📅 🗓 📆, "Data:", "Giorno:",
        "Quando:", "Date:", "When:". Time: ⏰ ⌚ ⏱ ⏲ and the clock faces 🕐 to 🕧 (never read
        as the hour they draw), "Ora:", "Orario:", "Alle ore:", "Time:". Place: 📍 📌 🏥 🏢 🏠,
        "Luogo:", "Dove:", "Sede:", "Indirizzo:", "Presso:", "Location:", "Where:", "Address:",
        "Venue:". Not a date: 📞 ☎ 📱 📲 🆔 💶 💳, "Tel", "Tel.", "Telefono", "Cell", "Numero
        verde", "Phone", "Codice", "Code", "Importo", "Amount". A label never makes a value: what
        follows it (on its line, up to the next label) must still read as its role says, or the
        label is nothing (an emoji as decoration, "🎉 ci vediamo sabato!", changes nothing). A
        value after its label wins over the same kind of value found without one (rule 4 for
        dates); the place's is 11.2's; a «not a date» label silences its line (rule 10). An
        unknown emoji is a space.
  - **Tests** (`TextDatesTest`, `TextEventTest`): every form and every rule above, in both
    languages, each span checked by its substring; today on 31 Dec reading "2 gennaio"; today on
    3 Dec reading "il 2/12" (`Past`, this year); 29/02 in 2027 and in 2028; Europe/Rome's spring
    and autumn nights; `MonthDay` and `DayMonth` on "3/4" and "13/4". And the **corpus**, a list
    of cases in the test source (text, today, expected), so a failure names its case; invented
    messages in the real shapes, no real person's or clinic's name: a public health booking ("Gentile
    assistito, si conferma la prenotazione della prestazione VISITA CARDIOLOGICA per il giorno
    12/12/2026 alle ore 10:30 presso Poliambulatorio San Luca, Via Roma 3. Per disdire entro
    48 ore…"), a dentist's reminder, a hairdresser's, a car service ("tagliando"), a restaurant's
    booking, a school meeting, a courier's window ("tra le 9 e le 13"), a friend on WhatsApp ("ci
    vediamo giovedì alle 8 da Marco"), a UK surgery ("Your appointment is on Thu 12 Dec at
    10:30"), a US dentist ("12/5 at 3pm"), a meeting email; and three with no appointment: a
    one-time code ("Il tuo codice è 482913, valido 10 minuti"), a bank's movement, an offer with
    no date. Three more for the labels (rule 13), each a template of its own and none copied from
    a real message: a booking confirmation with emoji labels on their own lines (date and time on
    one line, the place on the next starting with "via …", a «not a date» line with two toll-free
    numbers written with dots, "*20 minuti*" of early arrival in bold, a link, a booking number);
    a courier's or a workshop's with word labels ("Data: … / Orario: dalle … alle … / Indirizzo:
    …"), in English for one and Italian for the other; and a chat message with decorative emoji
    only, which reads as if they were not there. 11.2 adds the title and place columns to the
    same cases.

- [x] **11.2 Reading the title, the place, and more than one appointment** (`:core:domain`).
  Built on 3 Dec 2026: the lexicon, the places, the titles, a draft for each appointment and their
  tests; the rules as built are §4.8's 14 to 16, what changed from this plan, what it does not
  read and what 11.3 finds in §15, «Step 11.2 built». Its one question was answered the same day:
  §15, «An evening's word moves an hour from 7 to 11 to the evening».
  - **The title.** A lexicon of appointments, both languages, with what follows them (an adjective
    or "di/del/della …", up to three words): visita, controllo, esame, ecografia, prelievo,
    analisi, vaccinazione, terapia, colloquio, riunione, incontro, lezione, udienza, cena, pranzo,
    aperitivo, tagliando, revisione, consegna, ritiro; appointment, visit, check-up, exam, scan,
    test, meeting, interview, class, hearing, dinner, lunch, delivery, pickup, service. People by
    their trade (dentista, medico, oculista, pediatra, parrucchiere, barbiere, estetista,
    veterinario, commercialista, notaio, avvocato; dentist, doctor, GP, hairdresser, vet,
    accountant, lawyer) give the title themselves; "appuntamento dal/con X", "appointment with X"
    gives "X". Words in capitals ("VISITA CARDIOLOGICA") come out as a sentence ("Visita
    cardiologica"); the first letter is a capital. The formulas are skipped ("Gentile …", "Le
    ricordiamo", "Si ricorda", "Promemoria", "Reminder", "Dear …", "This is a reminder").
    Nothing in the lexicon: a **weak word** (prenotazione, appuntamento, booking, reservation,
    appointment, alone) with **the place of care or business** that sent it: "presso X", or a
    line of the text (the signature at its foot, as a rule) holding Ospedale, Clinica, Casa di
    cura, Poliambulatorio, Centro medico, Studio, Laboratorio, ASL, ASST, ATS, AUSL, Farmacia,
    Officina, Salone, Hospital, Clinic, Surgery, Practice, Centre, Center, Garage. Then the title
    is "Appuntamento · X" ("Appointment · X" when the words read were English): what the message
    does not say (which visit) is not invented. Neither: the email's `subject` when there is
    one, else the first sentence
    without the date, the time and the place, cut at a word under 60 characters. Always a title,
    found or made, so the field is never empty (an empty text has none, and 11.5 never opens).
  - **The place.** "presso …", "c/o …", "in/a via, viale, piazza, corso, largo, vicolo, strada,
    località …" with the number after it, "at … Street/St/Road/Rd/Avenue/Ave/Lane/Square", "at
    the …" when a capital follows; a street word at the start of a line with the number after it
    ("via Roma 3, Milano"); and, after a place label (11.1, rule 13), the rest of its line
    whatever it says ("📍 Ospedale San Luca", "Indirizzo: Corte dei Miracoli"), the label's
    place beating any other. It ends at a full stop, a new line, a date, a time or the next
    label, and under 80 characters; a comma does not end it ("via Roma 3, Milano"). None found:
    none (never the name of a sender or a city alone). What follows a place on other lines
    ("Accettazione: Palazzina B, piano 0") is not read into it: it travels with the text.
  - **More than one appointment.** Two or more dates, each with its own time and its own word from
    the lexicon nearby ("prima visita il 5/1 alle 9, controllo il 12/1 alle 9"): one draft each,
    in the text's order, up to five. A date with no lexicon word of its own stays an alternative
    of the draft before it (rule 4 of 11.1).
  - Phone numbers, emails, links, booking numbers are never read into a field: they stay in the
    text, which travels whole as the description (11.3, 11.4).
  - **Tests**: each lexicon word once in each language; the formulas skipped; capitals to a
    sentence; the weak word with the place of care, and with none; the fallback cut at a word;
    the subject used and given way to; every place form, the labelled one first, and where each
    ends; two and three appointments, and the date that stays an alternative; the
    corpus's title and place columns filled in for every case.

- [x] **11.3 The draft's day and its door** (`:core:model`, `:core:domain`, `:core:calendar`).
  Built on 3 Dec 2026: `DraftDay`, `FilledEvent`, the filled-in insert and their tests; which
  times an all-day insert is given, settled from the platform editor's source, is §4.7; what
  changed from this plan (the answers' shape above all) and what 11.4 finds in §15, «Step 11.3
  built».
  - **The day** (`:core:domain`, `text/DraftDay.kt`): `DraftDay.of(begin, end, allDay, day:
    AgendaDay, now)` → a sealed answer the sheet says in one sentence: `Free` (nothing that day);
    `Fits(before: event?, gap: FreeGap)` (the event falls in free time; the gap from `FreeTime`);
    `Overlaps(first: event, others: Int)`; for an all-day draft `Holds(count, first: event?)`;
    with, beside any of them, the day's own all-day events by their first title ("Holidays" across
    the date is worth saying). No answer for a date before today (`Past` speaks). The
    `AgendaDay` comes from `AgendaBuilder.days` with the reader's filter: hidden calendars and
    declined invitations count as they count on Today. Tests: each answer; an event crossing
    midnight into the date; an all-day event of another zone (§4.2: read in UTC); the overlap with
    two and with five; a draft with no end (an hour).
  - **The door** (`CalendarIntents`): `insert(draft: FilledEvent)` beside today's `insert(begin,
    end)`, where `FilledEvent(title, place?, description?, begin: Instant, end: Instant, allDay:
    Boolean)` is built by the sheet from the draft as corrected. Extras `Events.TITLE`,
    `Events.EVENT_LOCATION`, `Events.DESCRIPTION` (absent when null), `EXTRA_EVENT_BEGIN_TIME`,
    `EXTRA_EVENT_END_TIME`, `EXTRA_EVENT_ALL_DAY`. An all-day event's millis: settle from the
    AOSP calendar's editor source (read over `curl`, as the memory notes say) which millis it
    reads for an all-day insert (the date's midnight in the phone's zone, or in UTC), pin it with
    a test in a zone west of UTC, east of it and at UTC, and leave the owner's apps to 11.7.
    Robolectric tests: the extras present and absent; a description of 4,000 characters whole.
  - §4.7's table gains the row; §6 names `DraftDay`.

- [x] **11.4 The sheet** (`:feature:fromtext`, `:core:data`).
  Built on 3 Dec 2026: the module, `attachMessage`, `DraftEdit` (the draft as corrected and its
  two instants, in `:core:domain`), the view model, the sheet and their tests; what changed from
  this plan (the view model's `start`, a wrong weekday's words, where the switch stands, «Choose a
  date», two shared pieces) and what 11.5 finds in §15, «Step 11.4 built».
  - **The module**: `feature/fromtext`, `tempo.android.feature`, namespace
    `com.callbackdev.tempo.feature.fromtext`, depending on `:core:calendar` (as `:feature:month`);
    in `settings.gradle.kts`, §2 and CLAUDE.md's module table. It holds the sheet and its view
    model; the activity is 11.5's, in `:app`.
  - **The setting**: `UserSettings.attachMessage` (default true), stored only when false (§5's
    rule), changed only by the sheet's switch; backed up with the settings file (§5 updated).
  - **The view model** (`FromTextViewModel`, Hilt): takes the text, the subject, today, the zone
    and the numeric order (`start(…)`, called once by the activity; the text kept in its
    `SavedStateHandle`); reads it (`TextEvent.read`, off the main thread); reads the chosen date
    (`CalendarSource.read(AgendaWindow.of(date, date, zone))`, the reader's filter from
    `SettingsRepository`) into `DraftDay`; reads again on every correction of the date or the
    times and on `CalendarChanges` while the sheet is started. Reading is a function of the text
    that can be called again with another (Phase 12's field calls it as the reader types): the
    state holds no assumption that the text came from outside. No permission: no read, the state
    says so. State immutable: `Proposal(draft as corrected, which of n, day: DraftDay?,
    dayUnknown: Boolean, attach, canOpen)`, `NoDate(title made, text)`; 11.5 adds `Done`.
  - **The sheet** (`ModalBottomSheet`, as `MonthJump`), top to bottom: the title, editable in
    place; the date and the times as chips (the M3 date picker and time picker in dialogs; an «All
    day» switch); the place, editable, drawn only when there is one or the reader adds it; the
    day's sentence (or, with no permission, "Tempo can't read your calendar, so it can't show
    this day"); the notes, one quiet line each; «From the message», the text with what was read
    underlined (the scheme's second colour); the «Attach the message» switch with its line
    ("It goes in the event's notes, and wherever your calendar syncs"); the buttons, «Cancel» and
    «Open in calendar» (`secondaryContainer`, as the new-event button). The sheet scrolls inside
    itself; the buttons stay at its foot.
  - **A touch on an underlined part**: a small menu, «Change» (the picker for it) and «Not this»
    (the part is dropped: the next alternative takes its place, or none). Alternatives also as
    chips under the date ("Or: Fri 13 Dec").
  - **Several appointments**: "1 of 2" beside the title, and a way to the other.
  - **No date**: "I couldn't find a date in this text." with the title made from it, «Choose date
    and time» (the date picker, then the proposal as usual) and «Close».
  - **No calendar app takes a new event** (`CalendarIntents.canOpen` on the insert, false): the
    proposal stays readable, «Open in calendar» is not drawn, and the sheet says "No calendar app
    on this phone can create the event."
  - The words, in English and Italian (the step writes them all; these fix the voice): «Create
    event» / «Crea evento»; «Open in calendar» / «Apri nel calendario»; «Attach the message» /
    «Allega il messaggio»; "That day is free." / "Quel giorno sei libero."; "It overlaps
    Meeting, 10:00–11:30." / "Si sovrappone a Riunione, 10:00–11:30."; "You're free from 9:30 to
    12." / "Sei libero dalle 9:30 alle 12."; "12 December is a Friday." / "Il 12 dicembre è un
    venerdì."; "This date has passed." / "Questa data è già passata."; "I couldn't find a date in
    this text." / "Non ho trovato una data in questo testo." Plurals where a count appears ("and 2
    more" / "e altri 2").
  - **Tests**: the view model with a fake source (as Today's and the month's); `FromTextScreenTest`
    from states: every state and every note drawn, `assertAccessible()`, `walkPage()` at twice the
    text size, on an open foldable and on a phone on its side; screenshots in
    `feature/fromtext/build/screenshots`, looked at, in both themes; `ContrastTest` gains the
    underline's ink if it is a new pairing.

- [x] **11.5 The two doors and the way back** (`:app`).
  Built on 3 Dec 2026: `FromTextActivity` and its two filters, the hand-off, «Done» from the
  calendar's own row, `docs/device-checks/from-text.md`, and their tests; what was measured (the
  tasks and Back from the platform's source, the cold start, the permissions against `main`'s),
  what changed from this plan (the saved event found by its id in `WayBack`, not by `NewEvents`;
  the read on the way out awaited; the numeric order from the phone's locale) and what 11.6
  finds in §15, «Step 11.5 built».
  - **The activity**: `FromTextActivity` (`@AndroidEntryPoint`), theme `Theme.Tempo.Sheet`
    (translucent, no title, the reader's appearance applied as `MainActivity` applies it), label
    «Create event» / «Crea evento» (`from_text_label`), exported, `excludeFromRecents`,
    `taskAffinity=""`. Two filters: `android.intent.action.PROCESS_TEXT` and
    `android.intent.action.SEND`, each with `category.DEFAULT` and `mimeType="text/plain"`. It
    reads `Intent.EXTRA_PROCESS_TEXT` (a `CharSequence`) or `Intent.EXTRA_TEXT` with
    `Intent.EXTRA_SUBJECT`; an empty or missing text finishes it at once. It returns no text to
    the selection (`RESULT_CANCELED`). `setRecentsScreenshotEnabled(false)` in `onCreate`. Measure
    and write in the entry which task each door opens it in (the selection's starts it for a
    result, in the caller's task) and where Back goes: always to the app the text came from.
  - **The hand-off**: «Open in calendar» builds the `FilledEvent` (the description the text when
    the switch is on), records `NewEvents.keys` over every calendar (no filter: an event saved in
    a calendar the reader hides on Today is still found) for the dates from the earlier of today
    and the draft's date, less a day, to the later of them plus 31 days, and starts the insert.
  - **The way back**: at the next `ON_RESUME`, and on `CalendarChanges` for `REVEAL_WINDOW` after
    it (Today's window: a calendar app writes the provider a moment after its page closes), the
    same dates are read again and `NewEvents.first` names the new event. Found: `Done`, drawn from
    the provider's row (its title, date and times as saved, not as proposed): "Done: it's in your
    calendar." / "Fatto: è nel tuo calendario.", «See in calendar» (`CalendarIntents.view`) and
    «Done» / «Fine»; with another appointment left, "There's another appointment in the message"
    and «Propose it». Not found: the proposal again, as it was, nothing said. `Done` stays until
    Back or «Done».
  - **Tests** (Robolectric, `FromTextActivityTest`): each door gives the view model its text (and
    the subject); an empty text finishes; the label in both languages. `:app:assembleDebug`
    installable.
  - **Documents**: §8 gains the two doors; §10 a row ("the activity's two intent filters: not
    permissions"); the merged manifest's `<uses-permission>` lines compared with `main`'s and
    the result written in the entry. `docs/device-checks/from-text.md`, in the shape of
    `calendar-intents.md`: 11.7's checks, each with what is expected.
  - The cold start the doors cause runs `TempoApplication.onCreate` (`widgets.start()`, the
    previews' check): look at what it does on that path, and write in the entry whether anything
    there should wait (a measure on the phone joins 11.7).

- [x] **11.6 The guide, the README and the changelog.**
  Built on 3 Dec 2026: the guide's chapter «From a message» with its icon, the README's picture
  (the sheet over the message it came from), its paragraph and its feature, the changelog's
  entry; by the owner's word built here only as far as the picture needed, the gates left to the
  pull request's CI; the pull request opened. In §15, «Step 11.6 built».
  - **The guide**: a chapter after «handover»'s, «From a message» / «Da un messaggio»: the two
    doors, what Tempo reads and that it reads nothing else, that nothing is kept, that the last
    word is the calendar app's, that the attached message goes into the event and with it wherever
    the calendar syncs. Its test and screenshots, in both languages.
  - **The README** (no dashes, the house rule): a screenshot `docs/screenshots/from-text.png` by
    a `ReadmeScreenshots` class in `:feature:fromtext` (the public health booking of the corpus,
    in English, on a day with an event before it), a row in the table with its caption, and the
    privacy paragraph saying that Tempo reads a text only when the reader hands it one.
  - **The changelog**: `[Unreleased]`, Added, in the shape of the entries there.
  - The first run gains nothing: the feature is found in the selection menu and in the guide.

- [x] **11.7 On the phone, before the merge** (owner; the APK of the branch from Android CI).
  `docs/device-checks/from-text.md`, in short: (1) «Crea evento» in the selection menu of
  Messages (Samsung's and Google's), WhatsApp, Gmail, Chrome; Share → Tempo from the same apps,
  Gmail's with its subject as the title when the body has none. (2) The proposal on the corpus's
  shapes in Italian and English, the phone in Italian and in English. (3) The hand-off to Samsung
  Calendar and to Google Calendar (and any other calendar app on the phone): every field arrives;
  an all-day event lands on its date, and is one day long (§4.7, «A whole day handed over»; §15,
  «Step 11.3 built», says what to change if an app shows the day before, or two days). (4) Saved: «Done» with what was saved; left unsaved: the
  proposal again; Back from the sheet returns to the app the text came from. (5) The recents show
  no message in the sheet's thumbnail. (6) With the calendar permission off: the proposal, and the
  line about the day. (7) TalkBack on the sheet: the order, the underlined parts, the switches. (8)
  The cold start from the selection menu feels immediate. Then the pull request, the phase's
  title, the owner's merge. Done by the owner on 4 Dec 2026 (§15, «Phase 11 checked on the
  phone»): "mi sembra ok", on the whole.

---

## 15. Decisions log and open questions

### Log since 26 Nov 2026, after archive 03

### The review's fixes checked on the phone (owner, 26 Nov 2026)

The APK of commit `56299ca` (PR #36: the fixes of the review before Phase 10's merge, in archive
03, §15, «The review before Phase 10's merge: seven findings»), from the CI's run of the push.
The owner: "I tried the APK and everything is fine". The word is on the whole. Three things had
been named as worth a try, since the fixes changed an APK already checked: a declined invitation
under way with «Show declined» on, a keyboard's focus going up the agenda under the compact bar
(the tablet upright, with a keyboard), and the month opened again the morning after. Which of
them were tried was not said, and the third cannot have been on the day the fix was made: it
waits for a midnight, and its wait is the one part of the fix no test draws (the predicate is
pinned). It is a box in Open.

The pull request's own run of that commit failed in a minute and was run again: Maven Central
answered HTTP 429 while Robolectric fetched its Android 15 image, before any test ran
(`:core:calendar`, the first module to need it); the push's run, started three seconds earlier,
had fetched it and was green. The same commit, `main` unmoved since the branch left it. If it
comes back often, `gradle/google-maven-mirror.init.gradle.kts` is there for it and the workflow
does not use it yet: the owner's call.

With this entry the phase's pull request is ready for the owner's merge.

### A finish for the widgets' ground (owner, 1 Dec 2026)

The owner, for the whole family, after trying the finishes on the step counter's cards: "the
differences between the finishes show and keep a premium, clean look. Go on and build them in
the other apps of the suite". Proposed on a design canvas on 30 Nov 2026 (five finishes, three
kept), reworked after the first phone test (the first Glow and Aurora could hardly be told from
a flat card), and built here as there, on Tempo's own card.

- `WidgetFinish` and `widgetGround` in `:core:designsystem` (`WidgetFinish.kt`): the finish
  computed in OKLCH from the card's colour, every ink kept at 4.6:1, every finish moving the
  card by 0.06 or more in OKLab (`WidgetFinishTest`, on the seven colours and both dresses'
  surfaces). `GroundPainter` in `:widget` paints it (the ground at a quarter of the pixels, the
  glass's thread at full size). `WidgetLook.finish`, stored per widget (`finish_<id>`); a card
  placed before reads as flat, and a new one is flat.
- What is Tempo's own: the calendars' marks. On a finished card their colour is stepped to 3:1
  against the colour of the ground that asks the most of it, not against the base
  (`WidgetPalette.onGround`), so a mark at the lit corner keeps its contrast. The dial needs
  nothing: its face is painted on a transparent ground.
- The widget's settings gain a «Finish» group after the background, four tiles side by side
  (two over two at a large text size). English: Flat, Glow, Glass, Aurora; Italian: Piatta,
  Luce, Vetro, Aurora. `WidgetGalleryTest` draws every finish (`widget-finish-*.png`); the store
  test keeps it.

ADR 0003, decision 16; §7 «Rendering»; a box in Open for the phone.

### The finishes reviewed: the aurora two lights, and the small things (owner, 1 Dec 2026)

The owner asked for a review of the finishes on the family's first card, the step counter's ("of
the code, its correctness and any bugs, and of how the new backgrounds are drawn: whether they
can be better and more incisive, keeping a premium, clean design"), then: "apply the new Aurora,
the glass's foot and points 1 to 3, and fix in the best way every small thing you found, to keep
the app premium and cared for in every detail. The same work, the small things included where
the other apps have them, for all the other apps after my test". Tested there on the phone the
same day ("everything is fine"), and brought here, each point checked on Tempo's own card before
it was changed. The colours and the rule are the family's, so what was measured there holds
here; the figures below are from Tempo's own gallery, pixel by pixel against the flat card
(OKLab, the content left out).

- **Aurora, two lights.** From red to green its second corner was the card's own colour made
  deeper, and depth in the lower right is Glow's shape: on those cards the aurora was Glow with
  a tint (0.052 from Glow on terracotta, Tempo's default, 0.049 on green; 0.034 from the flat
  card on green, the faintest of the three where it is called the liveliest). That corner is now
  the card's own colour as a light, fuller and as light as the inks allow (Glow's source, in the
  opposite corner), and an aurora deepens nothing: 0.10 from Glow on terracotta and on green,
  0.052 and 0.043 from the flat card. A terracotta's first corner turns toward amber, where a red
  has room before olive, rather than away from it to a rose no warm card has, and its own light
  leans to red: this is what a new «At a glance» in the default colour shows. The other colours,
  the surfaces and Glow are as they were: the gallery's flat and Glow pictures are the same pixel
  for pixel.
- **The foot of a white pane of glass** takes the app's hue (it was the surface's own grey a
  tenth darker, a shadow; ADR 0003 already said «never grey» of a white card's tints).
- **The glass's thread in three pieces**: the strip painted at full width weighed more than the
  ground under it (about 275 KB against 110 KB on a four-by-two card, at 2.6 density and a 28 dp
  corner), which the quarter-size ground was there to avoid. A card now carries the strip's two
  ends and a sliver of its run, stretched between them: a sixth of the weight, the same thread to
  within a level of alpha. Where a card reads right to left (the phone's language, or the app's)
  a row is laid out from the right and would set each end in the other's corner, turned the
  wrong way: there the card carries the whole strip, which reads the same from both sides.
- **One picture at every opacity.** A finish was computed for the inks the card wrote with, and a
  see-through card bound none: at 49% a Glow's light jumped under the reader's finger, and no
  longer matched its tile. It is now computed for the inks of the ground at full solidity,
  whatever the opacity, which only thins it. At no opacity a card has no finish (it sent bitmaps
  of nothing at every repaint).
- **An ink under the bar is owed what the flat card gives it** (`Shades`): one such ink used to
  free every colour of every ink. No dress has such a card; a wallpaper's scheme may.
- **Tempo's own: a calendar's mark against both ends of the ground.** `WidgetPalette.onGround`
  stepped a calendar's colour to 3:1 against the end of a finished ground that asks the most of
  it, the lightest under light inks. A black calendar reads 3:1 against the lit corner of a dark
  card as it is, from the dark side (3.05 on a blue Glow), and was left black on the rest of the
  card, 1.2 against its deep corner; the aurora's lights would have added green and ochre to
  the cards where that happens. A mark that the direct step leaves short at the other
  end is now stepped from there first (`markFar`); every other mark is the colour it was.
  Computed, not seen on a phone; pinned by a test on nine calendar colours, black and white
  included, on every finish and ground.
- **The settings' tiles**: keyed by what they paint, not by the dress (with wallpaper colours on,
  its schemes are new objects at every composition and all four were repainted each time); four
  in a row from a 360 dp phone (a tile keeps 64 dp at the default text size, was 72, which a
  360 dp phone missed by two), two over two at a larger text.
- **Tests**: `GroundPainterTest`, on the painted bitmap (every finish 0.03 from the flat card on
  average, and from each of the others; Glow and Aurora 0.06 apart on a colour; one picture at
  every opacity; the thread's pieces against the whole strip, their weight, and a card composed
  from the right; the marks); in `WidgetFinishTest` the aurora never deepens a colour and turns
  no hue to olive, whatever the colour, the glass's foot, the ink that is owed; in
  `WidgetConfigScreenTest` every finish has its tile, a tile is picked and kept, one row at
  360 dp, two over two at twice the text. `WidgetFinishTest`'s 0.06 is now said for what it is,
  the reach of the palette, a colour that may stand in one corner only.

The README's pictures show flat cards and the top of a card's settings, above the finishes:
nothing in them changed. ADR 0003, decision 16, as it now is; §7 «Rendering»; the phone's box in
Open carries what to look at.

### The finishes checked on the phone (owner, 1 Dec 2026)

The APK of commit `40ae315` (PR #37), from the CI's run of the push. The owner, after the same
review was tried on the family's first app and replicated on each of the others: "I did all the
checks named, for all the apps. You can close all the phone test items". The checks named for
Tempo were the box's own (each finish on the two cards, the calendars' marks at the light corner
of Glow and of Glass, the thread on the launcher's corner, the four tiles), the review's four
(the aurora on terracotta, green and ochre, told from Glow; the thread with no seam where its
three pieces meet; a card under 50% opacity; the tiles in one row) and one of Tempo's own: the
mark of a black or very dark calendar on a card with Glow, which «The finishes reviewed» now
checks against both ends of the ground. The box in Open is ticked.

With this entry the pull request is ready for the owner's merge.

### The CI goes through Google's mirror, and runs once for a push (owner, 1 Dec 2026)

The owner, after two runs in the family stopped the same day on Maven Central's 429 before a
test had started (Robolectric's Android image on one app, a jar of Robolectric's on another;
here it had been 26 Nov 2026, «The review's fixes checked on the phone», which left the mirror
as "the owner's call"): "do those changes, so we close that annoying problem at the root. Do it
for all the repos". Two changes to the workflows, the same in the family's apps.

- **Every Gradle run asks Google's mirror of Maven Central first.**
  `gradle/google-maven-mirror.init.gradle.kts`, written for the cloud sandbox, is copied into
  Gradle's `init.d` by a step of `android-ci.yml` and of `release.yml`, so no command can
  forget it. Tried here before the push: one resolution, refreshed, sent 364 requests to the
  mirror and none to `repo.maven.apache.org`.
- **Only `main` runs on a push.** A branch with a pull request open ran twice for every push,
  once for each event, and the two fetched the same jars at the same moment. A branch with no
  pull request is run by hand (`workflow_dispatch`, already there). What changes for a
  branch's APK: the pull request's run builds it, on the branch merged with `main` as it
  stands.

CLAUDE.md says both.

### A card's settings: the process's work, and settled as they close (owner, 1 Dec 2026)

The owner, of the cards of the whole family: "when I change a widget, in its size or in its
settings (colour, opacity, finish), and leave with Done or with back, it does not always update
the widget at once. Often I have to wait many seconds, or the wake from standby. Is the current
redraw code right or not?". Read first in the family's first app, against the source of Glance
1.2.0, changed there and tried by the owner on a Samsung S24 Ultra, One UI 9.5 ("not instant,
but better than before"); then "replicate the fix on the other four apps", after a reread of the
first that put two things right. What is here is the reread form.

- **The save and the repaint are the process's work.** They ran in the settings screen's own
  scope, which ends with the screen: a choice followed at once by «Done» or back could be saved
  and never repainted, or not saved at all. `SettingsWork` (`TempoWidgets.applyLook`) does the
  saves one at a time, in the order asked; a repaint follows its own save, off the main thread,
  and no save waits for a repaint.
- **The card settles as the screen closes.** Nothing repainted then, so one request that did
  not get through left the card as it was until something else repainted it. It is repainted
  once more at `onPause` («Done», back, the home gesture), after every save still on its way,
  if the visit changed it.

Not reached, and said to the owner: the second or few a new Glance session takes to draw, and
a resize, which is Glance's own work. A failed repaint still says nothing here: no log for now,
the owner's word. `SettingsWorkTest`; ADR 0003, decision 17; §7 «Update strategy»; a box in Open
for the phone; `CHANGELOG.md`.

### A card's settings checked on the phone (owner, 1 Dec 2026)

The APK of commit `2fea661` (PR #37), from the pull request's run. The owner, of the whole
family: "all tried, but for Saldo", and "close the open points of the tests of all the apps,
apart from Saldo". What was named for Tempo: a choice, then «Done» at once; a choice, then back;
the opacity dragged, then the home gesture; several choices in a row, the card on the home
screen each time the one the settings showed last. On the first app the owner had said of the
same work "not instant, but better than before": what is left is the time a Glance session
takes to draw. The box in Open is ticked.

With this entry the pull request is ready for the owner's merge.

### From a text to an event: the owner's answers (owner, 3 Dec 2026)

The owner asked whether Tempo could read the SMS that arrive and, when one is an appointment,
offer to put it in the calendar. Answered in a brainstorm before any plan: reading messages by
itself is left out (Google Play grants the SMS permissions to the default SMS app and a few
exceptions, a calendar app not among them; every message, one-time codes and the bank's included,
would be Tempo's to read; a receiver would run on each one; and WhatsApp and email would stay out
anyway). The alternative proposed, and taken: the reader hands Tempo a text, and Tempo proposes
the event. The reasons and the decisions are ADR 0006; the plan is §11, Phase 11.

The owner's four answers, to the four questions of the brainstorm:

1. **Both doors**: «Crea evento» in the text selection menu and Share → Tempo.
2. **The message attached to the event's description: on** by default.
3. **The menu's words: «Crea evento»** («Create event» in English).
4. **The third door** (a sentence typed in Tempo): "mi piace ma lasciamo per dopo in una fase
   successiva". A box in Open.

And how to plan it: "the planning detailed, so that each step can be started in a new session by
saying «implement 11.x»". So each step of Phase 11 names its module, its classes, its rules, its
tests and its words; the preamble says what a session reads first and how it ends.

**What the plan decided beyond the brainstorm**, each with its reason, for the owner to overturn:

- **The menu entry is always there**; when no app takes a new event, the sheet says so. The
  brainstorm said the entry would not appear: keeping it in step with apps being installed and
  removed needs a receiver for package changes, background work for a case no phone of the owner
  has. The sheet's sentence is as honest and costs nothing.
- **«Attach the message» is remembered**, one key in the settings file, stored only when off: a
  reader who never wants it should not turn it off every time.
- **The way back looks in every calendar**, hidden ones included: the reader chooses the calendar
  in the calendar app, and «Done» must not miss an event saved in a calendar hidden on Today.
- **Nothing disappears on a timer**: «Done» stays until Back or «Done» (a timed close is
  unreadable to a slow reader and to a screen reader).
- **A bare hour 1 to 6 is the afternoon's** ("alle 3" is 15:00): how appointments are written in
  Italian; a written "03:00" or "del mattino" keeps the morning.
- **A date without a year within the last 30 days stays this year, and is said to be past**: a
  message about something gone is not moved a year ahead.
- **Android's `TextClassifier` and ML Kit are not used**: the first varies by maker and language
  and cannot be pinned by tests; the second is a dependency that downloads models.
- **No recurrence read from words** ("ogni lunedì"): the calendar app's editor sets it.

**The apps looked at** (from what is known of them, not measured): Fantastical's natural language
with its live preview (the third door's model, later); Todoist's underlined words that a touch
undoes (the sheet's underlines and «Not this»); iOS's detected dates with the day's preview (the
day's sentence, which Tempo says in words, as the family does); Gmail's events made by itself on
the server (what Tempo does not do); Android's smart selection, a «Calendar» chip on a selected
date that carries the date alone (the menu's place, with the title, the place and the day added).
What none of them does together, and Tempo does: the day said in a sentence, overlaps included;
never a guessed date; «Done» checked on the calendar itself; Italian read as well as English.

Step 11.0 is done with this entry: ADR 0006, VISION (System surfaces, Key decisions, Out of scope,
Possible post-1.0 ideas), §11's Phase 11, the State line, the box in Open. **What 11.1 finds**:
no code of Phase 11 yet, no branch; `CalendarIntents.insert(begin, end)` and
`NEW_EVENT_LENGTH` as they are; `NewEvents` (package `today`) and `FreeTime`, `AgendaBuilder.days`
ready to be used by 11.3 to 11.5 as they stand.

### Labels in a template, and the third door a phase (owner, 3 Dec 2026)

**The labels.** The owner brought a kind of message they receive for medical visits, with
invented data, as a general case and not one to fit the parser to: a booking confirmed by a
hospital, its date and time after 🗓️ and ⏰ on one line, the place after 📍 on the next ("via …
20, Milano"), a booking number, two toll-free numbers written with dots after 📞, "*20 minuti*" of
early arrival in WhatsApp's bold, "48h prima", a link, the documents to bring, the hospital's name
as the signature; no word saying which visit. Asked: had emoji been foreseen, and is it better to
foresee them.

Read with the plan as it stood: the date and the time right (a date followed by its time), the
booking number set aside (rule 10). Three gaps: the place lost (the rule wanted "in via …", and
the line starts with "via" after the emoji), the title poor (no word of the lexicon: the first
sentence, "La prenotazione n. … è confermata"), and traps a careless parser falls in ("20 minuti
di anticipo" as a length, "800.123.123" read in pieces, "48h" as an hour, a date inside a link).

The answer given, and taken: an emoji is one kind of **label**, as "Data:" or "Indirizzo:" is;
messages written from a template put one before a value. Labels confirm and rank a value, never
make one (a decorative emoji changes nothing), let a place be any words after its label, and
silence a line (📞, "Tel"). An emoji the table lacks is a space: the plain rules still read the
date and the time. Written into the plan: 11.1, rules 4, 6, 10 and 11 extended and rule 13 new,
three cases added to the corpus (templates of their own, none copied from the owner's message);
11.2, the place after its label or a street at a line's start, and the title from a weak word
with the place of care or business that sent it ("Appuntamento · Ospedale …": the message does
not say which visit, so Tempo does not invent it). What follows a place on other lines
("Accettazione: Palazzina B") is not read into it: with «Attach the message» on, it travels with
the text. ADR 0006, decision 2, names the labels.

**The third door, a phase.** The owner asked whether the typed sentence had been planned as a
phase or a step, not to lose it: "poter inserire un testo a mano o copiato in precedenza mi sembra
una bella aggiunta… un fast insert direttamente da una casella di testo". It was a box in Open; it
is now §11's Phase 12, «An event written in Tempo», after Phase 11: outlined, with the three
questions its step 12.0 asks (where the field opens, the pasted text, the attached message) and
their proposals, and written in Phase 11's detail by 12.0 at Phase 11's close, on the sheet as
built. 11.4 gained one line so Phase 11 keeps it possible (the sheet reads whatever text it is
given, as often as given). The box in Open is ticked; VISION's idea and ADR 0006 point to the
phase.

### Step 11.1 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.1". Built on `claude/from-text`, created from `main` by this step
as the plan says. No Android, no screen, no string: nothing the reader sees changes yet.

**What was built.** In `:core:model`, `TextDraft.kt`: `TextSpan`, `Found<T>`, `NumericDateOrder`,
`EventDraft`, `DraftNote`, `TextReading`. In `:core:domain`, package `text`, seven files and about
two thousand lines: `TextEvent` (the one public door, `read`), and `internal` under it
`TextTokens` (the text cut into tokens that keep their place), `TextDates` (the pass that finds
every date, time, length and vague word, then the labels, the deadlines and the pairs), `Days` and
`Clocks` (`TextDays.kt`, `TextClocks.kt`: the forms), `TextWords` (the vocabulary of both
languages) and `TextLabels` (rule 13's table, with the place's labels ready for 11.2). The parser
is written by hand, with no regular expression at all: rule 12 holds by construction, and every
token carries its offsets, so rule 11's "every span points back into the text as received" needs
no map from a normalized copy (there is no copy: the text is never rewritten, the tokens fold
what they read). The rules as built are §4.8, the living specification from now on; §5, §6 and
CLAUDE.md's module table name the new types.

**What was measured.** 111 tests of the reader: `TextDatesTest` (61: every form and every rule on
what is found, each span checked by the words it covers), `TextEventTest` (30: which date and time
are the event's, the notes, the three zones on Rome's two nights, the cap, the spans) and the
corpus (`TextCorpus`, 20 invented messages, one test each by name: the eleven the plan lists, the
three with no appointment, the four for the labels, the word labels once in each language, and
two more: a message of one line with the phone number before the date, a visit said in words).
The guard of rule 12 reads 4,000 characters of mixed pieces, and five worst shapes ("1/" two
thousand times, "alle " eight hundred, brackets), each under 100 ms on the JVM. A second guard
reads 4,000 texts of random pieces in both orders: none makes the reading fail, and every span is
inside its text. Beside the tests, about seventy-five messages in the real shapes were read while
building, which is where most of the refinements below come from. `test`, `spotlessCheck`,
`:app:lintDebug` and `:app:checkForbiddenPermissions` green; no permission, no dependency.

**What changed from the plan, and why.**

- `EventDraft.length` is a `Found<Duration>?`, not a `Duration?`: the sheet underlines what was
  read, and a length is read as a date is. `NumericDateOrder`'s constants are `DAY_MONTH` and
  `MONTH_DAY`, as every enum of the model.
- A blank text gives no draft; any other gives one, a draft with `NoDate` when nothing was read.
  The sheet has one thing to ask either way.
- Rule 1 is written once for every day of the year: the first time the day and month come from
  thirty days ago on. It is the plan's rule where the plan spoke ("this year if no more than 30
  days behind, otherwise next year") and it is right in January too, where "31 dicembre" read on
  2 Jan is two days gone and `Past`, not a date twelve months ahead.
- Rule 2: a weekday beside two figures says which reading they are, and the other is dropped
  ("sabato 5/12" asks nothing); a reading already past is not offered beside one to come. Two figures
  with a dash are never a date ("9-12" is hours); two with a dot are a date only after "il",
  "del", "giorno", "on" or a date label ("il 12.12"), a time otherwise ("alle 10.30", "9.30").
- Rule 3: "next Monday" keeps the Monday after as an alternative; "ogni lunedì" and "lunedì
  scorso" are no date; a short weekday is read only beside a date ("mar 12" is the 12th of March
  when that 12th is no Tuesday); opening hours ("dal lunedì al venerdì dalle 9 alle 13") are
  stepped over, weekdays and hours together.
- Rule 4, the order as built: a deadline's date last of all (the plan had it below the others but
  did not say where a labelled deadline stands: last); then the label; then a time beside it;
  then the earliest from today on, the past ones after every date to come. And the time's own
  choice, which the plan left unsaid: after a time label; or beside the chosen date; or the first
  that is beside no other date and after no deadline's words ("Disdire entro le ore 12 del giorno
  prima" gives no hour to the appointment).
- Rule 5: the minutes said after an hour keep it an hour as it is said ("alle 3 e mezza" is
  15:30); the minutes in figures make it a clock's reading, as written, which is the plan's letter
  and the question below. The part of the day said before an hour is its own ("stasera alle 8" is
  20:00, "domani mattina alle 6" 6:00): rule 7 said "unless a time comes with them" and no more.
  A range's end is the first such hour after its start.
- Rule 10 grew by what the messages held: a street's name ("via XX Settembre 20", "piazza 4
  Novembre"), a figure that counts something after "il" or "at" ("il 12% dei casi", "at 3 times
  the price"), "ore 12 euro"; a date or a time beside a phone number keeps its figures; figures
  as easily something else ("10,30", "3-4", "10.42") need a word that says they are hours, and
  "10.30" does not. A day alone ("il 12") is a day only when what follows lets it be one.
- Rule 11: no NFC and no normalized copy. Words are folded token by token (lower case, accents
  dropped, so "lunedì", "lunedi" and "LUNEDÌ" are one word), which does what the normalization
  was for and leaves the offsets alone.
- Rule 13: a word label is one to three words with a colon ("Data e ora:", "Date and time:");
  the «not a date» ones also at their line's start with none ("Tel 02 1234567"), and inside a
  sentence they are words. A label alone on its line speaks for the next line. A «not a date»
  label's silence ends at the next label, at the line's end, or at its sentence's end: a message
  of one line ("Tel: 02 1234567. Vi aspettiamo il 12/12") keeps its date, where "to the end of
  its line" would have lost it. A figure alone after its label is read as the label says
  ("Giorno: 12", "⏰ 10"), which is the label ranking a reading, not making a value: the figure
  is a day or an hour by itself after "il" or "alle". The table gained "Ore:", "Cellulare",
  "Fax", "Mobile".
- A span of days ("15-16 dicembre", "dal 15 al 18 dicembre") is read as its first day; the event
  of several days is not this phase's.

**The question** (Open, above): rule 5 on an hour from 1 to 6 with its minutes in figures. Built
as the plan says; proposed to move it to the afternoon. Not built before it is answered.

**What step 11.2 finds.**

- The door: `TextEvent.read(text, subject, today, zone, order): TextReading`, in
  `core/domain/.../text/TextEvent.kt`. `subject` is taken and not read (`@Suppress` on it, to
  remove); `title` and `place` are null; the reading holds at most one draft, built at the end
  of `read` from `TextDates.find(...)`: `TextFound(dates, times, lengths, vague)`, each list in
  the text's order, each piece with the tokens it covers (`from`, `to`) and, for a date,
  `labelled`, `deadline`, `time` (the time beside it), `alternatives`, `said`, `daypart`.
  More than one appointment starts there: `likeliest` ranks the dates today, and a second draft
  is a second date with a time of its own.
- The tokens: `Tokens(TextLabels.mark(TextTokens.of(text)))`, private to `TextDates`'s `Scan`
  today; 11.2 reads the same tokens for the title and the place, so they move where both can
  reach them. A token knows its kind (word, number, symbol, break, label, aside), its folded
  text, its offsets, whether a space came before it (`spaced`) and whether it began with a
  capital (`capital`, kept for the title and the place). `Tokens.span(from, to)` gives the
  `TextSpan` of a run of tokens.
- The labels: `LabelRole.PLACE` is in the table and marked on the tokens; nothing reads it yet
  (`labels()` passes over it). What a date, a time or a length covers is known by its `from` and
  `to`: the title and the place are looked for in what is left.
- The corpus: `TextCase(name, text, today, order, date, start, end, length, alternatives,
  notes)` in `TextCorpus.kt`, read by `TextCorpusTest` (one test a case, by its name). 11.2 adds
  the `title` and `place` columns to the same twenty cases; the fixtures (`find`, `read`,
  `dates`, `times`, `Found.said(text)`, today on Thursday 3 Dec 2026) are in `TextFixtures.kt`.
- The memory notes' build commands hold as they are; the reader's tests alone run in seconds
  (`:core:domain:test --tests "com.callbackdev.tempo.core.domain.text.*"`).

### An hour from 1 to 6 is the afternoon's, with its minutes too (owner, 3 Dec 2026)

The question step 11.1 left in Open, answered the same day: "la tua proposta alla domanda per me
va bene", which is (b). It changes rule 5 of §11's step 11.1 as planned ("a bare hour 1 to 6 …
no minutes") and as that step built it («Step 11.1 built», above, "Rule 5").

**What changed.** An hour from 1 to 6 is the afternoon's whether it stands alone, has its minutes
said or has them in figures: "ci vediamo alle 4.30" is 16:30, "at 3:30" 15:30, "1:15" 13:15, "ore
6,45" 18:45, "dalle 2.30 alle 4.30" 14:30 to 16:30. What the text itself settles stays where it
is: a zero before the hour ("04:30", "alle 03"), "am", "del mattino", "di notte"; and the part of
the day said before the hour is still its own ("domani mattina alle 6" is 6:00). 7 to 12 are as
written, as before. One condition less in `Clock.time` (`TextClocks.kt`); `digital` stays, for
what it always decided beside this: that a run of figures is an hour where a figure alone would
need a word to say so.

**Why.** A message written from a template writes the zero ("ore 08:30", "04:30"); a person writes
"alle 4.30" and means the afternoon; an appointment between one and six at night is rare; and the
sheet shows the time read, for the reader to correct. As planned, "alle 4" was 16:00 and "alle
4.30" 04:30, twelve hours apart for a half hour.

**What it costs.** An hour of the night written without its zero is read twelve hours late ("il
treno parte alle 5.40", "sveglia alle 6.30"): the sheet shows 17:40, and the reader corrects it.
The tests of rule 9 wrote Rome's skipped hour as "alle 2:30"; they now write it as a clock shows
it, "alle 02:30", which is how a night hour is told from an afternoon's.

**Measured.** 112 tests of the reader (one more: the minutes in figures, alone and in ranges);
`test`, `spotlessCheck`, `:app:lintDebug` and `:app:checkForbiddenPermissions` green. The corpus
did not move: none of its twenty messages wrote such an hour without its zero.

**Left to step 11.2**, not built: the hours from 7 to 12 are as written, so "cena alle 8" and
"dinner at 7" are in the morning. 11.2 brings the lexicon of appointments; whether an evening's
word there ("cena", "dinner", "aperitivo") moves such an hour is asked with it.

### Step 11.2 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.2". Built on `claude/from-text`, after 11.1 and the answer on rule
5. No Android, no screen, no string: nothing the reader sees changes yet.

**What was built.** In `:core:model`, `DraftTitle(value, span)`, and `EventDraft.title` is one. In
`:core:domain`, package `text`, four new files and about fourteen hundred lines, all `internal`:
`TextLexicon` (the words a title and a place are read by, both languages, as `TextLabels` small
and general), `TextRest` (what the dates and the times left unread, a run of tokens said as it is
written, where a sentence ends), `Places` (`TextPlaces.kt`) and `Titles` (`TextTitles.kt`).
`TextEvent` is written again around them: it cuts the text into tokens once (`Tokens.of`), finds
the dates and the times as before, then the places in what is left, then the titles in what the
places left, and builds one draft, or one for each appointment. `TextDates` now remembers the
codes and the phone numbers it steps over (`CodeFound`), which end a title and a place. Still no
regular expression. The rules as built are §4.8's 14, 15 and 16; §5, §6 and CLAUDE.md's module
table name the new types.

**What was measured.** 182 tests of the reader, 70 more than before: `TextTitlesTest` (37: every
word of the lexicon once in each language, the trades, what is said of an appointment and where it
ends, capitals, the weak word with each kind of sender and with none, the subject used and given
way to, the sentence and each of its ends, the cut), `TextPlacesTest` (18: every form, the
labelled one first, where each ends, what is no place), `TextSeveralTest` (14: two, three and five
appointments, both orders, the date that stays an alternative, the deadline, the place and the
length of each), two more in `TextDatesTest`, and the corpus, whose twenty cases now say their
title and their place, with the words each was read at. The guard of rule 12 gained seven worst
shapes of the new readers ("visita ", "presso ", "Studio ", "via di " several hundred times, a
labelled line of 4,000 characters), each under 100 ms; the guard of random pieces now checks the
title's and the place's spans too. Beside the tests, about ninety messages in the real shapes
were read while building, in two rounds, which is where most of what follows comes from. `test`,
`spotlessCheck`, `:app:lintDebug` and `:app:checkForbiddenPermissions` green; no permission, no
dependency.

**What changed from the plan, and why.**

- **The title's type.** `EventDraft.title` is a `DraftTitle(value, span: TextSpan?)`, not a
  `Found<String>`. A place is always the text's own words; a title is not: «Appuntamento · Centro
  Medico Aurora» is made, "Ci vediamo da Marco" is a sentence with its date taken out, and the
  subject is not in the text at all. The span is there when the title's words are one run of the
  text (X's, for «Appuntamento · X»), for the sheet to underline, and null otherwise.
- **Not always a title.** The plan said "always a title, found or made". A text with no words of
  its own ("12/12 alle 10", "domani alle 9") has none: `title` is null and the sheet shows its
  field empty with its hint (11.4), rather than the reader finding "12/12" as a title. Any text
  with a word of two letters has one.
- **What is said of an appointment** is wider than "an adjective or di/del/della": "con" and
  "with" bring in who it is with ("cena con Marco Rossi", "meeting with Sarah", "visita con il
  Dott. Neri"), which is what a reader wants to see in the calendar; and in English the words come
  before the appointment's ("dental check-up", "team meeting"), so they are read there, one or two,
  never the words of a sentence that goes on ("we have lunch" is "Lunch").
- **A trade's word needs to be the person**: "certificato medico", "studio medico", "visita medico
  sportiva" name no doctor. It is one after "dal", "il", "the", "my", a date, or at the start.
- **A word of the lexicon may be a verb** ("visita il sito entro il 31/12", "consegna il pacco",
  "pick up the kids"): with an article and a thing after it and no date, the sentence is the title
  and not the word alone. Found in the second round of messages.
- **The sender's name** is not "a line of the text": it is a run of words in capitals that holds a
  word of care or business, wherever it stands (in a sentence, "Studio Legale Bianchi le ricorda…",
  as often as in the signature), two words at least. "Centro" and "Studio" stand for "Centro
  medico" and "Studio": the capitals and the second word do the telling. "Ambulatorio" and
  "Autofficina" were added.
- **The formulas and the greetings** are lists as short as the labels': a greeting is its first
  word and who it is to (a name in capitals, "Sig.ra Rossi", "assistito", "team"); some thirty formulas,
  the longest tried first, with "che", "that", "of" after them. The words that say a thing is fixed
  ("è fissato per", "is booked for", "confermato") leave the title with the date they brought in.
- **The first sentence's ends** the plan did not say: past its date, the next comma or bracket
  ("…dopodomani nel pomeriggio, mi faccia sapere"); a capital right after the date ("TAC torace
  12/01 h 7:45 Ospedale…"); the words between two dates, which are about the second; an emoji; a
  code, a phone number, a link.
- **The place.** "at …" is any name in capitals, not only one that ends in Street or Road ("at Elm
  Road Surgery", "at Dishoom", "at The Ivy"), with what is no place ruled out by name ("at
  Christmas", "at home", an hour, a date's words). A room is a form of its own ("in room 4B", "in
  aula 3"): the corpus's meeting had no other place. After "presso", a place also ends where the
  sentence goes on, since a chat puts no full stop ("presso lo studio Rossi per la firma"; "presso
  Da Mario, 30 euro a testa"). A phone number and a link end a place as a date does.
- **More than one appointment.** "Its own word nearby" is: in its own sentence, and on the side the
  text's first date says (the title before the date, or after it), so that a title between two
  dates is never claimed by the wrong one. A date said twice is one draft. The place: each draft
  has the one in its own part, and a text that names a single place names it for all.
- **11.1's reader, one change**: "giovedì 10 ore 9-13" read "10 ore" as ten hours and lost the day's
  figure and the time. After a weekday and a figure, "ore" or "h" with a figure after it brings in
  the hour (§4.8, rule 3); "sabato 20 ore di lavoro" still counts hours. With its test.
- `TextRest` is the class's name and its file's: the formatter asks that of a file with one class.

**What it does not read**, seen in the messages and left as it is, for the sheet to show and the
reader to correct:

- The fallback is the text's first sentence, so an email that opens with something else and has no
  subject gets that ("Thanks for your time today. … let's meet next Wednesday" is "Thanks for your
  time"). With a subject, the subject wins.
- A date moved ("l'appuntamento del 10/12 è spostato a venerdì 11/12 alle 16"): the first date with
  a time is chosen, the new one is an alternative. No rule reads "spostato a".
- A place with no word that brings it in ("udienza 14 gennaio ore 9.30 Tribunale di Brescia aula
  2", "al Circolo Arci di via Bellini 3" gives the street alone): none, or its street only.
- A place after "presso" that starts in lower case ("presso la sede di Bergamo, viale …") is the
  place, and no «Appuntamento · X»: it is no name.
- A window of hours said as words ("nella fascia 8-12") is no time (11.1's rule 10), and stays in
  the title.

**The question** (Open, above): whether an evening's word moves an hour from 7 to 11 to the
evening ("cena alle 8"). Proposed: yes. Not built before it is answered.

**What step 11.3 finds.**

- The door is the same: `TextEvent.read(text, subject, today, zone, order): TextReading`.
  `subject` is read now (rule 14 c): the caller gives the email's (`EXTRA_SUBJECT`) or null.
  `reading.drafts` holds no draft for a blank text, one, or up to `TextEvent.MAX_DRAFTS` (five), in
  the text's order; the sheet's "1 of 2" (11.4) is their index.
- A draft: `date`, `start`, `end`, `length`, `dateAlternatives`, `notes` as 11.1 left them;
  `title: DraftTitle?` (`value`, and `span` or null), `place: Found<String>?`. `title` is null
  only for a text with no words of its own: 11.3's `FilledEvent` and 11.4's field need what to
  say then (a hint in the field; the plan's "the title made from it" for `NoDate` holds, since a
  text with no date has words).
- A draft of several has a date and a start always, and no `NoDate`, `NoTime`, `TimeWithoutDate` or
  `VagueTime` among its notes.
- Phone numbers, emails, links and codes are in no field; the text travels whole as the
  description, which is the sheet's to pass (11.3's `FilledEvent.description`).
- The tests' fixtures gained `drafts(text)`, `title(text, subject)`, `place(text)` and
  `DraftTitle.said(text)` (`TextFixtures.kt`); a corpus case says its title as "words read=value"
  (nothing before the "=" for a null span) and its place as its value.

### An evening's word moves an hour from 7 to 11 to the evening (owner, 3 Dec 2026)

The question step 11.2 left in Open, answered the same day: "Sì, la tua proposta va bene,
costruiscila", which is (b). It adds to rule 5 of §4.8, and closes what «An hour from 1 to 6 is
the afternoon's, with its minutes too» (above) left to step 11.2.

**What changed.** When a draft's title is an appointment named by an evening's word (cena,
aperitivo, dinner: `TextLexicon.evenings`), its hour from 7 to 11 is the evening's, alone or with
its minutes: "cena alle 8" is 20:00, "cena con Marco venerdì alle 8.30" 20:30, "aperitivo sabato
alle 7" 19:00, "dinner on Friday at 7" 19:00, "cena domani alle 11" 23:00. A range moves whole and
ends after it starts ("cena dalle 8 alle 10" is 20:00 to 22:00, "dalle 9 alle 2" 21:00 to 02:00).
What the text itself settles stays where it is: a zero before the hour ("08:00"), "am", "di
mattina", "del mattino", the part of the day said right before the hour ("domani mattina alle
8"), and an end that settles the range ("dalle 8 alle 09:30" is a morning). 12 stays noon; "pranzo"
and "lunch" move nothing; any other title moves nothing ("riunione domani alle 8" is 08:00). In a
text of several appointments each draft follows its own title ("aperitivo venerdì alle 7, cena
sabato alle 8, visita lunedì alle 9": 19:00, 20:00, 09:00).

**How it is made.** The hour is read before anything knows it is a dinner's, so a time found keeps
its other reading: `TimeFound.evening`, the same words as an evening's hour (`Clocks.evening`),
there only where the hour is from 7 to 11 and nothing in the text settles it. A title named by an
evening's word says so (`TitleFound.evening`), and `TextEvent` takes that reading for the draft
whose title it is. The span is the same either way: the sheet underlines "8" and shows 20:00.

**Its edge.** Only a title of rule 14 (a) moves the hour: a dinner said by the email's subject, or
by a sentence with no word of the lexicon in it ("mangiamo insieme alle 8"), is read as written.
And the title that counts is the draft's own: "riunione domani alle 9, poi cena insieme" is a
meeting at 09:00.

**Measured.** 187 tests of the reader (five more: the hours moved, the ranges, what the text
settles, what is not moved, and one of several appointments); the corpus did not move. `test`,
`spotlessCheck`, `:app:lintDebug` and `:app:checkForbiddenPermissions` green.

**What step 11.3 finds** is what «Step 11.2 built» says, unchanged: the time is in the draft's
`start` and `end` as before, already moved.

### Step 11.3 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.3". Built on `claude/from-text`, after 11.2 and the answer on an
evening's hours. No screen, no string: nothing the reader sees changes yet.

**What was built.**

- `:core:domain`, `text/DraftDay.kt`: `DraftDay.of(begin, end, allDay, day, now, zone)`, what a
  draft's date already holds, as §6 now says it: `Free`, `Fits(previous, next)`,
  `Overlaps(first, others)`, `Holds(count, first)`, each with the date's all-day row beside it,
  and null for a date before today.
- `:core:domain`, `agenda/FreeTime.kt`: `EventInstance.takesTime`, the rule `AgendaBuilder` already
  applied to a date's free time (not an event that leaves the reader free, not a declined
  invitation), named once and used by both. The engine does what it did; its tests did not move.
- `:core:model`, `FilledEvent.kt`: `FilledEvent(title, place, description, begin, end, allDay)`,
  and the module's first test.
- `:core:calendar`: `CalendarIntents.insert(event: FilledEvent, zone)` beside `insert(begin, end)`,
  which it is built on. §4.7 has the row and a paragraph on a whole day; §5 and CLAUDE.md's module
  table name the new types.

**Which times an all-day insert is given: read in the source.** The plan asked to settle it from
the platform's editor: the date's midnight in the phone's zone, or in UTC. Read: AOSP's
`packages/apps/Calendar` at `android-9.0.0_r1` (`EditEventActivity.getEventInfoFromIntent`,
`EditEventFragment.startQuery`, `EditEventView.setModel`, `setAllDayViewsVisibility` and
`fillModelFromUI`, `CalendarEventModel(Context, Intent)`) and the same classes of Etar, its
maintained fork, at `master`. What they do with a new all-day event:

- the activity sets the two times in a `Time` whose zone is UTC, and the fragment takes them back
  as the same millis (`toMillis`): that changes nothing;
- the view reads them in the model's zone, which for a new event is **the phone's**
  (`CalendarEventModel(Context)`), and shows the date each falls on by the phone's clock;
- an end at midnight is shown as the day before (AOSP when its hour and minute are zero; Etar
  always, having set both times to midnight first);
- on saving, the editor writes midnight UTC of the first date shown and of the day after the
  last: the provider's form (§4.2) is the editor's to make, not the caller's.

So the midnights of the dates in the phone's zone give the date asked, one day long, in every
zone, in both. Midnight UTC, the provider's own form, gives the day before west of Greenwich in
both, and in AOSP an event of two days east of it (in Rome the end falls at 01:00, which is no
midnight, so no day is taken back). Built: the phone's zone. The title, the place and the notes
are read by `CalendarEventModel(Context, Intent)` from `Events.TITLE`, `Events.EVENT_LOCATION` and
`Events.DESCRIPTION`, as ADR 0006 says.

**Not known**: Google Calendar and Samsung Calendar, the owner's apps, are closed source. A search
found the provider's storage rule repeated as advice for the intent ("use UTC"), and nothing
measured on either app. Step 11.7's check 3 measures them: an all-day event from the sheet lands
on its date and is one day long. If an app shows the day before or two days, the times are the
`atStartOfDay(zone)` pair in `CalendarIntents.insert`, one line to turn to `ZoneOffset.UTC`; if
the owner's two apps disagree, that is a question for the owner then, not a guess now.

**What was measured.** `DraftDayTest`, 28: each answer; the half-open edges (a draft that ends
where an event starts fits, a minute over is an overlap); the overlap with one, two and five; an
event crossing midnight into the date and one leaving it; a draft with no end and one whose end
is not after its start; what takes no time (free availability, a declined invitation shown, a
moment) and what is not there (a declined one by default, a hidden calendar); the whole-day
draft; an all-day event in New York, on its own date and not the day before; an event with a time
that covers the whole date; a date before today, today, and which date is today by the zone.
Every day in them is built by `AgendaBuilder.days`, as the sheet will build it.
`CalendarIntentsTest`, 10 more: every extra present, and absent for a null and for a blank; a
description of 4,000 characters whole; a whole day in New York, Rome, Tokyo, Kiritimati and at
UTC, each read back as the editor's source reads it and found to be the date asked; the same
reading of the UTC midnights, to pin why they are not used; three days; the 28 Mar 2027 in Rome,
twenty-three hours long; an end not after its start, timed and whole; and that the app that takes
a new event takes a filled one. `FilledEventTest`, 1: its `toString` carries none of its words.
`test`, `spotlessCheck`, `:app:lintDebug` and `:app:checkForbiddenPermissions` green; no
permission, no dependency.

**What changed from the plan, and why.**

- **`Fits(previous, next)`, not `Fits(before, gap: FreeGap)`.** `FreeTime`'s gaps stand between two
  events (and on today from now): a draft before the day's first event or after its last falls in
  none, and those are the commonest days. So the answer names the last event to end before the
  draft and the first to start after it, either null where nothing stands, with `from` and
  `until` read from them: "You're free from 9:30 to 12", "until 10", "from 11:30", or free with
  nothing to say when. On today an event already over is no `previous`: the free time has begun,
  and its start is not worth saying.
- **`Free` is a date with no event with a time at all.** A date whose events take no time is
  `Fits(null, null)`: Today lists them, and "that day is free" would be said of a day that is not
  empty.
- **`Holds(count, first)`: `first` is never null.** With no event with a time the answer is
  `Free`, for a whole-day draft as for any other. `count` is every event with a time that Today
  lists, those that take no time included: a whole day overlaps nothing, and is told what the day
  holds.
- **The all-day row is given as it is**, the `AllDayEntry`s in Today's order and not their titles:
  the sheet says the first one's, and has "day 2 of 5" if it wants it.
- **`of` takes the zone**: "a date before today" needs to know which date today is.
- **A draft with no end** is weighed as an hour, `DraftDay.UNSAID_LENGTH`, and
  `CalendarIntents.NEW_EVENT_LENGTH` is that same value now: what is said of the day is said of
  the event handed over. An end that is not after its start is read the same way, by `of` and by
  the door.
- **`FilledEvent` is in `:core:model`**: a feature builds it and `:core:calendar` takes it. Its
  title is nullable (a text with no words of its own has none, «Step 11.2 built»), and a field
  that is blank is left out as a null one is: an empty extra would fill the editor's field with
  nothing, where its own hint belongs. Its all-day times are the provider's (midnights UTC, as an
  `EventInstance`'s), so the sheet has one form for what it reads and what it hands over, and the
  editor's own form stays inside the door. `insert` takes the zone (the phone's by default) so the
  tests can say where the phone is.
- **`EXTRA_EVENT_ALL_DAY` is sent for a whole day only.** An event with a time goes as the insert
  measured on the owner's apps since Phase 3, with three extras more.
- **`FilledEvent.toString` says its times alone.** The description is the reader's message: a data
  class's own `toString` would put it in whatever log line or exception's message named the event
  (the phase's rule, and the debug builds' crash page shows messages).

**What it does not do.**

- A draft that runs past midnight ("dalle 22 alle 2") is weighed against its own date alone: the
  sheet reads one date (11.4).
- An event with a time that covers the whole date (the middle day of a conference) is in the
  all-day row and said beside, not an overlap: as Today's free time, which runs under it.
- The door does not cut a description: what came in through an intent goes out through one.

**What step 11.4 finds.**

- `DraftDay.of(begin, end, allDay, day, now, zone): DraftDay?` in
  `core/domain/.../text/DraftDay.kt`. `day` is
  `AgendaBuilder.days(instances, calendars, filter, now, zone, date, date).single()`, from the
  read of `AgendaWindow.of(date, date, zone)`, as the plan says. For a whole-day draft `begin` and
  `end` are not read: the date is `day`'s.
- The sentences it writes, from the structure: `Free`; `Fits` in its four shapes (`from` and
  `until`, `until` alone, `from` alone, neither); `Overlaps` (the first event's title and times,
  and a plural for `others`); `Holds` (a plural for `count`, the first event's time); and beside
  any of them `allDay` (the first entry's title, a plural for the rest). An event with no title
  is "(No title)", as on Today.
- `FilledEvent` (`:core:model`) and `CalendarIntents.insert(event)`; `CalendarIntents.canOpen` on
  that intent says whether «Open in calendar» is drawn. A whole day:
  `date.atStartOfDay(ZoneOffset.UTC).toInstant()` and the same of the day after, `allDay = true`.
- **Not built, and 11.4's to build in `:core:domain` with its tests**, since it decides a time:
  the draft as corrected (a date, a start, an end or a length, the zone) to the two instants
  `DraftDay.of` and `FilledEvent` take. An end before its start is the next day's; a length adds
  to the start; a start the clocks skip (`SkippedByClocks`) is whatever `atZone` makes of it, and
  the note says so; no end and no length leaves `end` null for `DraftDay` and an hour for the
  door.
- 11.5 writes `docs/device-checks/from-text.md`: its check 3 has the all-day case as above (the
  date, one day long, on both of the owner's calendar apps), with what to change if not.

### Step 11.4 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.4". Built on `claude/from-text`, after 11.3. The sheet exists and
its tests draw it; no door opens it yet (11.5), so nothing the reader sees changes.

**What was built.**

- `:core:domain`, `text/DraftEdit.kt`: the draft as the reader corrects it, the piece «Step 11.3
  built» left to this step because it decides a time. `DraftEdit.of(draft)`; every value a
  `Chosen(value, span)`, its span where it stands in the text, null once it is the reader's own;
  the corrections (`withTitle`, `withPlace`, `withDate`, `choose`, `withStart`, `withEnd`,
  `withWholeDay`, `without(part)`); `marks()`, what is still underlined; `times(zone)`, the two
  instants; `notes(today, zone)`, what is still said; `skipped(zone)`; `filled(description,
  zone)`, the `FilledEvent`. §6 has it.
- `:core:model`, `:core:data`: `UserSettings.attachMessage`, key `attach_message`, stored only
  when false. §5 has the row.
- `:feature:fromtext`, new: `FromTextViewModel`; `FromTextUiState` (`Proposal`, `NoDate`) and the
  pure `fromTextState(…)` that builds it; the sheet (`FromTextRoute`, `FromTextSheet`,
  `FromTextContent`), its words (`FromTextWords`), the text with its underlined parts
  (`MessageText`), the two pickers' dialogs; 50 strings in each language. In
  `settings.gradle.kts`, §2 and CLAUDE.md's table. `:app` depends on it already, so
  `:app:lintDebug` reads it (a string with no use, one with no translation); the activity is
  11.5's.
- `:core:designsystem`: `DateTimeText.date(…, withYear)`, for a date that is not this year's (a
  chip says "Fri, 15 Jan 2027"). `ContrastTest` pins the underline's ink, `secondary` on a
  sheet's ground (`surfaceContainerLow`): a new pairing, and it reads at 4.5:1 in every dress.

**The sheet, as drawn**, top to bottom: «Create event», small, with "1 of 2" and its two arrows
beside it when the text names more than one; the title, a field; the date, the start and "until
11:30" as chips, with «Add a time» in place of the times for a whole day, «Add a place» where
there is none, and "Or: Thu, 10 Dec" for each other date the text could mean; «All day», a
switch; the place, a field; the day's sentence, a polite live region, and the notes under it,
quiet; «Attach the message» with its line; «From the message» and the text; and at the foot,
outside the scroll, «Cancel» and «Open in calendar» in the scheme's second colour. With no date:
the sentence that says so, «Today» and «Tomorrow» when a time was read, «Choose a date», the
place if one was read, and «Close».

**What was measured.** `DraftEditTest`, 28: each correction and what it leaves underlined; the
alternatives (chosen, swapped back, the reader's own date with the read one still offered, four
at most); «Not this» on each part (the date to its next alternative or to none, the start taking
the end and the length with it); the two instants (a whole day as UTC midnights, an end before
its start on the next day, an end equal to its start as none, a length added, no end as null);
the notes in their order and each one going when its reason goes; the time the clocks skip on 28
Mar 2027, with the time shown in its place; the `FilledEvent` (blank fields as null, the
description only when given). `FromTextViewModelTest`, 19, with the real source and the real
observer over a provider of the test's own, the settings in their file and real time: the
proposal and its one read; the day weighed; a hidden calendar not counted; a corrected time
weighed with no new query; a corrected date read, and the other date's read never shown for it;
the calendar changing under the sheet; the observer there while the sheet is, gone with the view
model; no permission, then granted; the door looked for at each return; the switch remembered;
no date, with no read at all until the reader says one; an empty text; two appointments, each
with its corrections; the text given twice, and another read in its place; the numeric order;
the saved state, its restore, and a text too long for it. `FromTextScreenTest`, 50, from states:
every sentence of `DraftDay`, every note, the two no-date shapes, no permission, no calendar app,
several appointments, each chip and its picker, each underlined part and its menu, the fields,
the switches, what «Open in calendar» hands over with the message and without, Italian, the
12-hour clock, the dark theme, the real `ModalBottomSheet`; `assertAccessible()` on each;
`walkPage()` at twice the text size (two texts), on an open foldable and on a phone on its side.
Its screenshots looked at, in both themes. `test`, `spotlessCheck`, `:app:lintDebug` and
`:app:checkForbiddenPermissions` green; no permission, no dependency. One thing seen and not this
step's: in the first full run `AppLaunchTest`'s "a tablet upright, granted" failed once, a frame
applied from a worker thread (`CalledFromWrongThreadException`); it passed run again alone, from
scratch, and in the full run after.

**What changed from the plan, and why.**

- **`start(text, subject, order)`**, without today and the zone: the view model reads both from
  its clock at each read, so a sheet left open over midnight is not told yesterday's date by the
  activity that made it.
- **The state is built by a pure function**, `fromTextState(text, drafts, which, settings, read,
  canOpen, now)`, which the view model and the sheet's tests both call: the tests draw the states
  the view model makes, not states written by hand. `Proposal` carries what the sheet says and
  nothing to compute (`date`, `day`, `dayUnknown`, `notes`, `skipped`, `attach`), and `filled`,
  the event as it would be handed over now. `NoDate` carries the draft too: a time with no date
  is asked with «Today» and «Tomorrow» a touch away.
- **A corrected time is not read from the calendar again.** The plan read on every correction of
  the date or the times; the read is of a date, so a new time weighs the same read (`DraftDay.of`
  on it), with no query. A new date reads.
- **«Choose a date»**, not «Choose date and time»: it opens the date picker, and the proposal
  that follows offers «Add a time» as any whole day does. One button, one thing.
- **A wrong weekday is said the other way round**: "The date is Saturday 12 December, not a
  Thursday." / "La data è sabato 12 dicembre, non giovedì.", not "12 December is a Friday." The
  plan's sentence names neither the weekday the text wrote nor that the two disagree, and its
  Italian needs an article that changes with the number (l'8, l'11, il 1).
- **The switch stands before the text**, not after it: under a long email it would be screens
  down, and it decides what the button under it does. It is not drawn where no app can take the
  event.
- **The underlined parts are targets laid over the text**, where its layout puts each, one node
  each with its label ("Date: 12/12/2026"), tagged as packed targets: words stand as near one
  another as the text writes them. Every part is also a chip or a field above, with a finger's
  room, so no correction needs the small target.
- **A new start keeps the length** of a start and an end read as clock times: "from 10 to 11"
  moved to 15 ends at 16.
- **Corrections live in memory.** After the process is put away the text is read again from the
  saved state, as the first time; a text over 50,000 characters is not kept there (the saved
  state travels in a transaction with the task's), and the door that brought it gives it again.
- **The view model's tests have no fake source**: `CalendarSource` is a class, and Today's and
  the month's view models have no tests to follow. They run the real source and the real observer
  over a provider registered under the calendar's authority, as `:core:calendar`'s own tests do.
- **Two shared pieces changed, both found by the sheet's tests.** `SwitchRow` said "switch" and
  never whether it was on (a `clickable` row around a `Switch` with no callback has no state):
  it is `toggleable` now, so «Attach the message» and Settings' switches say on or off to a screen
  reader (read in the semantics tree, not heard yet: 11.7's TalkBack check; `CHANGELOG.md`, Fixed).
  And `assertAccessible()` cut a sheet's scrim, a control as large as the window, by each
  of the sheet's controls in turn, and found 42dp of it under a tall sheet (the month's sheet is
  short, and never showed it): a pane with a title covers what is under it as a bar over a page
  does.

**What it does not do.**

- No hand-off and no way back: the route gives the `FilledEvent` to its caller, and `Done` is
  11.5's.
- A text longer than what is read (4,000 characters) is shown up to there, with the note.
- No picture for the README: 11.6's.

**For the phone, in 11.7**: the keyboard over the sheet with the title's field in it; Material's
date picker at a large text size; TalkBack on the underlined parts and on the two switches; the
sheet on a small phone.

**What step 11.5 finds.**

- `FromTextRoute(onOpen: (FilledEvent) -> Unit, onClose: () -> Unit)` in `:feature:fromtext`: the
  activity sets it as its content, in the theme, and calls `viewModel.start(text, subject,
  order)` once (`NumericDateOrder` from the phone's language, as 11.1 says). `start` again, on a
  rotation, is ignored; after a restore the view model has read its saved text already, and
  ignores it too. `read(…)` replaces the text (Phase 12's field).
- `onOpen` is given `Proposal.filled`: 11.5 records `NewEvents.keys`, then starts
  `CalendarIntents.insert(event)`. The route calls `viewModel.reread()` at every `ON_RESUME`
  already: the way back starts there.
- `Done` is a third `FromTextUiState`, with its branch in `FromTextContent`; `show(which)` is
  «Propose it».
- The label is `from_text_label` in the module's strings, in both languages.
- Nothing runs before `start`; the flows stop five seconds after the sheet's collection ends,
  and the observer goes with them (§9).
- In the module's tests: `FromTextSample` (texts, days, states), `SheetFrame`, and a
  `FakeCalendarProvider` that answers by window and counts what it was asked.

### Step 11.5 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.5". Built on `claude/from-text`, after 11.4. The feature is whole
from here: a text selected or shared opens the sheet, the sheet hands the event to the calendar
app, and back on it Tempo says the event is saved. What is left is words about it (11.6) and the
phone (11.7).

**What was built.**

- `:app`, `FromTextActivity`: the two doors. In the manifest: exported, `excludeFromRecents`,
  `taskAffinity=""`, label `from_text_label`, theme `Theme.Tempo.Sheet`, and two filters,
  `ACTION_PROCESS_TEXT` and `ACTION_SEND`, each with the default category and `text/plain`. In
  `onCreate`: `setResult(RESULT_CANCELED)`, `setRecentsScreenshotEnabled(false)`, the text read
  from the intent, and with none `finish()` before anything is drawn. It gives the text to the
  view model once (`start`), sets `FromTextRoute` as its content in the reader's appearance, and
  opens what the sheet asks for: `CalendarIntents.insert(event)` and `CalendarIntents.view(event)`.
- `:app`, `shell/HandedText`: what an intent hands over. `EXTRA_PROCESS_TEXT` for a selection;
  `EXTRA_TEXT` and a subject that is not blank for a share; both read as a `CharSequence` (a
  styled text gives its words). Null for no text, a blank one, a share of a file, another action,
  and an extra of another kind or one that cannot be unpacked (another app wrote the intent: no
  crash). The text is kept as received, not trimmed: the sheet underlines in it. Not a data class,
  so no `toString` carries the reader's words into a log or an exception's message.
- `:app`, `Theme.Tempo.Sheet` (translucent, a transparent window, no window animation, no dim of
  the window's own: the sheet brings its scrim) and `shell/ReaderTheme`, the reader's appearance
  as a composable (`ThemeMode?.isDark()`, `ReaderTheme(settings)`): `MainActivity` applied it
  inline, and now both activities apply the same one.
- `:core:domain`, `text/WayBack`: the dates read around a hand-off, what they held, and the event
  saved (§6). `TextEvent.order(pattern)`: the numeric order from a locale's day-and-month pattern.
- `:feature:fromtext`: `FromTextUiState.Done` and `SavedEvent`; the view model's `leaving()`
  (suspending: the dates read, the ids kept, then the caller opens the editor), its look on the way
  back and `REVEAL_WINDOW`; `FromTextRoute(onOpen, onView, onClose)`; the sheet's «Done»
  (`DoneContent`); six strings and one plural in each language. `FromTextTags` is public now, as
  Today's and the first run's tags are, for the app's own test.
- `docs/device-checks/from-text.md`: 11.7's eight checks, each with what is expected.

**«Done», as drawn.** A check in the new-event button's colour (`secondaryContainer`: the accent
stays "now") and "Done: it's in your calendar." / "Fatto: è nel tuo calendario.", a heading and a
polite live region, so a screen reader says it as the reader comes back. Under it the event as the
calendar holds it, one node: its calendar's mark, its title ("(No title)" where the reader saved
none), and when: "Sat, 12 Dec · 10:30 – 11:15", "Sat, 12 Dec · All day", "From Sat, 12 Dec to Mon,
14 Dec", the year where it is not this one. With appointments left in the text: "There's another
appointment in the message." / "C'è un altro appuntamento nel messaggio." (a plural: "There are 2
more appointments in the message.") and «Propose it» / «Proponilo» («Propose the next one» /
«Proponi il prossimo» when more than one is left), which shows the first not yet saved. At the
foot «See in calendar» / «Vedi nel calendario», drawn only where an app opens the event's page,
and «Done» / «Fine»: the sheet's one filled button, except where «Propose it» is (then «Done» is a
text button: one filled button to a sheet). A draft found saved stays so while the sheet is up:
shown again with the arrows, it says «Done» again.

**What was measured.**

- Tests. `WayBackTest`, 15: the dates for a date to come, a past one and today; the window as the
  agenda's; nothing saved; the event saved, moved in the editor, of a whole day; an event that was
  there and moved (not it); one that went (not it); a series, at its first occurrence; the first
  of two; a cancelled one; an event in a hidden calendar and a declined one (found); no events
  before. `NumericOrderTest`, 4. `FromTextViewModelTest`, 31 (12 new), with the real source and
  observer: the dates read on the way out (2 Dec 2026 to 12 Jan 2027 for the booking of 12 Dec
  read on 3 Dec), «Done» from the provider's row, `canView`, a hidden calendar, an event written a
  moment after the return, nothing saved, an event moved meanwhile, the minute passed, a second
  return, two appointments each found, no permission, another text read. `FromTextScreenTest`, 63
  (13 new): «Done» in each shape above, its actions, Italian, the dark theme, twice the text
  size, the real sheet; `assertAccessible()` on each; the screenshots looked at (`from-text-done*`).
  `HandedTextTest`, 10. `FromTextActivityTest`, 14, through the real Application and its graph:
  the manifest offers Tempo for a selection and for a share of text and not for a picture;
  exported, out of the recents, no affinity, the sheet's theme; the label in both languages; each
  door gives the view model its text, the share its subject as the title; the phone's region
  decides "3/4" (3 April in the United Kingdom, 4 March in the United States); a blank selection
  and a share with no text finish at once with `RESULT_CANCELED` and no data; «Open in calendar»
  starts `ACTION_INSERT` with the title and the message, and the sheet stays under it; «Cancel»
  finishes.
- `test`, `spotlessCheck`, `:app:lintDebug`, `:app:checkForbiddenPermissions` green;
  `:app:assembleDebug` builds the APK.
- **The permissions.** The debug build's merged manifest (`:app:processDebugMainManifest`) on this
  branch and on `main` (`0da00e9`, built in a worktree apart): the same six `<uses-permission>`
  lines, `READ_CALENDAR`, WorkManager's four (`ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`,
  `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`) and androidx.core's own
  `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; no `<permission>` in either. What the manifest
  gained is the activity and its two filters. No dependency: the version catalog is `main`'s.
- **Which task each door opens the sheet in, and where Back goes.** No phone was on `adb`, so
  this is read in the platform's source (AOSP, `android-14.0.0_r1`) and left to 11.7's check 4 to
  see. The selection menu: `Editor.ProcessTextIntentActionsHandler.fireIntent` calls
  `TextView.startActivityForResult(intent, PROCESS_TEXT_REQUEST_CODE)` with
  `EXTRA_PROCESS_TEXT_READONLY` for a text that cannot be edited; an activity started for a result
  is in its caller's task, whatever its affinity. So the sheet stands in the other app's task, on
  the page the text was selected in, and Back (or «Cancel», or a touch outside) finishes it and
  shows that page. The share sheet: `ChooserActivity.modifyTargetIntent` adds
  `FLAG_ACTIVITY_NEW_DOCUMENT | FLAG_ACTIVITY_MULTIPLE_TASK` to a send's target, and
  `ActivityStarter` turns a new document with no result asked into a new task: the sheet is the
  root of a task of its own, which the recents do not list (`excludeFromRecents`), over the app it
  was shared from, since its window is translucent; Back finishes that task and the app shared
  from is in front again. In neither is one of Tempo's pages under the sheet (`taskAffinity=""`
  keeps it out of `MainActivity`'s task). Two things only the phone says: where a calendar app
  puts its editor (in the sheet's task, or one of its own), and so what the recents offer while
  the editor is open; and what apps with a selection menu of their own do.
- **The recents' picture.** `ActivityRecord.shouldUseAppThemeSnapshot()` is true once
  `setRecentsScreenshotEnabled(false)` was called: the task's card is drawn from the theme, not
  from the screen. From the selection menu the sheet is the top of the other app's task, so that
  app's card is blank while the sheet is up; from Share there is no card.
- **No starting window.** `ActivityRecord` shows none for a translucent or floating window
  (`windowIsTranslucent || windowIsFloating`): no splash of Tempo's flashes over the other app.
- **The cold start.** `TempoApplication.onCreate` on this path: Hilt's graph, built lazily (the
  activity asks for the settings and the view model, nothing of the widgets'); `widgets.start()`,
  which launches a collector of the settings on `Dispatchers.Default` and returns (the settings
  are read from their file once, and the activity needs them anyway to dress the sheet); one call
  to the package manager for the version; and the widget picker's previews, launched on
  `Dispatchers.Default`: below Android 15 they return at once, from 15 on they read one stored
  number and return, except at the first start of a new version, when the two cards are drawn
  for the picker. Nothing of it waits on the main thread. `NewEventShortcut.publish` is
  `MainActivity`'s and does not run. **Nothing there should wait.** The one piece of work that is
  not the sheet's, the previews' drawing, happens once per version, on a worker thread, and only
  if that version's first start is a door's; moving it would need somewhere later to run it, and
  nothing of Tempo runs later by itself (§9). Whether the process's own start is felt is the
  phone's to say: 11.7's check 8, and the open box on a Baseline Profile (§15, Open) is where a
  slow one would go.

**What changed from the plan, and why.**

- **The saved event is found by its id, in `WayBack`, not by `NewEvents`.** The plan recorded
  `NewEvents.keys` and asked `NewEvents.first`: keys of an event's id and its start, made for
  Today's list. Over 33 days and more, with the reader away for as long as an editor takes, an
  event that was already there and moved (a sync, a drag in the calendar app) is a new key, and
  the sheet would have said «Done» with someone else's meeting. By id it is not new. A recurring
  event saved is one id with many occurrences: the first in the window is shown. `NewEvents`
  also works on an `Agenda`, which is filtered by the reader's choices; `WayBack` takes the
  instances as read, so nothing has to be unfiltered. ADR 0006's decision 7 names `WayBack` now.
- **The read on the way out is awaited.** «Open in calendar» calls the view model's `leaving()`
  and opens the editor when it returns (one read of the provider, off the main thread; a second
  touch meanwhile opens nothing twice). Started and not awaited, a fast
  save could be in the "before".
- **`REVEAL_WINDOW` is the sheet's own minute**, the same length as Today's and the month's:
  features do not depend on each other, and the constant is a line.
- **Without the calendar's permission there is no «Done».** Nothing can be read on the way out
  or on the way back: the proposal stands, and the sheet says nothing it has not seen.
- **The numeric order comes from the phone's locale** (`LocaleManager.systemLocales`), not from
  the language Tempo is set to speak in the per-app picker: that one is "en" or "it" with no
  region, and "en" alone reads "3/4" as the Americans do. Asked of Android as the pattern for a
  day and a month (`DateFormat.getBestDateTimePattern(locale, "dM")`), read by `TextEvent.order`.
- **The sheet goes down before the activity finishes** (`sheet.hide()`, then `close`): «Cancel»
  and «Done» otherwise cut the sheet off the screen with the window.
- **A share with no text finishes in silence.** The filter is `text/plain`, so a picture never
  offers Tempo; a `text/plain` file shared as a stream does, and has no `EXTRA_TEXT`. Tempo does
  not open the file (it would be reading what it was not handed as text) and has no page to say
  so on: the sheet does not come up. If the phone shows this is met in practice, a line said in a
  sheet is 11.6's or a later step's to add.
- **`setResult(RESULT_CANCELED)` first thing**, not at the end: whatever way the sheet is left,
  the selection is given nothing, and a text that can be edited is never replaced.
- **One filled button on «Done»**: «Propose it» where there is one, otherwise «Done».

**What it does not do.**

- It does not look for the event once the sheet is gone: closed before the calendar app wrote,
  the event is in the calendar all the same, and nothing says so.
- It does not tell two new events apart: saved one and, in the same minute, another synced in
  from elsewhere, the first to start is shown.
- A return that is not the return (anything that brings the sheet in front before the editor
  closes) would start the minute early; Today's same rule has not met one on the owner's phone.
  Check 4 of the device checks tries it with the "Open with" chooser.

**What step 11.6 finds.**

- The feature works end to end in the debug APK: the guide's chapter and the README's picture
  describe what is there. The words on screen are in `feature/fromtext`'s strings; the guide's own
  are 11.6's.
- For the README's picture: `FromTextSample` (`state()`, `done()`), `SheetFrame`, and the
  screenshots in `feature/fromtext/build/screenshots` (`from-text.png` the proposal,
  `from-text-done.png` the end).
- The privacy paragraph's facts: Tempo is given one text by the reader's own gesture, reads it in
  memory, keeps it nowhere (the saved state aside, which the system holds for the sheet's task),
  sends nothing, and writes nothing: the calendar app saves the event. With «Attach the message»
  on, the text goes into the event's notes and with them wherever that calendar syncs.
- §8 and §10 have the two doors; the changelog's `[Unreleased]` says nothing of the feature yet
  (11.4's fix of the switches for a screen reader is under Fixed).
- `docs/device-checks/from-text.md` is written; 11.7 runs it on the CI's APK of the branch.
- The log stands at 78 KB with this entry: 11.6's will pass the ~80 KB of «How it is made». As
  at Phase 10's (§15, Open, «Archive 03»), it is not archived in the middle of a phase: 11.6 opens
  the box in Open, and the archive is made at the phase's close.

### Step 11.6 built (owner, 3 Dec 2026)

Asked: "Implementa il punto 11.6. Poi pusha tutto github e crea la PR. Provo l'APK che crea la CI.
Non fare compilazioni qui in locale in questa ultima fase se non strettamente necessario." Built on
`claude/from-text`, after 11.5. Words only: the feature is as 11.5 left it.

**What was built.**

- **The guide**: a chapter after «Your calendar app does the writing», «From a message» / «Da un
  messaggio», under a new icon (`TempoIcons.Message`, a bubble with two lines, drawn as the
  others are). One paragraph and four things: «Two ways in» (the selection menu's «Create event»,
  which may be behind the three dots, and Share); «What it proposes» (the title, the date, the
  time and the place underlined where they were read, the day's sentence, both languages, a
  touch on an underlined part, a date asked and never guessed, several appointments one at a
  time); «Your calendar app has the last word» (nothing saved until saved there; back on the
  sheet Tempo says it is there when it finds it); «The message stays yours» (only the text handed
  over, no access to messages, email or notifications, no copy kept, nothing sent, and what
  «Attach the message» does: the text in the event's notes, and with them wherever that calendar
  syncs). The chapter names a door, which the guide's rule against teaching a control would keep
  out: this feature has no place on any of Tempo's pages, and the guide is where it is found
  (§11, 11.6: "the first run gains nothing").
- **The README**: `docs/screenshots/from-text.png`, by a `ReadmeScreenshots` class in
  `:feature:fromtext`, with its cell in the table; a paragraph in «What Tempo is» (a text is read
  only when the reader hands it one; no access to messages, email or notifications; no copy, sent
  nowhere); a line in the features; a clause in «Private by design»; `fromtext` in the project's
  structure. No dashes.
- **The changelog**: `[Unreleased]`, Added, first.

**The picture.** The sheet for the clinic's booking (the corpus's public health shape, in
English), on a Saturday with a breakfast before the visit and a lunch after, so the day's
sentence says from when to when the reader is free. Behind it, not the plain ground the module's
tests draw the sheet on, but a stand-in for the app the text came from: who wrote and the message
in a bubble, under the sheet's scrim, in the theme's own colours and in no app's look. The
picture then says the one thing a sheet alone does not: that it stands over the message.

**What was measured.** By the owner's word, nothing was built here that the CI builds: no full
`test`, no lint, no APK. Two Gradle runs only: `spotlessApply`, and one that draws the README's
picture (a committed file no CI makes) and runs `GuideScreenTest`, whose screenshots were looked
at: its nine tests green, after one of the two new
ones was corrected (it looked for a line under the fold without scrolling to it: the CI would have
been red on it); the chapter in both languages; the walk at twice the text size on a small phone,
35 screens where it was 29 (`maxScreens` raised from 40 to 50, so the walk still reaches the end).
The rest is the CI's on the pull request (formatting, the forbidden permissions,
every test, lint, then the APKs), and its result is the pull request's.

**What changed from the plan, and why.**

- **The privacy paragraph is in «What Tempo is»**: the README has no section on privacy, and that
  is where it says what Tempo reads and does not write.
- **The picture has a message behind the sheet**, as above; the plan asked for the sheet.
- **Archive 04 waits.** With this entry the log passes the ~80 KB of «How it is made». As at
  Phase 10's close, it is not archived in the middle of a phase whose steps point to this log's
  entries by name: a box in Open, closed at Phase 11's close (after 11.7 and the merge).

**The pull request.** Opened with this step, by the owner's word, titled as the phase: the
branch's eight commits (11.1 to 11.6), what changes for the reader, how it is built, what was
checked, and 11.7's eight checks still to do on the phone, from `docs/device-checks/from-text.md`.
Not to merge before them: the merge is the owner's.

**What step 11.7 finds.** The CI's debug APK of the branch; `docs/device-checks/from-text.md`;
and, for what the phone says, §15's «Step 11.3 built» (a whole day handed over) and «Step 11.5
built» (the tasks, Back, the return, the cold start).

### The review before 11.7, and its corrections (owner, 4 Dec 2026)

Asked: "Prima di chiudere con lo step 11.7 fai una review di controllo del codice fatto nella fase
11", and, on its findings: "Correggi tutta la tabella e anche tutti i punti lato Android come
pensi sia meglio fare. Non lasciamo punti aperti. Poi pusha così parte la CI e provo l'apk che
genera." On `claude/from-text`, after 11.6, before the phone.

**How it was reviewed.** The Android side read whole (the activity, the manifest, the door, the
view model, the sheet, `DraftEdit`, `DraftDay`, `WayBack`); the parser read in two halves, and
every suspicion run as a throwaway test on the texts that would show it, deleted after. Nothing
crashed, no span left its text, no rule of the phase was broken (no permission, no log, no
regular expression, the text in no exception's message). What was found were misreadings: common
shapes of a message read wrong and said with no note, two of them a date made up, against "never
a guessed date". All corrected here, each with its test first; §4.8's rules say them in place.

**The parser, dates and times** (§4.8, rules 2 to 13).

- A weekday and two figures with a dot are that weekday's hour ("giovedì 10.30" was 30 October of
  next year, with no time); a date only where it falls on that weekday within ninety days, or
  after "il".
- Two figures with a slash that count something are no date: "24/7" and "7/7" with no date's word
  before them, a pair before a unit ("10/15 minuti", "3/4 persone"), after an hour's word
  ("verso le 5/6"), alone in brackets at a line's start ("(1/2)"). "H24" is no hour.
- A range's end is not taken on trust: a figure that counts something ("ore 20:00 - 4 persone"),
  a phone number's first group, a word that is a number only where an hour is expected ("- sei
  pregato") end nothing; "from 3 to 5 days" is no time.
- A «not a date» word with no colon is a label only before figures, and silences those figures,
  not its line: "Codice prenotazione 4512, visita il 12/12/2026 alle 10:30" and "Phone interview
  … on Thursday at 2pm" read their date. With a colon, a full stop or an emoji, as before.
- A part of the day after a range's end speaks for its start ("dalle 8 alle 10 di sera" is 20 to
  22); "il 12 di mattina" is the 12th, with `VagueTime`; "alle 12 di notte" is midnight; a quarter
  is taken off after rule 5 ("alle 7 meno un quarto" is 6:45, "alle 1 meno un quarto" 12:45);
  "primo dicembre 2027" keeps its year.
- A time written beside the chosen date is not beaten by a labelled time elsewhere ("Orario:
  9-13", the opening hours); the time label's path asks what the date label's asks ("⏰ 15 minuti
  prima" is no hour); "tra 2 sett" is two weeks, "giù" no June, "grazie alle 3 colleghe" no hour,
  a price after its word no hour; a date and its time in one run ("12/12/2026-10:30") are read
  each; "corso" before a date is a course, not a street.
- An email address or a link followed by punctuation, or in brackets, is set aside whole. The cap
  of 4,000 ends at the last space before it (`TextEvent.readLength`, which the sheet now shows
  the text by): "12/12/2026" is never read as "12/12/20".

**The parser, titles and places** (§4.8, rules 13 to 16).

- The words between a date and its own time are the title ("Giovedì calcetto alle 20" had none):
  what lies between two dates is still the second one's.
- A greeting is skipped with its title's tail ("Gentile Sig.ra Rossi," left "Ra Rossi, la
  aspettiamo"), and one with no comma does not take the appointment's first word.
- Italian "a" makes no verb of the appointment's word: "cena a casa mia venerdì alle 8" is a
  dinner, at 20:00, and two of them are two drafts. The evening's word must be in the hour's own
  sentence, and one of yesterday's is no appointment ("Grazie per la cena di ieri! Ci vediamo
  lunedì alle 8" is 8:00).
- 🏥 🏢 🏠 📌 label a place only where what follows reads as one (no appointment's word first, no
  date, no time on the line): "🏥 Visita cardiologica" is the title again. 📍 and the words with a
  colon are as before.
- "appuntamento da/con" needs a name, a trade or an article ("da confermare" named no one); a name
  in capitals comes out of them ("Dott. Verdi", "Appuntamento · Poliambulatorio San Luca"), and a
  name too long is cut, never "Appuntamento ·" alone.
- A street's number is no amount and no count ("Corso yoga 80 euro"), a small "via" after a plain
  word is the preposition, "presso di noi" no place, "sala d'attesa" whole; no address, link or
  stray bracket in a title or a place; an email's subject is cleaned as a title is; English words
  right after a date are the title's ("Tomorrow team meeting").
- A draft's alternatives never hold another draft's date. `Places.nameWord` is a loop (a text
  built for it overflowed a 256 KB stack).

**The Android side.**

- **`WayBack` reads no years.** A draft's date more than 62 days from today (`DAYS_APART`) is
  read with its own month and today's, two reads, and not the stretch between: the old one window
  held in memory every event from today to a deadline of 2030, twice, before the editor opened.
  The platform's provider was read for it (`CalendarProvider2.acquireInstanceRangeLocked`, on the
  AOSP mirror): a query past what it has expanded makes it expand every recurring event up to
  there, and keep it. Any read of a far date costs that; the one on the way out no longer adds
  the years' rows to it.
- **A date that has passed is not read**: `DraftDay.of` answered nothing for it, and the query
  was made all the same. The sheet says it is past; without the permission it no longer says, of
  that day, that it cannot read it.
- **A calendar app that does not open is said.** `startActivity` failing (the app removed since
  the sheet looked, or refusing the event) left a button that did nothing: `notOpened()` now
  forgets the hand-off and the sheet says no app can create the event, until the reader's next
  return. And the notes are cut at 20,000 characters with «…» (`CalendarIntents.NOTES_LENGTH`):
  the message attached was the whole text, and an intent too large opens nothing.
- **The phone turned is no return.** `FromTextActivity.onStop` says `turning()` when the activity
  goes to be drawn again; the `reread` that follows does not end the minute's look, and starts it
  where the phone was turned while the reader was in the calendar app.
- **«Add a place»** touched and not yet written in survives a rotation (`rememberSaveable`); the
  activity's comment says what the view model does after the process was put away (it reads the
  text again: the corrections are a rotation's to keep, not that).

**What was left as it is, and why.** A lexicon's homographs ("first class", "This is a test"): by
design, shown and corrected. "at 3 locations" is still 15:00: the comment that said otherwise was
corrected, since telling a plain noun from an hour's needs words this vocabulary does not have.
In a text all in capitals, "APPUNTAMENTO CON ANNA ROSA" names no one (it cannot be told from "CON
URGENZA") and the title is the sentence's. The title made from a first sentence is still the
text's first, also where the date is in the second ("Grazie per la cena di ieri" over "Ci vediamo
in ufficio"): the hour is right, the title is the reader's to change. Which draft a labelled place
goes to among several.

**What was measured.** `spotlessApply`; then one run of `test`, `:app:lintDebug` and
`:app:checkForbiddenPermissions`, green: `:core:domain` 607 tests,
`:core:calendar` 42, `:feature:fromtext` 101, `:app` 34. No test that was there had its
expectation changed. The review's own texts were read once more after the corrections, in a
throwaway test, and came out as written above. Nothing here changes what the sheet looks like:
no picture was drawn again. The parser on 4,000 characters of its worst shapes stays well under
100 ms on the JVM.

**What 11.7 finds.** The same eight checks, on the APK of this commit; in check 2, the shapes
above are worth a try on the phone ("giovedì 10.30", "Giovedì calcetto alle 20", "Gentile Sig.ra
…", a line of "Codice prenotazione …" before the date); check 4 gained the rotations.

### The titles the review had left, corrected (owner, 4 Dec 2026)

Asked, of what the entry above left «as it is»: "Quello che è 'rimasto per scelta' lo condividi
onestamente?" Not all of it: tried on ordinary messages, the title made from a text's first
sentence was wrong whenever a sentence came before the appointment ("Ciao Marco, come stai? Ci
vediamo giovedì alle 18 al bar." was titled "Come stai"), which is how a chat is written; and a
count was taken for a title. Then: "Procedi con le correzioni che suggerisci (tutte quelle che
ritieni giusto sistemare)". This entry changes the one above, «What was left as it is»: its
fourth case is corrected here. Same branch, after it.

**What changed** (§4.8, rules 5, 14 and 15, in place).

- **The made title is the sentence that says when** (rule 14 (d), which was "the first
  sentence"): the sentence that holds the draft's date, or its time where there is no date,
  without the date, the time and the place. The text's first sentence only when that one leaves
  no words of its own: nothing, or only what a preposition brings in ("Saggio di danza. Sabato
  alle 17 in palestra." is still "Saggio di danza"). "Ciao Marco, come stai? Ci vediamo giovedì
  alle 18 al bar." is "Ci vediamo al bar"; "Thanks for yesterday! Let's meet on Monday at 9 at
  the office." is "Let's meet at the office". What comes before it (an appointment named, the
  weak word with who sent it, the subject) is as it was. §11's step 11.2 still says "the first
  sentence": the plan as it was written.
- **A count is no title.** A word of the lexicon that a figure counts of something else is not
  the appointment ("Corso yoga 10 lezioni" is "Corso yoga", not "Lezioni"), and a made title ends
  before a bare price or count ("Corso yoga 80 euro, inizio …" is "Corso yoga"; "… ore 20:00 - 4
  persone" has no title, and the field is the reader's). One brought in by a preposition or an
  article stays ("il tavolo per 4 persone", "Festa per i 18 anni di Luca"), and a share ("20% di
  sconto") ends nothing.
- **A street after a plain word** is a street where it has its name's capital and its number
  ("ci vediamo via Roma 3 domani" is the place "via Roma 3"): the first correction's small "via"
  had taken it for the preposition. "via Satispay 15 euro", "via PEC 3 documenti" stay none.
- **A moment is no appointment**: "dopo", "prima di", "after", "before" and an appointment's word
  say when, not what ("Dopo cena ci vediamo alle 9 da me" is "Ci vediamo da me"), and an
  evening's word there still moves the hour of its own sentence (21:00; rule 5).

**What it costs, known and left.** An announcement followed by an invitation now takes the
invitation: "Festa di compleanno di Luca! Vi aspettiamo sabato alle 16 da noi." was "Festa di
compleanno di Luca" and is "Vi aspettiamo da noi" (no word of the lexicon in it: "festa" is not
one). It cannot be told from "Thanks for yesterday! Let's meet …" without a list of verbs, and of
the two mistakes this one still titles the appointment, where the old one titled the small talk.
A moment covers only the appointment's word ("Dopo la visita cardiologica ci vediamo al bar" is
titled badly). "passa via Verdi 12 quando vuoi" is no place: a plain word after the number cannot
be told from "via PEC 3 documenti". The other cases of the entry above stand: the homographs, "at
3 locations", a name in a text all in capitals.

**What was measured.** `spotlessApply`; then one run of `test`, `:app:lintDebug` and
`:app:checkForbiddenPermissions`, green: `:core:domain` 614 tests, `:feature:fromtext` 101, `:app`
34. Three expectations changed, all of them tests the entry above had added (the two texts of
yesterday's dinner, and "Corso yoga 80 euro, inizio"); no older one did. The texts above were
read once more after the change, in a throwaway test, and came out as written here.

**What CI found, and its correction.** The push's run failed at rule 12's guard ("four thousand
characters of words and figures are read at once", under 100 ms): the count's rule asked every
figure of a run how long its run is, so "1/1/1/…", 2,000 figures joined, was read in a time that
grew with the square of its length: 55 ms on the machine the round was measured on, under the
guard, and over it on CI's. A run is now asked at its first figure only (`Tokens.startsRun`):
0.65 ms, and twice the text takes twice the time. Six texts of this round's rules joined the
guard's list (figures and commas, counts, moments, short sentences), each read in under 1.5 ms.
Measured again after it: the same gates, green.

### Phase 11 checked on the phone (owner, 4 Dec 2026)

The APK of commit `ff093fc` (PR #39), from the CI's run of the push: the branch with the
review's corrections and the two entries above. The owner, of step 11.7's checks
(`docs/device-checks/from-text.md`): "Ho fatto i test indicati e mi sembra ok". The word is on
the whole. Not said one by one: which calendar apps the hand-off was tried on, and whether
TalkBack (check 7) could be run, which on 26 Nov 2026 the owner had no way to do (Open, «TalkBack
on Phase 10's new places»); the tests pin the sheet's labels, its roles and its touch targets,
and what a device adds is the order and how it reads aloud. Step 11.7's box in §11 is ticked.

**What the entry above left, asked again.** The owner: "Le cose che restano sbagliate pensi che
si possono sistemare con semplicità o meglio per ora lasciare così?" Answered, each case looked at
in the code: left as they are. An announcement told from small talk needs a list of verbs; "Dopo
la visita cardiologica…" needs to know which word belongs to the appointment, and a rule on a
word's ending would take "Dopo la visita passa da me" with it; "passa via Verdi 12 quando vuoi"
cannot be let in without "via PEC 3" coming back as a place, and a place made up is worse than
one missing; the English cases are grammar. One is a line of the lexicon: "festa", "compleanno",
"party", "birthday" as an appointment's words would title "Festa di compleanno di Luca! Vi
aspettiamo…" by its first sentence. Not added now: the words this review found wrong were nearly
all words a list had let in ("test", "class", the small "via"), "festa" is a holiday too, and
"Buon compleanno! Ci vediamo sabato alle 20" would be titled "Compleanno". They are better chosen
from the messages the owner receives, after some weeks of use; nothing is built or planned of
it. All but one of these are titles and places, seen on the sheet and corrected there before the
hand-off; "at 3 locations", read as 15:00, is the one that proposes a time. The owner then: "Si,
spunta la casella e pusha tutto. Poi faccio merge."

With this entry the pull request is ready for the owner's merge. After it, the box in Open:
archive 04, and Phase 12's step 12.0.
