# PLANNING's archive

The closed periods of Tempo's plan, one per file, **frozen**: they are not edited. The living
plan (the architecture, the phases still open, what is open, the log of the current period) is
[`PLANNING.md`](../../PLANNING.md), which also says how to archive. A decision that changes one of
these is written there, naming the one it changes.

This index is written by `tools/planning_index.py`: it is not edited by hand. Every section
(`##`) and subsection (`###`) heading of the archive with its line, and every dated entry of a log
kept as a list, to look up a reference by name or by date and read from the right place. The log
of the current period is not here: it is in `PLANNING.md`, short, and searched there.


## [01-phases-0-8.md](01-phases-0-8.md): PLANNING, archive 01: from the repository to Phase 8, 7 to 30 October 2026

- L13: 11. Delivery phases
  - L17: Phase 0 — Foundations
  - L41: Phase 1 — The calendar engine (highest risk)
  - L62: Phase 2 — Settings
  - L77: Phase 3 — Today and onboarding
  - L108: Phase 4 — The widget
  - L136: Phase 5 — The guide, accessibility and polish
  - L146: Phase 6 — Release on GitHub (v1.0.0)
  - L158: After 1.0
- L164: 15. Decisions log and open questions
  - L166: Decided
    - L168: 7 Oct 2026, Phase 0. The repository is `fiorenzobrioni/tempo`
    - L169: 7 Oct 2026, Phase 0. Passo's build, copied
    - L170: 7 Oct 2026, Phase 0. `minSdk 34`, Passo's (owner)
    - L171: 7 Oct 2026, Phase 0. No Room
    - L172: 7 Oct 2026, Phase 0. The forbidden list is Passo's, plus `WRITE_CALENDAR`, `READ_CONTACTS`, `WRITE_CONTACTS`
    - L173: 7 Oct 2026, Phase 0. Tempo's own debug key (`tempo-debug` / `android`, committed), not a sister's
    - L174: 7 Oct 2026, Phase 0. The design system is Passo's (itself Chiaro's)
    - L175: 7 Oct 2026, Phase 0. The launcher mark
    - L176: 7 Oct 2026, Phase 0. The concept's corrections (VISION, From the concept to this vision)
    - L178: 7 Oct 2026, owner's review of VISION.md. Every suggestion of the vision accepted, and its open questions answered
    - L187: 7 Oct 2026, Phase 1. A timed event that covers a whole date (a conference from Monday 9:00 to Wednesday 17:00) is in…
    - L188: 7 Oct 2026, Phase 1. Free time is the time between two busy events, plus, today, from now to the next one
    - L189: 7 Oct 2026, Phase 1. An instance whose calendar is not in the calendar list (a sync landing between the two queries) is…
    - L190: 7 Oct 2026, Phase 1. The provider's codes read defensively
    - L191: 7 Oct 2026, Phase 1. `ACTION_EDIT` is not built
    - L192: 7 Oct 2026, Phase 1. "Denied for good" needs to know whether the permission was ever asked, which Android does not say
    - L193: 7 Oct 2026, Phase 1. The query window is today's start minus a day to the horizon's end plus a day (`AgendaWindow`), so…
    - L195: 7 Oct 2026, Phase 2. A calendar choice finds its calendar by id within the same account first (a calendar renamed in its…
    - L196: 7 Oct 2026, Phase 2. The calendar's colour is a dot (`CalendarDot`), stepped in lightness by `markColor` until it reads…
    - L197: 7 Oct 2026, Phase 2. The guide's card is not drawn until the guide exists (Phase 5), and the agenda's settings are on…
    - L198: 7 Oct 2026, Phase 2. The permission card's button is a filled one
    - L200: 7 Oct 2026, Phase 3. The day's sentence names what the reader acts on next
    - L201: 7 Oct 2026, Phase 3. Free rows on today only
    - L202: 7 Oct 2026, Phase 3. Today's past events fold into one "earlier" row from two of them up, so the morning never pushes…
    - L203: 7 Oct 2026, Phase 3. The clock is the hero at 80sp, grown with the reader's text size through the density (Android 14's…
    - L204: 7 Oct 2026, Phase 3. The new-event button floats, as the owner's concept asked
    - L205: 7 Oct 2026, Phase 3. A row's words are cleared from the semantics and said once, as one sentence, by its description
    - L206: 7 Oct 2026, after Phase 3. The launcher ring turns slate, a pale grey-blue to a deep slate (owner: the peach, rose and berry…
    - L207: 7 Oct 2026, after Phase 3. The welcome page shows the launcher icon itself, cropped round as a launcher shows it, in place of…
    - L208: 7 Oct 2026, after Phase 3. Signing until the release key exists (owner: a temporary key, so the app is never reinstalled)
    - L209: 7 Oct 2026, after Phase 3. A crash at launch on a Galaxy Tab S8+ (owner), not reproduced here
    - L210: 7 Oct 2026, after Phase 3. The tablet's crash is the release build's only (owner: the debug build starts), so R8's
    - L211: 7 Oct 2026, after Phase 3. The tablet's trace named it
    - L213: 8 Oct 2026, Phase 4. A touch on the time can open the phone's clock app
    - L214: 8 Oct 2026, Phase 4. The cards say clock times and counts, never minutes from now
    - L215: 8 Oct 2026, Phase 4. On a card, a date's all-day events share one row ("All day · Design Week, Anna's birthday", counted…
    - L216: 8 Oct 2026, Phase 4. The default 4×2 «Agenda» is the side form (the clock and the date in a column, five events beside…
    - L217: 8 Oct 2026, Phase 4. The date on a card is a `TextClock`, so it turns at midnight exactly whatever the alarm's delivery
    - L218: 8 Oct 2026, Phase 4. An event's touch opens its occurrence in the calendar app by default (Tempo's Today is the other…
    - L219: 8 Oct 2026, Phase 4. The widgets' refresh also runs when Tempo's settings change and when the reader leaves the app…
    - L220: 8 Oct 2026, Phase 4. The first run's last button is now «Next» on the calendar's page and «Done» on the widgets' page
    - L222: 8 Oct 2026, after Phase 4. «In words» takes Passo's «At a glance» row sizes (owner, from the phone: beside Passo's card the…
    - L223: 8 Oct 2026, after Phase 4. «Agenda»'s one-row date follows (owner)
    - L224: 8 Oct 2026, after Phase 4. One set of sizes across the family's cards (owner: "where you see other points to make uniform, do")
    - L225: 8 Oct 2026, after Phase 4. A line of Glance text is budgeted with the pixel its font metrics are rounded up to (+1 dp)
    - L227: 8 Oct 2026, after Phase 4. «In words» is redesigned around a dial (owner, from the phone: on a 4×1 the time in words at 34 sp…
    - L228: 8 Oct 2026, after Phase 4. A crash on the owner's Galaxy S24 Ultra, retraced with the run's mapping
    - L230: 9 Oct 2026, review of the widgets. The calendar's broadcast, and a repaint that stays until it is drawn
    - L231: 9 Oct 2026, review of the widgets. The cards' words and layout, from the gallery (owner: "all of them")
    - L233: 9 Oct 2026, review of Today. The hero, redrawn
    - L234: 9 Oct 2026, review of Today. The agenda's layout
    - L236: 9 Oct 2026, review of Today. No second view of Today
    - L238: 10 Oct 2026, before 1.0. The release key, checked before a tag
    - L239: 10 Oct 2026, before 1.0. The welcome page, from the phone
    - L240: 10 Oct 2026, before 1.0. The first run's and Settings' line for «In words» still said what the card was before its dial…
    - L241: 10 Oct 2026, before 1.0. The launcher ring, azure to cobalt
    - L242: 10 Oct 2026, before 1.0. The checks on the phone, done
    - L243: 10 Oct 2026, before 1.0. The widgets' settings screen opens only for one of Tempo's own cards (`configTarget`…
    - L244: 10 Oct 2026, Phase 5. The guide
    - L245: 10 Oct 2026, Phase 5. The accessibility pass is marked done by the owner after the final review of the whole
    - L246: 10 Oct 2026, Phase 6. 1.0.0, ready to tag
    - L247: 10 Oct 2026, Phase 6. Tempo 1.0.0 released on GitHub (`v1.0.0`, tagged by the owner: this sandbox's git proxy refuses a…
    - L248: 10 Oct 2026, after 1.0. The sister apps stay out of the app and the code
    - L249: 10 Oct 2026, after 1.0. A run of empty days says it is a run
    - L250: 10 Oct 2026, after 1.0. 1.0.1, ready to tag
    - L252: 13 Oct 2026, after 1.0. The widgets' type scale
    - L254: 13 Oct 2026, after 1.0. The launcher's corner
    - L256: 16 Oct 2026, after 1.0. The widget settings, in the family's one order
    - L258: 18 Oct 2026, after 1.0. The family's icons, made one suite
    - L260: 18 Oct 2026, after 1.0. The family's onboarding frame
    - L262: 18 Oct 2026, after 1.0. Time zones and clock changes, reviewed
    - L264: 30 Oct 2026, after 1.0. A review of the whole app
    - L271: 30 Oct 2026, after 1.0. Coherence with the family: Tempo follows Passo
    - L272: 30 Oct 2026, after 1.0. The review's proposals, planned
    - L274: 30 Oct 2026, after 1.0. The owner's answers on Phase 8
    - L275: 30 Oct 2026, Phase 8.1. Today: one free row, the alarm's door, the dial in the calendars' colours, the family's shapes
    - L280: 30 Oct 2026, Phase 8.2. The cards I: the rest of the day where the alarm was planned, «Agenda»'s list, the states, the…
    - L292: 30 Oct 2026, Phase 8.3. «In words» uses its room: the dial grows with the card, the next events as rows
    - L300: 30 Oct 2026, Phase 8.5. Step 8.4 on hold
    - L301: 30 Oct 2026, Phase 8.5. Time zones: the event's own, and a second clock
    - L312: 30 Oct 2026, Phase 8.6. Two weeks ahead, the first day's tip, the new event brought into view
    - L325: 30 Oct 2026, Phase 8.7. Today on a large screen: two panes

## [02-phase-8.md](02-phase-8.md): PLANNING, archive 02: Phase 8 and the 1.1.0, 30 October to 2 November 2026

- L13: 11. Delivery phases
  - L17: Phase 8 — 1.1: the review of 30 Oct 2026
- L115: 15. Decisions log and open questions
  - L117: Log since 2 Nov 2026, after archive 01
  - L119: PLANNING split: the living plan and the archive (owner, 2 Nov 2026)
  - L137: 1.1.0, ready to tag (owner, 2 Nov 2026, Phase 8.8)
  - L167: 1.1.0 released (owner, 2 Nov 2026, Phase 8.8)

## [03-phases-9-10.md](03-phases-9-10.md): PLANNING, archive 03: the reviews of November, the month, and Today's two grounds, 4 to 26 November 2026

- L14: 11. Delivery phases
  - L18: Phase 9 — The month, and the time's door (owner, 23 Nov 2026)
  - L46: Phase 10 — Today has two grounds: the graphic review (owner, 26 Nov 2026)
- L138: 15. Decisions log and open questions
  - L140: Log since 2 Nov 2026, after archive 02
  - L142: «In words» and Passo's «At a glance»: one circle at one size (owner, 4 Nov 2026)
  - L157: The family's circle at every size (owner, 4 Nov 2026)
  - L176: The owner's two-by-two keeps its title's second line (owner, 5 Nov 2026)
  - L191: «In words» kept to the event: «The day's note» (owner, 5 Nov 2026)
  - L205: The dial shows today only (owner, 5 Nov 2026)
  - L222: The new icon: the day's page and the clock (owner, 9 Nov 2026)
  - L257: The new icon checked on the phone (owner, 9 Nov 2026)
  - L263: The «New event» shortcut, an adaptive icon (owner, 9 Nov 2026)
  - L283: The adaptive shortcut checked on the phone, and Tetto in the family (owner, 9 Nov 2026)
  - L293: Today reviewed: one clock, one "now", one ground (owner, 10 Nov 2026)
  - L349: Today on the owner's phone: broken lines, the chevron, the status bar (owner, 10 Nov 2026)
  - L377: Today's vertical rhythm, and the sentence's size (owner, 10 Nov 2026)
  - L409: The dial: a cut arc fades, and the face stays while today has events (owner, 11 Nov 2026)
  - L454: The first run, reviewed with the family's (owner, 12 Nov 2026)
  - L484: The first run's lines balanced, in the four apps (owner, 12 Nov 2026)
  - L501: The family's widgets in order: «At a glance», 4×1, the app's colour, a seventh colour (owner, 15 Nov 2026)
  - L551: The first run's widget page shows the cards (owner, 15 Nov 2026)
  - L579: The month, and the time's door (owner, 23 Nov 2026; Phase 9)
  - L682: Phase 9 checked on the phone (owner, 23 Nov 2026)
  - L695: The month's button has no switch, and nothing is logged to a file (owner, 23 Nov 2026)
  - L730: Today has two grounds: the graphic review (owner, 26 Nov 2026)
  - L804: Step 10.1 built: the month's title whole, Today's rows moving, the launch's ground (26 Nov 2026)
  - L840: Step 10.2 built: Today's two grounds (26 Nov 2026)
  - L929: Step 10.3 built: the compact bar (26 Nov 2026)
  - L1017: Step 10.4 built: the month's grid, shared (26 Nov 2026)
  - L1110: Step 10.5 built: Today on a large screen, the month under the clock (26 Nov 2026)
  - L1211: Phase 10 checked on the phone and the tablet (owner, 26 Nov 2026)
  - L1221: The review before Phase 10's merge: seven findings (owner, 26 Nov 2026)

## [04-phase-11.md](04-phase-11.md): PLANNING, archive 04: the widgets' finishes, and from a text to an event, 26 November to 4 December 2026

- L13: 11. Delivery phases
  - L17: Phase 11 — From a text to an event (owner, 3 Dec 2026)
- L368: 15. Decisions log and open questions
  - L370: Log since 26 Nov 2026, after archive 03
  - L372: The review's fixes checked on the phone (owner, 26 Nov 2026)
  - L393: A finish for the widgets' ground (owner, 1 Dec 2026)
  - L418: The finishes reviewed: the aurora two lights, and the small things (owner, 1 Dec 2026)
  - L484: The finishes checked on the phone (owner, 1 Dec 2026)
  - L498: The CI goes through Google's mirror, and runs once for a push (owner, 1 Dec 2026)
  - L519: A card's settings: the process's work, and settled as they close (owner, 1 Dec 2026)
  - L544: A card's settings checked on the phone (owner, 1 Dec 2026)
  - L556: From a text to an event: the owner's answers (owner, 3 Dec 2026)
  - L613: Labels in a template, and the third door a phase (owner, 3 Dec 2026)
  - L651: Step 11.1 built (owner, 3 Dec 2026)
  - L761: An hour from 1 to 6 is the afternoon's, with its minutes too (owner, 3 Dec 2026)
  - L794: Step 11.2 built (owner, 3 Dec 2026)
  - L912: An evening's word moves an hour from 7 to 11 to the evening (owner, 3 Dec 2026)
  - L948: Step 11.3 built (owner, 3 Dec 2026)
  - L1083: Step 11.4 built (owner, 3 Dec 2026)
  - L1220: Step 11.5 built (owner, 3 Dec 2026)
  - L1397: Step 11.6 built (owner, 3 Dec 2026)
  - L1460: The review before 11.7, and its corrections (owner, 4 Dec 2026)
  - L1570: The titles the review had left, corrected (owner, 4 Dec 2026)
  - L1629: Phase 11 checked on the phone (owner, 4 Dec 2026)

## [05-phase-12.md](05-phase-12.md): PLANNING, archive 05: an event written in Tempo, and the 1.2.0, 4 to 9 December 2026

- L13: 11. Delivery phases
  - L17: Phase 12 — An event written in Tempo (owner, 3 Dec 2026; planned on 4 Dec 2026)
- L386: 15. Decisions log and open questions
  - L388: Log since 4 Dec 2026, after archive 04
  - L390: An event written in Tempo: the owner's answers (owner, 4 Dec 2026; step 12.0)
  - L487: Phase 12's plan reviewed: five corrections (owner, 4 Dec 2026; step 12.0)
  - L548: Step 12.1 built (owner, 4 Dec 2026)
  - L615: Step 12.2 built (owner, 4 Dec 2026)
  - L730: Step 12.2 on the phone: nothing to correct (owner, 4 Dec 2026)
  - L738: Step 12.3 built (owner, 4 Dec 2026)
  - L819: Step 12.3 on the phone (owner, 4 Dec 2026)
  - L827: Step 12.4 built (owner, 4 Dec 2026)
  - L870: Phase 12 checked on the phone (owner, 4 Dec 2026; step 12.5)
  - L888: The review before the merge (owner, 4 Dec 2026)
  - L949: A correction follows its appointment (owner, 4 Dec 2026)
  - L988: The date of «At a glance» stands as the card's label (owner, 7 Dec 2026)
  - L1022: 1.2.0, ready to tag (owner, 9 Dec 2026)

## [06-towards-1.3.0.md](06-towards-1.3.0.md): PLANNING, archive 06: towards the 1.3.0, 9 December 2026 to 2 January 2027

- L12: 15. Decisions log: 9 December 2026 to 2 January 2027
  - L14: 1.2.0 released (owner, 9 Dec 2026)
  - L22: CI runs that fail and pass on a re-run (owner, 10 Dec 2026)
  - L36: The build environment at the day's level (owner, 10 Dec 2026)
  - L46: After the new build environment: the code checked, and WorkManager 2.12.0 (owner, 11 Dec 2026)
  - L61: The cleaning after the new build environment (owner, 11 Dec 2026)
  - L88: The tests on Android 17's image (owner, 11 Dec 2026)
  - L106: WorkManager 2.12.0 on the phone (owner, 11 Dec 2026)
  - L116: The cards' date begins with a capital (owner, 21 Dec 2026)
  - L136: The widgets' grounds without bands (owner, 22 Dec 2026)
  - L150: The tall circle under 72 dp (owner, 23 Dec 2026)
  - L160: The app reviewed: seven defects (owner, 23 Dec 2026)
  - L178: The rest of the review: the reader's hours and titles, and the pages not read before (owner, 23 Dec 2026)
  - L199: Today reviewed again: where a door leads, the button, the dial's colours, the sentence's lines (owner, 24 Dec 2026)
  - L220: The other pages, kept of a piece with Today (owner, 24 Dec 2026)
  - L236: Settings, shorter: the privacy and About (owner, 25 Dec 2026)
  - L248: The guide in fewer words (owner, 25 Dec 2026)
  - L258: Android's cloud copy, only encrypted (owner, 26 Dec 2026)
  - L268: 1.3.0, prepared (owner, 2 Jan 2027)
