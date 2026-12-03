package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.NumericDateOrder
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Every form of a date and of a time the reading knows (PLANNING.md §4.8), in Italian and in
 * English, each with the words its span covers. Read on Thursday 3 December 2026.
 */
class TextDatesTest {
    @Test
    fun `after a day, ore with a figure brings in the hour and counts no hours`() {
        val text = "riunione giovedì 10 ore 9-13"
        assertThat(dates(text)).containsExactly("giovedì 10=2026-12-10")
        assertThat(times(text)).containsExactly("9=09:00 - 13=13:00")
        // so many hours, still
        assertThat(dates("sabato 20 ore di lavoro")).containsExactly("sabato=2026-12-05")
    }

    // Dates in figures

    @Test
    fun `a date in figures, with and without its year`() {
        assertThat(dates("il 12/12 da noi")).containsExactly("12/12=2026-12-12")
        assertThat(dates("il 12/12/2026")).containsExactly("12/12/2026=2026-12-12")
        assertThat(dates("12-12-26")).containsExactly("12-12-26=2026-12-12")
        assertThat(dates("12.12.2026")).containsExactly("12.12.2026=2026-12-12")
        assertThat(dates("2026-12-12")).containsExactly("2026-12-12=2026-12-12")
    }

    @Test
    fun `two figures are a day and a month in the reader's order, the other reading kept`() {
        val dayFirst = find("3/4").dates.single()
        assertThat(dayFirst.date.value).isEqualTo(LocalDate.of(2027, 4, 3))
        assertThat(dayFirst.alternatives).containsExactly(LocalDate.of(2027, 3, 4))

        val monthFirst = find("3/4", order = NumericDateOrder.MONTH_DAY).dates.single()
        assertThat(monthFirst.date.value).isEqualTo(LocalDate.of(2027, 3, 4))
        assertThat(monthFirst.alternatives).containsExactly(LocalDate.of(2027, 4, 3))
    }

    @Test
    fun `a figure over twelve decides, whatever the order`() {
        for (order in NumericDateOrder.entries) {
            assertThat(find("13/4", order = order).dates.single().date.value).isEqualTo(LocalDate.of(2027, 4, 13))
            assertThat(find("13/4", order = order).dates.single().alternatives).isEmpty()
            assertThat(find("4/13", order = order).dates.single().date.value).isEqualTo(LocalDate.of(2027, 4, 13))
        }
        assertThat(find("12/12").dates.single().alternatives).isEmpty()
    }

    @Test
    fun `a date no calendar has is not a date`() {
        assertThat(dates("31/11")).isEmpty()
        assertThat(dates("31/11/2026")).isEmpty()
        assertThat(dates("14/14")).isEmpty()
        assertThat(dates("0/12")).isEmpty()
    }

    @Test
    fun `the 29th of February is a date in the years that have it`() {
        val in2027 = LocalDate.of(2027, 1, 10)
        val in2028 = LocalDate.of(2028, 1, 10)
        assertThat(dates("29/02", today = in2027)).isEmpty()
        assertThat(dates("29 febbraio", today = in2027)).isEmpty()
        assertThat(dates("29/02/2027", today = in2027)).isEmpty()
        assertThat(dates("29/02", today = in2028)).containsExactly("29/02=2028-02-29")
        assertThat(dates("29/02/2028", today = in2027)).containsExactly("29/02/2028=2028-02-29")
        // Past the February without one, the next that has it
        assertThat(dates("29 febbraio", today = LocalDate.of(2027, 6, 10))).containsExactly("29 febbraio=2028-02-29")
    }

    // The year of a date without one (rule 1)

    @Test
    fun `a date without a year is the next one`() {
        assertThat(dates("2 gennaio", today = LocalDate.of(2026, 12, 31))).containsExactly("2 gennaio=2027-01-02")
        assertThat(dates("15 marzo")).containsExactly("15 marzo=2027-03-15")
        assertThat(dates("3 dicembre")).containsExactly("3 dicembre=2026-12-03")
    }

    @Test
    fun `a date just gone stays where it was, up to thirty days behind`() {
        assertThat(dates("il 2/12")).containsExactly("2/12=2026-12-02")
        assertThat(dates("il 3/11")).containsExactly("3/11=2026-11-03")
        assertThat(dates("il 2/11")).containsExactly("2/11=2027-11-02")
        // Across the new year too
        assertThat(dates("31 dicembre", today = LocalDate.of(2027, 1, 2))).containsExactly("31 dicembre=2026-12-31")
    }

    @Test
    fun `a year given is kept`() {
        assertThat(dates("12/03/1985")).containsExactly("12/03/1985=1985-03-12")
        assertThat(dates("12 dicembre 2027")).containsExactly("12 dicembre 2027=2027-12-12")
        assertThat(dates("December 12, 2027")).containsExactly("December 12, 2027=2027-12-12")
    }

    // Dates in words

    @Test
    fun `a day and its month, in Italian`() {
        assertThat(dates("ci vediamo il 12 dicembre")).containsExactly("12 dicembre=2026-12-12")
        assertThat(dates("il 12 dic alle 10")).containsExactly("12 dic=2026-12-12")
        assertThat(dates("12 dic. 2026")).containsExactly("12 dic. 2026=2026-12-12")
        assertThat(dates("il 1° gennaio")).containsExactly("1° gennaio=2027-01-01")
        assertThat(dates("primo gennaio")).containsExactly("primo gennaio=2027-01-01")
        assertThat(dates("L’11 DICEMBRE")).containsExactly("11 DICEMBRE=2026-12-11")
    }

    @Test
    fun `a day and its month, in English`() {
        assertThat(dates("on December 12")).containsExactly("December 12=2026-12-12")
        assertThat(dates("Dec 12th")).containsExactly("Dec 12th=2026-12-12")
        assertThat(dates("Dec. 12")).containsExactly("Dec. 12=2026-12-12")
        assertThat(dates("12th December")).containsExactly("12th December=2026-12-12")
        assertThat(dates("the 12th of December")).containsExactly("12th of December=2026-12-12")
        assertThat(dates("12 Dec 2026")).containsExactly("12 Dec 2026=2026-12-12")
    }

    @Test
    fun `a span of days is read as its first`() {
        assertThat(dates("il corso è il 15-16 dicembre")).containsExactly("15-16 dicembre=2026-12-15")
        assertThat(dates("dal 15 al 18 dicembre")).containsExactly("15 al 18 dicembre=2026-12-15")
    }

    @Test
    fun `a day alone is the first such day from today`() {
        assertThat(dates("ci vediamo il 12 alle 10")).containsExactly("12=2026-12-12")
        assertThat(dates("ci vediamo il 12.")).containsExactly("12=2026-12-12")
        assertThat(dates("confermato per il 2, ore 9")).containsExactly("2=2027-01-02")
        assertThat(dates("rimandato all'8")).containsExactly("8=2026-12-08")
        assertThat(dates("il giorno 12 alle ore 9")).containsExactly("12=2026-12-12")
        assertThat(dates("see you on the 12th")).containsExactly("12th=2026-12-12")
        assertThat(dates("il 12 c'è la recita")).containsExactly("12=2026-12-12")
        assertThat(dates("Visita il 14 c.m. alle 9")).containsExactly("14=2026-12-14")
        assertThat(dates("Giorno: 12 Ora: 15")).containsExactly("12=2026-12-12")
        assertThat(dates("Giorno: 12 persone")).isEmpty()
    }

    @Test
    fun `a figure after il that counts something is no day`() {
        assertThat(dates("abito al 3 piano, il 3 piano")).isEmpty()
        assertThat(dates("il 12% dei casi")).isEmpty()
        assertThat(dates("il 5 per mille")).isEmpty()
        assertThat(dates("the 12 apostles")).isEmpty()
    }

    @Test
    fun `the days said from today`() {
        assertThat(dates("oggi")).containsExactly("oggi=2026-12-03")
        assertThat(dates("a domani")).containsExactly("domani=2026-12-04")
        assertThat(dates("dopodomani")).containsExactly("dopodomani=2026-12-05")
        assertThat(dates("dopo domani")).containsExactly("dopo domani=2026-12-05")
        assertThat(dates("stasera")).containsExactly("stasera=2026-12-03")
        assertThat(dates("stamattina")).containsExactly("stamattina=2026-12-03")
        assertThat(dates("today")).containsExactly("today=2026-12-03")
        assertThat(dates("see you tomorrow")).containsExactly("tomorrow=2026-12-04")
        assertThat(dates("tonight")).containsExactly("tonight=2026-12-03")
        assertThat(dates("this evening")).containsExactly("this evening=2026-12-03")
        assertThat(find("stasera").dates.single().daypart).isEqualTo(Daypart.EVENING)
    }

    @Test
    fun `so many days, weeks or months from today`() {
        assertThat(dates("tra 3 giorni")).containsExactly("tra 3 giorni=2026-12-06")
        assertThat(dates("fra 3 giorni")).containsExactly("fra 3 giorni=2026-12-06")
        assertThat(dates("tra una settimana")).containsExactly("tra una settimana=2026-12-10")
        assertThat(dates("tra un mese")).containsExactly("tra un mese=2027-01-03")
        assertThat(dates("in 3 days")).containsExactly("in 3 days=2026-12-06")
        assertThat(dates("in two weeks")).containsExactly("in two weeks=2026-12-17")
        assertThat(dates("tra 10 minuti")).isEmpty()
    }

    // Weekdays (rule 3)

    @Test
    fun `a weekday alone is the first one after today`() {
        assertThat(dates("ci vediamo lunedì")).containsExactly("lunedì=2026-12-07")
        assertThat(dates("lunedì prossimo")).containsExactly("lunedì prossimo=2026-12-07")
        assertThat(dates("on Monday")).containsExactly("Monday=2026-12-07")
        assertThat(dates("SABATO")).containsExactly("SABATO=2026-12-05")
        assertThat(find("lunedì").dates.single().alternatives).isEmpty()
    }

    @Test
    fun `today's weekday is next week's, and today an alternative`() {
        val thursday = find("giovedì").dates.single()
        assertThat(thursday.date.value).isEqualTo(LocalDate.of(2026, 12, 10))
        assertThat(thursday.alternatives).containsExactly(Today)
    }

    @Test
    fun `next Monday may be the Monday after`() {
        val monday = find("next Monday").dates.single()
        assertThat(monday.date.said("next Monday")).isEqualTo("next Monday=2026-12-07")
        assertThat(monday.alternatives).containsExactly(LocalDate.of(2026, 12, 14))
    }

    @Test
    fun `a weekday of every week, or one gone, is no date`() {
        assertThat(dates("ogni lunedì")).isEmpty()
        assertThat(dates("every Monday")).isEmpty()
        assertThat(dates("lunedì scorso")).isEmpty()
        assertThat(dates("last Monday")).isEmpty()
    }

    @Test
    fun `a short weekday is read only beside a date`() {
        assertThat(dates("gio 10/12")).containsExactly("gio 10/12=2026-12-10")
        assertThat(dates("Thu 10 Dec")).containsExactly("Thu 10 Dec=2026-12-10")
        assertThat(dates("ven. 11 dicembre")).containsExactly("ven. 11 dicembre=2026-12-11")
        assertThat(dates("the sun sat on the mar")).isEmpty()
    }

    @Test
    fun `a weekday with its date is one date`() {
        assertThat(dates("giovedì 10 dicembre")).containsExactly("giovedì 10 dicembre=2026-12-10")
        assertThat(dates("Mercoledì prossimo, 9 dicembre, h. 17:30"))
            .containsExactly("Mercoledì prossimo, 9 dicembre=2026-12-09")
        assertThat(dates("Thursday, December 10")).containsExactly("Thursday, December 10=2026-12-10")
        assertThat(dates("sabato 12 alle 10")).containsExactly("sabato 12=2026-12-12")
        assertThat(dates("il 12/12 (sabato)")).containsExactly("12/12 (sabato)=2026-12-12")
        assertThat(dates("12 dicembre, sabato")).containsExactly("12 dicembre, sabato=2026-12-12")
        assertThat(find("giovedì 10 dicembre").dates.single().said).isNull()
    }

    @Test
    fun `a weekday that is not the date's is told, the nearest date with it an alternative`() {
        val date = find("giovedì 12 dicembre").dates.single()
        assertThat(date.date.value).isEqualTo(LocalDate.of(2026, 12, 12))
        assertThat(date.said).isEqualTo(DayOfWeek.THURSDAY)
        assertThat(date.alternatives).containsExactly(LocalDate.of(2026, 12, 10))

        val bracket = find("il 12/12 (giovedì)").dates.single()
        assertThat(bracket.said).isEqualTo(DayOfWeek.THURSDAY)
    }

    @Test
    fun `a weekday says which reading two figures are`() {
        // 12 May 2027 is a Wednesday, 5 December 2026 a Saturday
        val date = find("Sat 12/5").dates.single()
        assertThat(date.date.value).isEqualTo(LocalDate.of(2026, 12, 5))
        assertThat(date.alternatives).isEmpty()
        assertThat(date.said).isNull()
        // 5 December 2026 again, read the reader's way: the weekday leaves no other reading
        assertThat(find("sabato 5/12").dates.single().alternatives).isEmpty()
        assertThat(find("5/12").dates.single().alternatives).containsExactly(LocalDate.of(2027, 5, 12))
        // A weekday that is neither reading's keeps both
        val neither = find("lunedì 5/12").dates.single()
        assertThat(neither.said).isEqualTo(DayOfWeek.MONDAY)
        assertThat(neither.alternatives).containsExactly(LocalDate.of(2027, 5, 12), LocalDate.of(2026, 12, 7)).inOrder()
    }

    @Test
    fun `a reading already past is not offered beside one to come`() {
        // 11 December, or 12 November: three weeks gone
        assertThat(find("11/12").dates.single().alternatives).isEmpty()
        assertThat(find("10/12/2026").dates.single().alternatives).isEmpty()
        // Both gone: the other reading is still the first alternative
        val gone = find("1/2/2026").dates.single()
        assertThat(gone.date.value).isEqualTo(LocalDate.of(2026, 2, 1))
        assertThat(gone.alternatives).containsExactly(LocalDate.of(2026, 1, 2))
    }

    @Test
    fun `mar is Tuesday beside a Tuesday, and March otherwise`() {
        assertThat(dates("mar 15/12")).containsExactly("mar 15/12=2026-12-15")
        assertThat(dates("Mar 12")).containsExactly("Mar 12=2027-03-12")
    }

    @Test
    fun `a weekday after a comma that is not the date's starts something else`() {
        assertThat(dates("il 12/12, lunedì chiuso")).containsExactly("12/12=2026-12-12", "lunedì=2026-12-07")
        assertThat(find("il 12/12, lunedì chiuso").dates.first().said).isNull()
    }

    @Test
    fun `the days and hours a desk is open are neither a date nor a time`() {
        for (text in listOf(
            "dal lunedì al venerdì dalle 9 alle 13",
            "lun-ven 9-18",
            "lun-ven 9.00-13.00 e 14.00-18.00",
            "Monday to Friday from 9am to 5pm",
            "dal lunedì al venerdì dalle 9 alle 13 e dalle 14 alle 18",
        )) {
            assertThat(dates(text)).isEmpty()
            assertThat(times(text)).isEmpty()
        }
    }

    // Times

    @Test
    fun `a time in figures`() {
        assertThat(times("10:30")).containsExactly("10:30=10:30")
        assertThat(times("alle 10.30")).containsExactly("10.30=10:30")
        assertThat(times("ore 10,30")).containsExactly("10,30=10:30")
        assertThat(times("10:30:00")).containsExactly("10:30:00=10:30")
        assertThat(times("vediamoci 9.30")).containsExactly("9.30=09:30")
        assertThat(times("ISO 2026-12-12T08:15")).containsExactly("08:15=08:15")
    }

    @Test
    fun `an hour brought in by its words, in Italian`() {
        assertThat(times("ore 9")).containsExactly("9=09:00")
        assertThat(times("alle 9")).containsExactly("9=09:00")
        assertThat(times("alle ore 9")).containsExactly("9=09:00")
        assertThat(times("h 10")).containsExactly("10=10:00")
        assertThat(times("verso le 11")).containsExactly("11=11:00")
        assertThat(times("verso l'una")).containsExactly("una=13:00")
        assertThat(times("per l'8 dicembre")).isEmpty()
        assertThat(times("alle otto")).containsExactly("otto=08:00")
        assertThat(times("all'una")).containsExactly("una=13:00")
        assertThat(times("a mezzogiorno")).containsExactly("mezzogiorno=12:00")
        assertThat(times("mezzogiorno e mezzo")).containsExactly("mezzogiorno e mezzo=12:30")
        assertThat(times("a mezzanotte")).containsExactly("mezzanotte=00:00")
    }

    @Test
    fun `the minutes said after an hour`() {
        assertThat(times("alle 9 e mezza")).containsExactly("9 e mezza=09:30")
        assertThat(times("alle 9 e un quarto")).containsExactly("9 e un quarto=09:15")
        assertThat(times("alle 9 e tre quarti")).containsExactly("9 e tre quarti=09:45")
        assertThat(times("alle 10 meno un quarto")).containsExactly("10 meno un quarto=09:45")
        assertThat(times("alle 10 meno dieci")).containsExactly("10 meno dieci=09:50")
        assertThat(times("alle 9 e 30")).containsExactly("9 e 30=09:30")
    }

    @Test
    fun `an hour in English`() {
        assertThat(times("3pm")).containsExactly("3pm=15:00")
        assertThat(times("3:30 pm")).containsExactly("3:30 pm=15:30")
        assertThat(times("10 a.m.")).containsExactly("10 a.m.=10:00")
        assertThat(times("12am")).containsExactly("12am=00:00")
        assertThat(times("at 3")).containsExactly("3=15:00")
        assertThat(times("at around 9")).containsExactly("9=09:00")
        assertThat(times("at noon")).containsExactly("noon=12:00")
        assertThat(times("midnight")).containsExactly("midnight=00:00")
        assertThat(times("3 o'clock")).containsExactly("3 o'clock=15:00")
        assertThat(times("half past 3")).containsExactly("half past 3=15:30")
        assertThat(times("a quarter to 4")).containsExactly("a quarter to 4=15:45")
        assertThat(times("at 9 in the evening")).containsExactly("9 in the evening=21:00")
    }

    @Test
    fun `an hour from one to six is the afternoon's`() {
        assertThat(times("alle 3")).containsExactly("3=15:00")
        assertThat(times("alle 1")).containsExactly("1=13:00")
        assertThat(times("alle 6")).containsExactly("6=18:00")
        assertThat(times("alle 3 e mezza")).containsExactly("3 e mezza=15:30")
        assertThat(times("alle 7")).containsExactly("7=07:00")
        assertThat(times("alle 12")).containsExactly("12=12:00")
        assertThat(times("alle 15")).containsExactly("15=15:00")
    }

    @Test
    fun `with its minutes in figures too`() {
        assertThat(times("ci vediamo alle 4.30")).containsExactly("4.30=16:30")
        assertThat(times("alle 3:30")).containsExactly("3:30=15:30")
        assertThat(times("at 3:30")).containsExactly("3:30=15:30")
        assertThat(times("1:15")).containsExactly("1:15=13:15")
        assertThat(times("ore 6,45")).containsExactly("6,45=18:45")
        assertThat(times("alle 7.30")).containsExactly("7.30=07:30")
        assertThat(times("dalle 2.30 alle 4.30")).containsExactly("2.30=14:30 - 4.30=16:30")
        assertThat(times("10:30-1:30")).containsExactly("10:30=10:30 - 1:30=13:30")
    }

    @Test
    fun `an hour with a zero before it, or with its half of the day, is as written`() {
        assertThat(times("alle 03")).containsExactly("03=03:00")
        assertThat(times("alle 03:00")).containsExactly("03:00=03:00")
        assertThat(times("alle 04:30")).containsExactly("04:30=04:30")
        assertThat(times("alle 4.30 del mattino")).containsExactly("4.30 del mattino=04:30")
        assertThat(times("4:30 am")).containsExactly("4:30 am=04:30")
        assertThat(times("alle 3 del mattino")).containsExactly("3 del mattino=03:00")
        assertThat(times("alle 2 di notte")).containsExactly("2 di notte=02:00")
        assertThat(times("3am")).containsExactly("3am=03:00")
    }

    @Test
    fun `the half of the day said after an hour`() {
        assertThat(times("alle 3 del pomeriggio")).containsExactly("3 del pomeriggio=15:00")
        assertThat(times("alle 9 di sera")).containsExactly("9 di sera=21:00")
        assertThat(times("alle 11 di sera")).containsExactly("11 di sera=23:00")
        assertThat(times("alle 9 di mattina")).containsExactly("9 di mattina=09:00")
        assertThat(times("9 di sera")).containsExactly("9 di sera=21:00")
    }

    @Test
    fun `the part of the day said before an hour is its own`() {
        assertThat(times("stasera alle 8")).containsExactly("8=20:00")
        assertThat(times("stasera alle 8.30")).containsExactly("8.30=20:30")
        assertThat(times("domani sera alle 9")).containsExactly("9=21:00")
        assertThat(times("domani mattina alle 6")).containsExactly("6=06:00")
        assertThat(times("sabato pomeriggio alle 4")).containsExactly("4=16:00")
        assertThat(times("tonight at 8")).containsExactly("8=20:00")
        assertThat(times("this evening at 7")).containsExactly("7=19:00")
    }

    @Test
    fun `a range of hours`() {
        assertThat(times("dalle 15 alle 16")).containsExactly("15=15:00 - 16=16:00")
        assertThat(times("dalle ore 15 alle ore 16")).containsExactly("15=15:00 - 16=16:00")
        assertThat(times("dalle h 15 alle h. 16")).containsExactly("15=15:00 - 16=16:00")
        assertThat(times("ore 15-16")).containsExactly("15=15:00 - 16=16:00")
        assertThat(times("il 12/12 15-16")).containsExactly("15=15:00 - 16=16:00")
        assertThat(times("tra le 9 e le 13")).containsExactly("9=09:00 - 13=13:00")
        assertThat(times("dalle 9.30 alle 11")).containsExactly("9.30=09:30 - 11=11:00")
        assertThat(times("10:30-11:30")).containsExactly("10:30=10:30 - 11:30=11:30")
        assertThat(times("10:30 - 11:30")).containsExactly("10:30=10:30 - 11:30=11:30")
        assertThat(times("alle 15 fino alle 16")).containsExactly("15=15:00 - 16=16:00")
        assertThat(times("from 3 to 4pm")).containsExactly("3=15:00 - 4pm=16:00")
        assertThat(times("3-4pm")).containsExactly("3=15:00 - 4pm=16:00")
        assertThat(times("3 to 4pm")).containsExactly("3=15:00 - 4pm=16:00")
        assertThat(times("between 9 and 11")).containsExactly("9=09:00 - 11=11:00")
    }

    @Test
    fun `a range's end is the first such hour after its start`() {
        assertThat(times("dalle 9 alle 5")).containsExactly("9=09:00 - 5=17:00")
        assertThat(times("dalle 3 alle 4")).containsExactly("3=15:00 - 4=16:00")
        assertThat(times("dalle 3 alle 4:30")).containsExactly("3=15:00 - 4:30=16:30")
        assertThat(times("dalle 22 alle 2")).containsExactly("22=22:00 - 2=02:00")
        assertThat(times("11-1pm")).containsExactly("11=11:00 - 1pm=13:00")
        assertThat(times("10am-2pm")).containsExactly("10am=10:00 - 2pm=14:00")
    }

    @Test
    fun `figures that are as easily something else need a word that says they are hours`() {
        assertThat(times("3-4 persone")).isEmpty()
        assertThat(times("pagine 15-16")).isEmpty()
        assertThat(times("costa 12,50")).isEmpty()
        assertThat(times("versione 10.42")).isEmpty()
        assertThat(times("il 12/12 10.42")).containsExactly("10.42=10:42")
        assertThat(times("orario 9-12")).containsExactly("9=09:00 - 12=12:00")
        assertThat(times("ore 9 - 12 dicembre")).containsExactly("9=09:00")
        assertThat(dates("ore 9 - 12 dicembre")).containsExactly("12 dicembre=2026-12-12")
    }

    @Test
    fun `two figures with a dot are a date after il and a time otherwise`() {
        assertThat(dates("il 12.12 da noi")).containsExactly("12.12=2026-12-12")
        assertThat(times("il 12.12 da noi")).isEmpty()
        assertThat(times("alle 12.15")).containsExactly("12.15=12:15")
        assertThat(dates("alle 12.15")).isEmpty()
    }

    @Test
    fun `a figure after at that is a street's or counts something is no hour`() {
        assertThat(times("at 3 Main Street")).isEmpty()
        assertThat(times("at 12th Street")).isEmpty()
        assertThat(times("at 3 times the price")).isEmpty()
        assertThat(times("at 3 on Monday")).containsExactly("3=15:00")
        assertThat(times("at 3 Tomorrow")).containsExactly("3=15:00")
    }

    // Lengths and vague words

    @Test
    fun `a length needs its word`() {
        assertThat(lengths("durata 30 minuti")).containsExactly("30 minuti=PT30M")
        assertThat(lengths("Durata: 30 min")).containsExactly("30 min=PT30M")
        assertThat(lengths("per un'ora")).containsExactly("un'ora=PT1H")
        assertThat(lengths("per mezz'ora")).containsExactly("mezz'ora=PT30M")
        assertThat(lengths("dura circa 2 ore")).containsExactly("2 ore=PT2H")
        assertThat(lengths("durata un'ora e mezza")).containsExactly("un'ora e mezza=PT1H30M")
        assertThat(lengths("for 45 minutes")).containsExactly("45 minutes=PT45M")
        assertThat(lengths("lasting 1 hour")).containsExactly("1 hour=PT1H")
        assertThat(lengths("for an hour and a half")).containsExactly("an hour and a half=PT1H30M")
        assertThat(lengths("durata 1 ora e 15 minuti")).containsExactly("1 ora e 15 minuti=PT1H15M")
    }

    @Test
    fun `how early to arrive is neither a length nor a time`() {
        for (text in listOf(
            "presentarsi con 20 minuti di anticipo",
            "15 minuti prima",
            "arrive 10 minutes early",
            "disdire 48h before",
            "entro 72 ore",
            "per 15 minuti prima",
        )) {
            assertThat(lengths(text)).isEmpty()
            assertThat(times(text)).isEmpty()
            assertThat(dates(text)).isEmpty()
        }
    }

    @Test
    fun `a part of the day is found as it is said, never as an hour`() {
        assertThat(vague("nel pomeriggio")).containsExactly("pomeriggio")
        assertThat(vague("domani mattina")).containsExactly("mattina")
        assertThat(vague("in mattinata")).containsExactly("mattinata")
        assertThat(vague("consegna in giornata")).containsExactly("in giornata")
        assertThat(vague("in the afternoon")).containsExactly("afternoon")
        assertThat(times("nel pomeriggio")).isEmpty()
        assertThat(vague("Buon pomeriggio, buona serata e good evening")).isEmpty()
    }

    // What is neither (rule 10)

    @Test
    fun `the number of something is not a date`() {
        for (text in listOf(
            "prenotazione n. 12/12",
            "pratica n° 12/2026",
            "prot. 12.12.2026",
            "nr 12/12",
            "numero 12/12",
            "codice prenotazione 12/12/2026",
            "booking code 10/12",
            "#12/12",
            "ref 2026-12-12",
        )) {
            assertThat(dates(text)).isEmpty()
        }
    }

    @Test
    fun `a phone number is read whole, and holds no date or time`() {
        for (text in listOf(
            "800.123.123",
            "02-1234567",
            "02/12345678",
            "+39 333 123 4567",
            "333 123 4567",
            "347 12 12 2026",
            "chiama lo 0212345678",
            "(555) 123-4567",
            "020 7946 0958",
        )) {
            assertThat(dates(text)).isEmpty()
            assertThat(times(text)).isEmpty()
        }
    }

    @Test
    fun `a date beside a phone number keeps its figures`() {
        assertThat(dates("aula 12 12/12/2026")).containsExactly("12/12/2026=2026-12-12")
        assertThat(dates("il 12/12/2026 3331234567")).containsExactly("12/12/2026=2026-12-12")
        assertThat(times("3331234567 10:30")).containsExactly("10:30=10:30")
    }

    @Test
    fun `an amount is not a time`() {
        for (text in listOf("12,50 €", "€ 12", "\$12.50", "12 euro", "45,90 EUR", "1.234,56 EUR", "ore 12 euro")) {
            assertThat(times(text)).isEmpty()
            assertThat(dates(text)).isEmpty()
        }
    }

    @Test
    fun `figures that only look like an hour`() {
        assertThat(times("1030")).isEmpty()
        assertThat(times("alle 1030")).isEmpty()
        assertThat(times("48h")).isEmpty()
        assertThat(times("72 ore")).isEmpty()
        assertThat(times("ore 48")).isEmpty()
        assertThat(times("ore 25:00")).isEmpty()
        assertThat(times("10:75")).isEmpty()
    }

    @Test
    fun `a street's name is not a date`() {
        assertThat(dates("via XX Settembre 20")).isEmpty()
        assertThat(dates("piazza 4 Novembre")).isEmpty()
        assertThat(dates("in Viale 25 Aprile 3, il 12 dicembre")).containsExactly("12 dicembre=2026-12-12")
    }

    @Test
    fun `a link and an email address are set aside`() {
        assertThat(dates("https://example.com/2027/04/19/visita")).isEmpty()
        assertThat(dates("vedi www.example.com/12/12/2026")).isEmpty()
        assertThat(dates("example.org/a_b/2027/04/19")).isEmpty()
        assertThat(dates("scrivi a mario.12.12@example.com")).isEmpty()
        assertThat(dates("https://example.com/2027/04/19/ il 12/12")).containsExactly("12/12=2026-12-12")
    }

    // Labels (rule 13)

    @Test
    fun `a date label and a time label rank what follows them`() {
        val found = find("📅 12/12/2026 ⏰ 10:30")
        assertThat(found.dates.single().labelled).isTrue()
        assertThat(found.times.single().labelled).isTrue()
        assertThat(found.dates.single().time).isSameInstanceAs(found.times.single())

        val words = find("Data: 12/12/2026\nOra: 10:30")
        assertThat(words.dates.single().labelled).isTrue()
        assertThat(words.times.single().labelled).isTrue()
        assertThat(find("ci vediamo il 12/12 alle 10:30").dates.single().labelled).isFalse()
    }

    @Test
    fun `a label may be two or three words`() {
        assertThat(find("Data e ora: 12/12/2026 10:30").dates.single().labelled).isTrue()
        assertThat(find("Date and time: 12 December, 10:30").dates.single().labelled).isTrue()
        assertThat(find("Alle ore: 10:30").times.single().labelled).isTrue()
        assertThat(dates("Numero verde: 12.12.2026")).isEmpty()
    }

    @Test
    fun `a label speaks to the end of its line, or for the next line when alone on its own`() {
        val found = find("📅 12/12/2026\nPer disdire entro il 10/12")
        assertThat(found.dates.map { it.labelled }).containsExactly(true, false).inOrder()
        assertThat(find("Quando:\ngiovedì 10 dicembre").dates.single().labelled).isTrue()
    }

    @Test
    fun `a label never makes a value`() {
        assertThat(dates("📅 ci sentiamo")).isEmpty()
        assertThat(times("⏰ sveglia!")).isEmpty()
        assertThat(times("Ora: non lo so")).isEmpty()
        // A clock face is a label, not the hour it draws
        assertThat(times("🕐 10:30")).containsExactly("10:30=10:30")
        assertThat(times("🕐 riunione")).isEmpty()
    }

    @Test
    fun `an hour alone after a time label is an hour`() {
        assertThat(times("⏰ 10")).containsExactly("10=10:00")
        assertThat(times("Orario: 9")).containsExactly("9=09:00")
        assertThat(times("Time: 9am - 1pm")).containsExactly("9am=09:00 - 1pm=13:00")
    }

    @Test
    fun `a not-a-date label silences its line`() {
        for (text in listOf(
            "📞 800.123.123 - 12/12 ore 10",
            "Tel: 12/12/2026",
            "Tel. 12/12/2026",
            "Telefono 10:30",
            "Codice: 12/12/26",
            "Importo: 12,30",
            "💶 12/12",
            "Numero verde 10.30",
            "- Cell 12/12",
        )) {
            assertThat(dates(text)).isEmpty()
            assertThat(times(text)).isEmpty()
        }
    }

    @Test
    fun `a silenced line ends at the next label, at the line's end and at its sentence's`() {
        assertThat(dates("Tel: 02 1234567 Data: 12/12/2026")).containsExactly("12/12/2026=2026-12-12")
        assertThat(dates("📞 02 1234567\nil 12/12")).containsExactly("12/12=2026-12-12")
        assertThat(dates("Tel: 02 1234567. Vi aspettiamo il 12/12")).containsExactly("12/12=2026-12-12")
    }

    @Test
    fun `inside a sentence a label's word is a word`() {
        assertThat(dates("chiami il numero verde 800 123 123 entro il 10/12")).containsExactly("10/12=2026-12-10")
        assertThat(dates("per ora va bene il 12/12")).containsExactly("12/12=2026-12-12")
    }

    @Test
    fun `an emoji that labels nothing changes nothing`() {
        val plain = find("ci vediamo sabato alle 21!")
        val decorated = find("🎉 ci vediamo sabato 🥳 alle 21! 🍷")
        assertThat(decorated.dates.map { it.date.value }).isEqualTo(plain.dates.map { it.date.value })
        assertThat(decorated.times.map { it.start.value }).isEqualTo(plain.times.map { it.start.value })
        assertThat(decorated.dates.single().labelled).isFalse()
        assertThat(dates("🎉 ci vediamo sabato 🥳 alle 21! 🍷")).containsExactly("sabato=2026-12-05")
    }

    // Deadlines and pairs (rule 4)

    @Test
    fun `a date after a deadline's words is marked`() {
        assertThat(find("disdire entro il 10/12").dates.single().deadline).isTrue()
        assertThat(find("disdetta entro e non oltre il 10/12").dates.single().deadline).isTrue()
        assertThat(find("scadenza: 10/12").dates.single().deadline).isTrue()
        assertThat(find("cancel by Dec 10").dates.single().deadline).isTrue()
        assertThat(find("reply before 10 December").dates.single().deadline).isTrue()
        assertThat(find("ci vediamo il 10/12").dates.single().deadline).isFalse()
        assertThat(find("Disdire prima. Ci vediamo il 10/12").dates.single().deadline).isFalse()
        assertThat(find("hosted by the school choir on 10 December").dates.single().deadline).isFalse()
    }

    @Test
    fun `a date and the time beside it are a pair`() {
        for (text in listOf(
            "12/12/2026 alle ore 10:30",
            "il 12 dicembre, ore 10:30",
            "12/12 10:30",
            "sabato 12 dicembre (h 10:30)",
            "domani sera alle 10:30",
            "alle 10:30 del 12/12",
            "at 10:30 on 12 December",
            "il 12/12 dalle 10:30 alle 11",
            "il 12 dicembre, h. 10:30",
            "12/15 @ 10:30",
        )) {
            val found = find(text)
            assertThat(found.dates.single().time).isSameInstanceAs(found.times.single())
            assertThat(found.times.single().date).isSameInstanceAs(found.dates.single())
        }
        assertThat(find("Il 12/12 c'è la festa. Io arrivo alle 10:30").dates.single().time).isNull()
    }

    private fun lengths(text: String): List<String> = find(text).lengths.map { it.length.said(text) }

    private fun vague(text: String): List<String> = find(text).vague.map { it.span.of(text) }
}
