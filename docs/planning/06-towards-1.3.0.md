# PLANNING, archive 06: towards the 1.3.0, 9 December 2026 to 2 January 2027

> Frozen on 2 Jan 2027: a closed period of the log, moved here from `PLANNING.md` without
> changing a line. Not edited. The living plan is [`PLANNING.md`](../../PLANNING.md); the index
> of every title is [`README.md`](README.md). Here is §15's log from the 1.2.0 released to the
> 1.3.0 prepared: the build environment of December, the widgets' date and grounds, the review of the
> app and its corrections, Today, the month, Settings and the guide reviewed, and Android's copy only
> encrypted. No phase closed in it.

---

## 15. Decisions log: 9 December 2026 to 2 January 2027

### 1.2.0 released (owner, 9 Dec 2026)

**Tempo 1.2.0 is out** on GitHub: `v1.2.0` on `8cfd20d` (the merge of PR #43), tagged on `main` on 9 Dec 2026 at the owner's word ("tagga tu i repo"), after the owner merged the PR with its CI green. The release workflow is green in every step: the tag matches `tempo.versionName`, the gates, the signed build, the signature against the release key's fingerprint, the body taken from `CHANGELOG.md`'s 1.2.0 section, and the APK, its `.sha256` and the R8 mapping attached. The release is «Latest».

**Checked from the published page**, downloaded: `sha256sum -c` OK; signed by `CN=callbackdev`, certificate SHA-256 `a943d8ba…5858fe`, the fingerprint of `keystore/README.md` and the README; `versionName 1.2.0`, `versionCode 10200`; the permissions of 1.1.0 (`READ_CALENDAR` the only one asked); no crash page in its manifest, and not debuggable. The release's page has no relative link.

**State** says 1.2.0 released. Open, in §15, as before the tag: 1.1's battery check on the phone, the question on the two-row «In words», Phase 5's Baseline Profile and «Join».

### CI runs that fail and pass on a re-run (owner, 10 Dec 2026)

**The request.** "In questi 5 repo capita ogni tanto che la CI generi questo errore ma che se riavvio tutto termina con successo […] Vorrei risolverlo una volta per tutte." The five are the family's; this is Tempo's part.

**What was there.** Four runs re-run and then green since 5 Nov 2026. Three (5, 9 and 26 Nov) failed on the download of the Android image Robolectric fetches from Maven Central (429, where the log says), and one more was left red on 23 Nov on a jar of Robolectric's that Gradle resolves, answered 429 too; since CI resolves through Google's mirror (1 Dec 2026) it has not happened again, in ten days. The fourth (4 Dec) was `FromTextViewModelTest`, "the words are read once the typing pauses": its collector had not added the last state yet when the test weighed it, corrected the same day (`2abf0fa`).

**What changes.** Robolectric downloads the Android image its tests run on while they run, into `~/.m2`, outside Gradle's cache, so every run fetched it again. The workflows now keep that folder between runs (`actions/cache`): the copy is named after the images it holds, so a new one is written only when the tests asked for an image that was missing, and only after tests that passed; a branch reads its own or `main`'s; `release.yml` only reads. Without a copy the images are downloaded as before, through the mirror: the cache removes nearly every download, the mirror stays underneath.

**Left as it is.** `FromTextViewModelTest`'s burst still runs in real time: thirty keystrokes must each come within the 300 ms pause of the one before. It has never been seen to fail for that; it is written here so that a red one day has its first suspect.

**Not built here.** Nothing was compiled on the owner's machine, at his word ("non eseguire compilazioni qui […] le proviamo direttamente su CI"): the proof is the pull request's run, where the copy must be written, and read back by the run after it.

**The run.** The pull request's run (10 Dec 2026) is green and wrote no copy: nothing the tests are built from had changed, so every test task came from Gradle's build cache and no image was asked for. The first copy is written by the first run whose tests really run. The whole round, written and then restored by the next run, was seen the same day on Tetto's pull request, which has the same steps.

### The build environment at the day's level (owner, 10 Dec 2026)

**The request.** The owner asked for the five repos of the family "allineati a gradle, file di progetto, sdk e altro consigliati da Google alla data attuale", and gave the go to the levels proposed ("Ok, parti con questo piano e targetSdk 37 per tutti i repo"; Tempo compiles for and targets 37 already).

**What moves.** Gradle 9.8.0 to **9.8.2** (the wrapper's jar is that release's, its SHA-256 the one Gradle publishes), AGP 9.4.1 to **9.5.3**, Kotlin 2.4.20 to **2.4.21**, KSP 2.3.12 to **2.3.15**, the Compose BOM 2026.09.00 to **2026.12.00** (Compose 1.13.1, Material 3 1.5.0), lifecycle 2.11.1, Navigation 3 1.2.2, DataStore 1.3.0, Hilt 2.61, kotlinx.serialization 1.13.0, Robolectric 4.18.1, Spotless 8.12.0; **compileSdk 37 to 37.2**, Android 17's second minor platform and the newest stable one: Compose 1.13 asks for 37.1 at least (the pull request's first run stopped on it, at `checkDebugAarMetadata`), and 37.2 is the level AGP 9.5.3 itself names. The target stays 37: a target has no minor. Every number was read that day from Google's Maven, Maven Central and Gradle's own list.

**Left where it is, on purpose.** **Kotlin 2.5.0** (2 Dec 2026): its own table of tested versions stops at AGP 9.4.1 and Gradle 9.8.1, and neither KSP nor Hilt names it yet; it is for its first patch. **Gradle 9.9.4**, the newest: AGP 9.5 asks for 9.6.0 and AGP 9.6 will ask for 9.8.2, which is where this stops. **WorkManager** stays at the version proven on the phone under the widgets. Hilt 2.61 turns two validations on by default (duplicate keys of a map multibinding, `@AssistedInject`): a compile error if the code had one, and the run found none.

**Not built here.** Nothing was compiled on the owner's machine, at his word for this session ("lasciamo che compili sempre la CI"): the pull request's run is the proof of the build, the tests and lint. It is not the proof of the app: a new R8 and three months of Compose are in the APK, and no run starts it. The README's pictures were drawn on a runner from `main` and from this branch and compared byte for byte: 11 of 11 the same before and after, and the same as the committed ones. Hence the box in «Open».

### After the new build environment: the code checked, and WorkManager 2.12.0 (owner, 11 Dec 2026)

**The request.** "Ora vorrei fare lo stesso lavoro anche su Tempo: un controllo se è necessario intervenire sul codice dopo l'upgrade dell'ambiente di sviluppo. Verifica se ci sono upgrade, o altro consigliate da fare." The same work as Chiaro's and Passo's of that day. Nothing was compiled on the owner's machine: every figure below is a run on a throwaway branch, since deleted.

**What the check measured.** Nothing is broken: on `main`, with no cache, the build, the 1,252 tests and lint are green, Gradle names no deprecated feature of its own, and the README's 11 pictures drawn by the runner are the committed ones, byte for byte.

- **The compiler's warnings are 50, and were 46 before the upgrade** (the commit before it, built the same way). The four new ones are Material 3 1.5's and Compose 1.13's: `rememberModalBottomSheetState` twice (the month's jump, the sheet of an event from a text), the `Slider` of a card's opacity, and `InputTransformation.maxLength` on the event's field. Of the 46 that were there already: 21 are the tests' Compose rule, deprecated for its twin in `junit4.v2`; 6 are a coroutines test API used without its opt-in; 2 are safe calls Kotlin sees as needless (`FromTextPaste`); the other 17 are platform fields the tests read on purpose (Robolectric's `addResolveInfoForIntent` and `removeResolveInfosForIntent`, an alarm's `type`, the system's `AnalogClock` and its hands' tints, which the dial is made of).
- **Lint**: 10 warnings and a hint. Three strings nobody reads, two of style (`ModifierFactoryExtensionFunction` in `TodayScreen`, `UseKtx` in `WidgetDial`), five newer versions (Gradle's, WorkManager's, Kotlin's for its three plugins), and the hint on the shortcuts.
- **The libraries**: every one in the catalog is the newest stable of the day, read from Google's Maven and Maven Central, but WorkManager and the two left on purpose on 10 Dec (Kotlin 2.5.0, still at its `.0`, with KSP and Hilt unchanged since; Gradle 9.9.4).
- **The tests on newer Android images** (they run on Android 15's, `sdk=35`, and the app targets 37): on Android 16's twelve tests fail, on Android 17's thirteen. Twelve are one thing: British English writes a short date «Wed 7 Oct» from Android 16, where it wrote «Wed, 7 Oct» (CLDR's `en_GB.xml`, `MMMEd`: inherited «E, d MMM» up to release 45, «E d MMM» from release 46), and the tests pin the old form; the app asks the locale for its pattern, as it must. The thirteenth, on Android 17's image alone, is Today's first screen: the text sits a little taller there and the fifth event of the reference screen is cut by 9 px. Neither is a fault found in the app; both are the third step of this work.

**The list the owner agreed to** ("Ok parti, metti taglia"), in order, a pull request each: WorkManager 2.12.0; the cleaning that changes nothing on a screen, with one change he chose (the event's field cuts a text too long where it refused it, below in its own entry); the tests on Android 17's image.

**WorkManager 2.10.5 to 2.12.0**, the first. It changes what the 10 Dec entry had left («**WorkManager** stays at the version proven on the phone under the widgets»): 2.12.0 was seen by the owner that same 11 Dec under Passo's Glance cards on his phone (they redraw, the count is right; a night and a restart were still to see there). Tried alone here before it entered: the forbidden permissions' gate, the tests, lint and the minified APK all green; the APK is 19 KB heavier (5,449,487 bytes against 5,430,072 for `main`, built by the same runner). Its release notes from 2.11.0 to 2.12.0, read that day: the library's own `minSdk` rises to 23 and then 24 (Tempo's is 34), the default configuration runs its work on `Dispatchers.Default` and no longer on a thread pool of its own, fixes to network constraints and to retried work; nothing about content-URI triggers, unique work or the initializer. Unlike Passo, Tempo names WorkManager in its own code: the calendar's content-URI trigger (`WidgetRefreshArming`, §7) is its job, and `WidgetRefreshTest` and the arming's tests pass on 2.12.0. What no run sees is the phone's own scheduler taking that job: hence the box in «Open», beside the one of 10 Dec.

### The cleaning after the new build environment (owner, 11 Dec 2026)

**The request.** The second of the three the owner agreed to that day ("Ok parti, metti taglia"): what the compiler and lint say since the new build environment, put right where it changes nothing on a screen, and the one change he chose, in the event's field.

**What changes, and nothing on a screen.**

- **The tests' rule**: `createComposeRule`, `createAndroidComposeRule` and `createEmptyComposeRule` are deprecated for their twins in `androidx.compose.ui.test.junit4.v2` (not since Compose 1.13, as this line said until it was corrected the same day: their 21 warnings were among the 46 of the commit before the new build environment); the 21 test classes import those (17, 3 and 1). The new rule composes on a dispatcher that queues what it is given for the test's thread, where the old one ran it at once on whichever thread gave it (below, «A red run on the way»).
- **The opacity's slider** (`WidgetConfigScreen`, `OpacityRow`): Material 3 1.5 deprecates the `Slider` of a value, a range and steps for the one that takes a `SliderState`. The state is remembered and told the value at every composition, so the thumb stands where the caller says, as before; the same 19 steps from 0 to 100.
- **The two sheets** (the month's jump, the event from a text): `rememberModalBottomSheetState(skipPartiallyExpanded = true)` is deprecated for `rememberBottomSheetState` with the values the sheet may take, hidden and expanded: open or closed, never half open, as before.
- **The rest**: two safe calls nothing needed (`FromTextPaste`); the opt-in the compiler asked for six times in two test classes (`ExperimentalCoroutinesApi`, in `SettingsRepositoryTest` and `WidgetRefreshTest`); `withRotation` for a save, a rotation and a restore in the dial's fade (`WidgetDial`, lint's `UseKtx`); three strings no code reads, removed in both languages (`settings_second_zone_note`, `widget_config_cancel`, `zone_city_country`).

**The event's field cuts a text too long, where it refused it.** The field holds 50,000 characters (`FIELD_LENGTH`). `InputTransformation.maxLength` is deprecated since foundation 1.13 for two that say what they do: `maxLengthReject`, which is what it was (the whole insertion undone: read in the library's source), and `maxLengthTrim`, which keeps the insertion's beginning up to the limit. Asked which, the owner: "metti taglia". So a page put in from the keyboard or the system's menu leaves its first 50,000 characters, as the page's own «Paste» always did; until now nothing happened, and nothing said why. A test of it in `FromTextFieldTest` («a page put in by the keyboard is cut to what the field holds, its beginning kept, not refused») and a line under the CHANGELOG's «Unreleased»: of this step it is the one thing a reader can meet.

**The keyboard's tests, told their mode.** On the new rule `TodayKeyboardTest`'s two tests failed: the row never took the focus. Measured on a runner, the test printing the window's state: under the old rule the window is out of touch mode, as the test's own outer rule had set it, and the row takes the focus; under the new one it is in touch mode whatever was set before, because the rule sets the mode it is configured with around every test (`ComposeUiTestConfig.inputMode`, touch unless said; read in its source). The test now says it to the rule (`InputMode.Keyboard`; no time limit, as the rule without arguments has none) and its own outer rule is gone. Nothing of the page changed, and what a row does under a keyboard is tested as it was.

**A red run on the way: the start's test, once.** The first pull request's run (#47) failed on `AppLaunchTest`, «a tablet on its side»: `IllegalStateException: LayoutNode should be attached to an owner`. Nothing points at WorkManager: under the old rule the test passed in the six other whole runs of that day (one on 2.12.0) and, run alone, 25 times of 25 on 2.10.5 and 25 of 25 on 2.12.0. The trace says what it is. The frame that failed was being measured on a worker thread of `Dispatchers.Default` (`CoroutineScheduler$Worker.run` at the trace's foot): a state set from that thread resumed its collector there, and the collector the recomposer and its frame, because the old rule's dispatcher is unconfined and runs what it is given at once, on the thread that gave it. A frame off the test's thread, with the test's thread on the same tree, is how a node comes to be detached under a measure (the reading; the trace shows the thread, not the other one's step). It is the reason the library gives for the new rule («The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher»). So this step closes the road the failure came by. It cannot show that the failure is gone, of a thing seen once in 57 runs: on the new rule the test passed in this step's two whole runs and 25 times of 25 alone. The run of #47 was started again and passed. If it comes back on the new rule, this entry is where to start from.

**Left as it is.**

- Lint's `ModifierFactoryExtensionFunction` on `LazyItemScope.moving()` (`TodayScreen`): it gives the modifier that slides and fades a list's item and needs the item's scope for it (`animateItem`); as an extension of `Modifier` it would take the scope as a parameter, for no gain. It was in the list as one of lint's two hints of style to put right; read in the code, it stays.
- Lint's hint on telling the launcher a shortcut was used (`LauncherShortcuts`), and the newer versions left on 10 Dec (Kotlin 2.5.0, Gradle 9.9.4).
- The compiler's 17 warnings that remain, all in tests: 12 are Robolectric's way to say which app answers an intent (`addResolveInfoForIntent`, `removeResolveInfosForIntent`), deprecated for one that wants a whole declared component the tests have no use for; 5 are the platform's own, read on purpose in `WidgetDoorsTest` (the `AnalogClock` a card's clock is, its hands' tints, an alarm's type).

**Measured**, on a runner and with nothing from the cache: the compiler's warnings 17 from 50 (46 before the build environment); lint 5 warnings and a hint from 10 and a hint (what is left: Gradle's version, Kotlin's for its three plugins, the modifier); formatting; 1,253 tests, one new, all green; the README's 11 pictures drawn again there and equal to the committed ones pixel for pixel, the event from a text and a card's settings with its slider among them.

**Not built here.** Nothing was compiled on the owner's machine, as on 10 Dec: throwaway branches on GitHub's runners, deleted after.

### The tests on Android 17's image (owner, 11 Dec 2026)

**The request.** The third of the three agreed that day: the tests on the image of the Android the app targets, where they ran on Android 15's.

**What changes.** `sdk=37` in the ten modules' `robolectric.properties`. Nothing of the app: every difference below is in what the platform's image answers.

**The British short date.** Twelve tests spelled «Wed, 7 Oct»; from Android 16 British English writes «Wed 7 Oct» (the 11 Dec entry above, «What the check measured»). The app asks the locale for its pattern, so it writes what the phone does, and the tests now spell today's form (in `FromTextScreenTest`, `FromTextFieldTest`, `FromTextActivityTest` and `TodayScreenTest`). `DateTimeTextTest` holds both, each on its image (`@Config(sdk = [35, 37])`: a comma on Android 15's, none on Android 17's), and that with its year the form is one on both («Wed, 7 Oct 2026»). A KDoc's example in `FromTextWords` keeps its comma: true on Android 14 and 15.

**The start on Android 17.** `AppLaunchTest` names its images, and had Android 14's and 15's: a phone on Android 17, the calendar granted, is added, and starts.

**Today's first screen: measured, held where it was measured, and left to the owner.** `TodayScreenTest`'s acceptance of step 10.2 fails on Android 17's image alone: «Call with Lisbon expected 183.0 but was 174.0», the fifth row cut by 9 px of 183 at that density (3 dp of 61). Measured with the test printing each part's place on the three images: on Android 15's and 16's the row ends 3 px (1 dp) over the list's foot; on Android 17's the hero's sentence is 174 px tall where it was 168 and tomorrow's heading 348 where it was 342, 2 dp each, and everything under them is that much lower. A second probe, text alone: in the app's Google Sans a line of `titleLarge` (22 sp in a line of 28) is 90 px where it was 84, its baseline at 68 where it was 64; `headlineSmall` 97 where 96; `bodyMedium` 60 on all three. In Inter and in the phone's own face nothing changes on any image, and no line-break setting has a part in it. A third, the platform alone: the font's own metrics are the same on the three images (`Paint.fontMetrics` at 66 px: −63.76 and 18.88, which is the file's `hhea`, 966 and −286 in 1000), but the extent the platform gives for a text in that face, and for the locale (`getFontMetricsInt` over the text, `getFontMetricsForLocale`), is −68.24 and 20.72 on Android 17's image alone, and a `StaticLayout` that takes its line spacing from fallbacks, as Compose always asks, is 89 px tall there and 83 on the others. So a style shows it where its line height is under about 1.35 times its size: `titleLarge` in full, `headlineSmall` by a pixel. Where the larger pair comes from was not found: it is none of the file's tables (`hhea` and typo 966 and −286, win 1509 and 1079, the box 1000 and −238). The test is held on Android 15's image (`@Config(sdk = [35])`), with the reason in its comment; nothing in it was loosened. The question is a box in «Open», with three options.

**The README's pictures.** All eleven drawn again, on Android 17's image, by a runner; drawn twice there, the same pixel for pixel. Looked at one by one beside the committed ones: the same content in each, nothing cut and nothing moved out of place; text sits about a pixel lower, and what follows a title in Google Sans a few pixels lower (Today's list ends some 10 px lower). On Android 16's image two of them, the event from a text and the event written, differed from Android 15's by a faint shade over the whole picture, under 24 levels of 255 and with no shape (the scrim's, likely); not looked into further.

**Measured**, on a runner: 1,256 tests (the three new: the date on two images, the start on Android 17); with the first screen held on Android 15's image, all green; formatting and lint as after the cleaning.

**Not built here.** Nothing was compiled on the owner's machine: throwaway branches on GitHub's runners, deleted after.

### WorkManager 2.12.0 on the phone (owner, 11 Dec 2026)

**What the owner saw**, the same day, on the APK of CI's run 246 (pull request #49's, so with the three steps of that day), before the merge: "widget aggiunto si disegna"; "evento aggiunto o modificato nell'app arriva ai widget da solo (dopo qualche secondo, non istantaneamente, ma era così anche prima)"; "le impostazioni arrivano al widget. Ma succede che il primo cambio di impostazioni è veloce, il successivo bisogna aspettare qualche secondo, ma era così anche prima". All "a parte quello dopo una notte".

**What it closes.** The content-URI trigger, WorkManager's own job and the one thing Passo's check of 2.12.0 had not seen, works on this phone: a change in the calendar app reaches the cards with nobody opening Tempo. The some seconds before it are the design's (the box said "within about twenty seconds": the change is waited out before the cards are redrawn), and were there on 2.10.5.

**The second change of a card's settings, slower than the first.** Not this step's: he saw it before it, and it is what the entry of 1 Dec 2026 left («A card's settings: the process's work, and settled as they close», in archive 04; then "not instant, but better than before"). Written here as seen, not looked into: nothing was measured on it this day.

**Still open.** The box stays open for the night alone. The restart is taken as done on his word that only the night was left out; he did not name it among what he saw. The box of 10 Dec (the minified build after the new build environment) is not touched: he did not say which of the run's two APKs he installed.

### The cards' date begins with a capital (owner, 21 Dec 2026)

**The request.** On a screenshot of the home screen at 23:44, «At a glance» two rows high: «Nel widget la data inizia in minuscolo mentre nell'app inizia in maiuscolo. Vorrei uniformare e mettere in maiuscolo anche nel widget». It was asked on 7 Dec 2026 and answered no (archive 05, «The date of «At a glance» stands as the card's label»): the date was the system's `TextClock`, which cannot write a capital, and a date of Tempo's could be late at midnight. **This entry replaces that answer**, and 8 Oct 2026's («Phase 4», the date on a card, in archive 01).

**What changed the answer: how late, read in Android's source** (Android 16's `AlarmManagerService` and `AppStateTrackerImpl`; the same arithmetic on 14's and 15's). `AlarmManager.set`, as the cards armed their boundary, may come up to an hour late on a phone in use (75% of the wait, an hour at most), at the phone's next wake on one asleep, and in battery saver not until the saver is off. `setWindow` may be asked down to ten minutes without the exact alarms' permission; `setAndAllowWhileIdle` passes the saver, within the hour. The owner was shown three ways: the plain one; a `TextClock` from 23:00 to the redraw after midnight, never wrong («Cambio tra maiuscola e minuscola di notte non mi piace»); and this one, which he chose («Si, falla così»).

**Built** (ADR 0003, decision 18):

- **The date is text** (`CardDate`, `textViews`), written by `DateTimeText.date`, the function Today's hero uses: capital first, a numeric date as it is, on both cards and in every style. It is now in the app's own language where that is not the phone's; the `TextClock` wrote the launcher's.
- **The boundary is armed twice**, on one moment (§7, «Update strategy»): `setWindow` over ten minutes and `setAndAllowWhileIdle`. Both `RTC`, no permission, no wake-up. A phone waking after both are due gets them together and draws once (`BoundaryGate`).
- **A fault it uncovered, older than this**: in battery saver the cards' rows stayed as they were when an event ended, for the same held alarm. The second alarm answers it.
- **Every card arms midnight**, one with no agenda too: without the calendar's permission nothing was armed, since only the `TextClock` moved, and its date would have stopped. The boundary's receiver arms the next midnight before it redraws, for a read that fails.
- **Words**: the guide's «Clock times, not countdowns» said Android draws the clock and the date to the minute; it says it of the clock, and that the date turns shortly after midnight. The pickers' static previews in Italian take the capital.

**Rule changed.** §9.6 allowed one alarm of Tempo's; it is two on one moment. The rest of §9 stands: no exact alarm, no wake-up, no service.

**Verified here**: every module's unit tests, lint, formatting and the permissions' check; the widget gallery in Italian looked at, every form with its capital and nothing cut. The README's pictures are in English and do not change.

**Not seen here**: the midnight itself, and battery saver, on a phone. A box in Open.

### The widgets' grounds without bands (owner, 22 Dec 2026)

**The request.** On the owner's phone the Glass finish showed bands ("mi sembra che la sfumatura non sia omogenea ma si vedano delle bande"), seen first on Saldo's card; the code is the family's, and he asked for the correction here too.

**Two causes, both in the shared code.** Glass had four stops joined by straight runs, the second paler than the ones around it: a greyish stripe a third of the way down. And every ground was painted at a quarter of the card's pixels with the platform's dither, whose pattern came out as rows once enlarged.

**Built** (ADR 0003, decision 16, «No bands»): one curve for Glass, a smooth fall for the washes of Glow and Aurora, the ground at the card's own pixels with grain. Changes the painting decided on 1 Dec 2026 (archive 04, «A finish for the widgets' ground»). The grounds of an update share 3 MB (`groundScale`), since Android crashes an app whose update weighs too much and Glance sends every size of a card at once.

**The cost.** A finished four-by-two card carries about 1.8 MB where it carried 110 KB, at each redraw. When a card is redrawn does not change, and a flat card is as before.

**Verified here**: the tests of `:widget` and `:core:designsystem`, the gallery of the finishes looked at, the README's pictures drawn again and unchanged. `GroundPainterTest` has three new measures: no stripe down a pane, every row of the painted card at its own colour in all three channels at 100% and at 60%, and the weight the sizes of an update share. The whole suite, lint and the minified build are CI's run on the branch.

**Not seen here**: a phone. A box in Open.

### The tall circle under 72 dp (owner, 23 Dec 2026)

**The request.** A bug found and fixed in Saldo, whose widgets share these functions: a card less than 72 dp wide threw, stopped the other cards' update and crashed its settings. The owner asked to verify it here and correct it if present.

**Found.** `WordsFit.tallCircle` had the same formula: under 72 dp the card's inner width is less than the circle's floor (44 dp), and `coerceIn` throws on an empty range. No card of Tempo reaches it: only `tallPlan` asks for it, from 120 dp of width up, and a narrower card takes `cellCircle`. The two consequences are not here either: `TempoWidgets.update` draws each card on its own, and the settings' preview is guarded and asks `WordsFit.form` alone for its sentence. The other ranges computed in the widgets were read: none can be empty.

**Built.** The range's top is never under its floor, as in Saldo: every circle from 72 dp up is what it was. Two tests: every plan of «At a glance» from 40 to 119 dp (`WordsTest`), and both cards composed, inflated and drawn from the 40 dp the providers allow (`WidgetNarrowTest`). Nothing a reader sees changes, so nothing in the changelog.

**Not run here**, at the owner's request (the PC was busy): no build, no test, no formatting. CI on the pull request is the gate.

### The app reviewed: seven defects (owner, 23 Dec 2026)

**The request.** "Fai una review completa dell'app per verificare che non ci siano bug o errori nel codice"; then, on the findings, "sì, correggi tutti i difetti con un test per ciascuno".

**Fixed**, each with a test that fails on the code as it was:

1. **A restore could hide the wrong calendar.** A choice was matched by its id first and by its name after (Phase 2, archive 01, 7 Oct 2026). A restored phone gives the ids out again, so the id of the calendar hidden before may be another's now: both were hidden. And two calendars of one name in one account followed one choice. Now all the choices are matched to all the calendars together (`CalendarChoices.matched`), by id and name, then by name, then by id, each choice one calendar's. **This changes the archived rule.** What it still cannot tell: a calendar renamed while another takes its old name, from a restore; the name wins. `choiceFor` and `isShown` are gone; `shown` and `choose` take every calendar the phone lists.
2. **"Nothing on the calendar today" in the middle of a conference.** An event with a time that covers the whole date is in the all-day row (Phase 1), so the sentence and «At a glance» called the day free. With nothing at an hour left they now say that event, under way. The day's other events come first while there are any. A date with calendars' all-day events alone is still a free day, as decided. The dial does not draw such an event: its face is the hours' (5 Nov 2026).
3. **The cards' all-day switch hid that event too**, which Phase 1's rule says it must not.
4. **"0 more today"** on an «Agenda» row with an empty day, at the largest text sizes: the note did not fit, was left out, and was counted as nothing. The card now says "Free", the word «At a glance» has for the same day.
5. **A day's summary ended too early**: "2 events, 10:00 to 11:00" of a day with a night shift after them. With an event past midnight it says the count alone.
6. **«New event» opened again by itself.** A task begun by the launcher's shortcut keeps its intent, and Android starts it with that intent from the recents after a forced stop. Tempo now opens alone.
7. **A card's inks after a change of theme.** Redrawn while its Glance session was alive, a card took the new ground and kept the old inks. The rest of what was found there is a question, in Open.

**Verified here**: every module's unit tests, lint, formatting and the permissions' check.

**Not seen here**: a phone. Nothing in it needs a check of its own before a release; 1 is seen only on a restored phone.

### The rest of the review: the reader's hours and titles, and the pages not read before (owner, 23 Dec 2026)

**The request.** "Ora puoi chiudere facendo una review anche di queste cose": the parts of the reader of texts not read line by line (hours, titles, places), "mezzogiorno del 26 pranzo", which lost its date, and the rest of the guide, the settings, the first run and the widgets' settings.

**The reader.** All of it read, and about two hundred phrases tried with what each should give. Fixed, each with its tests, and §4.8 changed in place:

1. **"turno dalle 6 alle 14" was from 18:00 to 14:00 of the day after.** Rule 5 moves an hour from 1 to 6 to the afternoon; where that puts the start past its end, and as written it is before it, the range is now as written.
2. **The part of the day was heard only right before the hour.** "stasera cinema alle 9" was 9:00, "domani mattina sveglia alle 6" 18:00. It is now heard through its sentence, up to another date or time. "sabato notte alle 2" was 14:00.
3. **"mezzogiorno e un quarto"** was 12:00, and "e un quarto" the title.
4. **"del 26"** was no date, where "dell'8" was. After an hour it is one whatever follows; elsewhere as "il 26" is.
5. **"questa sera", "questa mattina", "questo pomeriggio"** are today, as "stasera" and "this evening".
6. **"31.12 ore 20"** gave neither the date nor the hour.
7. **Lengths**: "un'ora e 30", "un'ora e un quarto", "1h30" were an hour; "tre quarti d'ora", "2,5 ore" nothing. "Durata" is no title any more.
8. **Titles and places**: a closing quote was dropped ("Webinar "Kotlin 2.4"); "Visita guidata agli"; "Parents' evening" lost its evening.

**Left as it is**, by the rules: "il 31 cenone alle 20" asks for the day (a figure before a word that is not a date's may count it, rule 10); "la riunione delle 15" and "entro le 12" bring in no hour.

**The pages.** Two defects in the settings and the guide, none in the first run and the widgets' settings: a phone without Android's page for an app's language crashed Tempo as the row was touched (it now opens the app's own page, or nothing); the groups' names in the settings (the widgets' too) and the guide's chapters were no headings to TalkBack. The next alarm's note said "beside the clock"; the line is under the sentence.

**Verified here**: every module's unit tests, lint, formatting and the permissions' check; every new test fails on the code as it was. **Not seen here**: a phone.

### Today reviewed again: where a door leads, the button, the dial's colours, the sentence's lines (owner, 24 Dec 2026)

**The request.** "Fai una review del design e UI/UX della schermata principale dell'app. Voglio sapere da te se necessita modernizzazione": what is wrong or could be better, "non aggiungere inutile rumore, solo valore aggiunto", and to be told plainly if the page is right as it is. Then the other pages, to keep them of a piece.

**The answer.** The page needs no redesign: read in some sixty of the tests' pictures (light, dark, evening, early morning, first day, Italian, twice the text size, tablet, foldable, a phone on its side) and in its code, its hierarchy, its two grounds, its type and its rhythm stand. Four things were found, two of them incoherences, and the owner took all four: "Applica tutte e quattro."

**1. One sign for each place a name leads to.** Since 23 Nov 2026 a chevron stood on every name that is a door ("one sign for one door", archive 03, «The month, and the time's door»). The month under Today's clock (step 10.5) took it too, for a page of Tempo's: on a tablet the date's chevron left for another app and the month's, under it, did not. Now `NameDoor` (`AgendaRows.kt`) has two: `INSIDE`, the chevron, further into Tempo; `OUTSIDE`, an arrow up and out (`TempoIcons.Outward`), the calendar app.

- *A day ahead's name on Today opens the month on that day* (`openMonth(date)`), where it opened the calendar app: the day is whole there (the ends and the places a line an event leaves out), and a new event can be put on it. It needs no calendar app, so it is always a door.
- The date at the top of Today and in its bar, and the chosen day's name on the month, stay the calendar app's, with the arrow. *This changes 23 Nov 2026's entry*, and keeps what the owner asked for in it: a point that opens the calendar app.

**2. The button opens the field.** *This changes ADR 0007's decision 1* (its section «The button's touch»): the touch of Today's and the month's new-event button is Tempo's field, its long touch the calendar app's new event. The field, the one thing no calendar app does as well, was a gesture only the guide told. Under the empty field stands «Use your calendar's form» (`FromTextTags.BLANK`, `FromTextViewModel.blankStart`): it opens the page the touch opened until now, from the same start, and the sheet goes, so the page under it finds the event saved and glows as it did. It goes with the first letter typed, at once and not with the next reading: a touch on it would lose what was written. In «When?» the month's chosen day comes before today and tomorrow. The free row, the long touch on a date and the launcher's «New event» are as they were.

**3. An event has one colour.** On Today's dial the focus was in the accent whether under way or next: at noon the 13:00 lunch was blue on the ring and its calendar's green in the list, beside a blue calendar, and against the page's rule that the accent means now (10 Nov 2026, archive 03). `DialArc.underWay` tells the two apart: under way, the accent; next, its calendar's colour in full (3:1 on the clock's ground); the ones after it quiet, as they were. The cards are untouched: their dial has two inks and no calendar's colours. The first day's tip and the guide say it so.

**4. The sentence breaks where it pauses.** Balanced lines broke inside the first clause with room for it whole ("Design review until / 11:00, then 3 more today."). Where that clause fits a line, the line ends with it (`SentenceText.broken`), never at the cost of a line more; a longer one is balanced as before. "60 minutes" keeps its number (a no-break space in the string, both languages). A screen reader hears the sentence as it was.

**Weighed and left.** The event under way's ground in the dark, the loudest thing there and rightly (checked on the phone, 26 Nov 2026). The button's brown in the dark: the least fine colour on the page, but the family's scheme, not this page's to change. A phone on its side, where the hero takes most of the screen: rare, and decided in ADR 0004.

**Checked.** `spotlessCheck`, `test` (every module), `:app:lintDebug`, `:app:checkForbiddenPermissions`, `:app:assembleDebug`. New tests: the arc's colour read from the page's pixels, under way and next; the sentence's lines, in both languages; a day ahead's door with no calendar app; the button's two touches on both pages; the form under the empty field, its start, and the sheet gone after it. The first screen holds the five events it held (411 × 891 dp): the break first made the sentence 3 dp taller, a line break set right against the comma being laid out taller on Android's side, and the last row was cut; after the space it costs nothing. The README's pictures of Today, the evening, the tablet and the month are redrawn. **Not seen here**: a phone (Open).

### The other pages, kept of a piece with Today (owner, 24 Dec 2026)

**The request.** The second half of the one above: "Poi vediamo anche le altre schermate per tenerle omogenee". The month, Settings, the guide, the first run, the sheet, the widgets and their settings read in the same way. None needs a redesign; three things were proposed, and the owner took them: "Applica tutti e tre."

**1. The month has Today's two grounds.** Today has had two since step 10.2 (26 Nov 2026, archive 03): what the page opens with, and the day it lists. The month was one flat page with a hairline in the middle, and on a tablet two columns with nothing between them. Its top row and its grid now stand on `surfaceContainer`, to the screen's top edge and with Today's round foot; on a large screen the whole leading pane is that ground. The chosen day is on the page. The hairline is gone, as a day's name lost its own in 10.2. The ground and its shape are one definition for both pages (`LeadGround.kt`: `leadGround`, `leadGroundShape`, Today's `heroGround` and `heroShape` until now), and the grid is told what it stands on (`MonthDays.ground`), so its marks keep 3:1 there: Today's month on a tablet, on its plate of `surface`, is drawn as it was.

**2. Settings: the arrow, and a quieter privacy.** The app's language, the license, the source code and the fonts' credit open another app: they wear the arrow of «Today reviewed again» (`ValueRow`'s `trailing` is now `leaves`). The guide's card keeps the chevron: it is Tempo's. The privacy statement was on `secondaryContainer`, the loudest thing on the page, and asks for nothing: it is a group as the others, its words and its shield unchanged.

**3. The guide opens on its chapters.** Eight titles under the introduction, each closed on its card (Settings' own groups, the page it opens from), a touch from what it says; several may be open. It was some two thousand words in ten screens, and an answer was found by scrolling past the others. Not a word is changed. From Today's first tip, which is about Today, the guide opens with that chapter open (`GuideKey.onToday`). A screen reader hears a heading, open or closed, with Android's own words for it (`expand`, `collapse`): no string added.

**The guide's words, read against the app** (owner, the same day: "Verifica se il contenuto della guida è aggiornato allo stato attuale dell'app"). So "not a word is changed" stood for the chapters' making only. Every sentence was checked in both languages; ten were behind or read wrong, and are right now: a day's name as a way into the month, said in Today's days ahead and in the month's chapter; the free row's touch, the calendar app's form and not "a new event", now that the + is Tempo's field; the day beside the month on a large screen; the widget's face, of one colour and not of the calendars'; a widget's finish (1.2.0's) and what it holds, among its settings; a card redrawn also as an event comes onto its dial; the widgets' settings, which Android's copy leaves out; declined invitations, which read as struck through "in the settings".

**Looked at and left**: the first run, the sheet, the widgets and their settings. The guide's card in Settings on the accent's container: on that page the accent has no "now" to be taken for.

**Checked.** `spotlessCheck`, `test` (every module), `:app:lintDebug`, `:app:checkForbiddenPermissions`, `:app:assembleDebug`. New tests: the month's two grounds read from the page's pixels, in both themes and on a tablet, and a mark stepped against the ground it stands on; the guide's eight titles on its first screen, a chapter opened and closed with the others as they were, Today's open from the tip, the closed chapters at twice the text size in Italian. The README's pictures of the month and the guide are redrawn. **Not seen here**: a phone (Open).

### Settings, shorter: the privacy and About (owner, 25 Dec 2026)

**The request.** A review of the family's settings pages, "soprattutto il testo della privacy che è troppo lungo"; the proposal was taken as made.

**1. The privacy statement is a row that opens** (`DisclosureRow`): the promise and one line on it stand, Android's backup is a touch away. *This goes further than the entry above* («The other pages, kept of a piece with Today», 2), which had quieted its ground and left its 72 words open. That creating an event happens in the calendar app left it: it is the guide's fourth chapter.

**2. About is three rows**: the version with who wrote Tempo, the code with its license, the typefaces. There were five and a group of credits with one row in it, and the GPL was named twice. The proposal had the credits on a page of their own, as Tempo's sisters have them; Tempo has one credit, and a page for one row would be a door to nothing.

**3. Four notes in fewer words**: the time's touch, the next alarm, a widget's own settings, the wallpaper's colours.

**Checked.** The module's tests, two new (the row closed and open, the typefaces and their license still named), and the page looked at in Italian at 360 dp.

### The guide in fewer words (owner, 25 Dec 2026)

**The request.** The guides of the family read together, and a before-and-after board of Today's chapter, taken as shown.

**What changed.** 2,300 words became 1,300, the longest paragraph from 120 to about 50. Every chapter and every title stays; what left is how a page is laid out, which the page shows, and the second and third way to the same thing. *This changes* «The other pages, kept of a piece with Today» (3), where only the chapters' making was new and the words stood.

**Kept on purpose**: that Tempo never writes the calendar, that a date it is not sure of is asked and never guessed, what the text of a message can and cannot reach, why a card says clock times, what wakes and what does not.

**Checked.** The module's tests, three lines of them following the new words; the page looked at in both themes and in both languages.

### Android's cloud copy, only encrypted (owner, 26 Dec 2026)

**The request.** The owner asked whether Saldo's place in Android's backup should be brought to the family, and to check each app's privacy text. The backup was here already, an allowlist of the settings file (§5).

**What was not true.** Settings said the copy is encrypted; Android encrypts it with the screen lock, and a phone without one could send it as it is. `disableIfNoEncryptionCapabilities` now has no cloud copy made there. Such a phone has no cloud copy of the settings: accepted, they are few and quick to set again. The phone-to-phone move is untouched.

**The texts** were read against the code and the manifest and stay as they are: that sentence is now true on every phone.

**Tests.** `BackupRulesTest`: the one file the rules name, and the encryption. **Not seen here**: a backup on a phone.

### 1.3.0, prepared (owner, 2 Jan 2027)

**Where it comes from.** The owner asked for a release of every app of the family changed since its last one, "anche la pubblicazione completa", and was shown the version before the work began. The check on the phone that was to come before this tag («the build after the new build environment») is closed on the owner's word of the same day.

**1.3.0, a minor version**: the + that opens the event's field and the doors to the month are new ways in; the rest is better or mended, and nothing is taken away. Against `v1.2.0` the permissions are the same. `tempo.versionName=1.3.0`; versionCode 10300, derived.

**The notes** are `[Unreleased]` as it was written, under two lines at its head as 1.2.0's. **The README**: Features «For 1.3», the month opened from a day's name, and the 1.3 in the Roadmap, with no phase of its own.

**A test that held only in 2026**, found by the pull request's first run: `FromTextActivityTest` wrote «12/12» with the phone's real clock and expected «Sat 12 Dec». Since 1 Jan 2027 the next 12 December is a Sunday, which the app says rightly. The test now looks for the date and not for its weekday, which `DateTimeTextTest` holds on dates of its own.

**Archive 06**, at the release as «How it is made» says: the log since 9 Dec 2026, this entry last. No phase closed in the period.
