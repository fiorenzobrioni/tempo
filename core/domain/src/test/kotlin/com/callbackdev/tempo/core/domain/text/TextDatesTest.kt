package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.NumericDateOrder
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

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

    // What only looks like a date, a time or the end of a range

    @Test
    fun `two figures with a dot after a weekday are its hour`() {
        val cases = listOf(
            Triple("ci vediamo giovedì 10.30", "giovedì=2026-12-10", "10.30=10:30"),
            Triple("giovedì 9.30", "giovedì=2026-12-10", "9.30=09:30"),
            Triple("sabato 9.15", "sabato=2026-12-05", "9.15=09:15"),
            Triple("lunedì 10.05", "lunedì=2026-12-07", "10.05=10:05"),
            Triple("Thu 10.30", "Thu=2026-12-10", "10.30=10:30"),
            Triple("gio. 10:30", "gio.=2026-12-10", "10:30=10:30"),
            Triple("sabato, 20.30", "sabato=2026-12-05", "20.30=20:30"),
        )
        for ((text, date, time) in cases) {
            val found = find(text)
            assertThat(dates(text)).containsExactly(date)
            assertThat(times(text)).containsExactly(time)
            assertThat(found.dates.single().said).isNull()
            assertThat(found.dates.single().time).isSameInstanceAs(found.times.single())
        }
    }

    @Test
    fun `after a weekday they stay a date when they are that very day, and near, or come after il`() {
        // Saturday 12 December; 12:12 is no hour anybody gives
        assertThat(dates("sabato 12.12")).containsExactly("sabato 12.12=2026-12-12")
        assertThat(times("sabato 12.12")).isEmpty()
        assertThat(dates("venerdì 11.12 alle 9")).containsExactly("venerdì 11.12=2026-12-11")
        // Saturday 8 May 2027, read three weeks before it: the day, though 8.05 could be an hour
        val april = LocalDate.of(2027, 4, 20)
        assertThat(dates("sabato 8.05", today = april)).containsExactly("sabato 8.05=2027-05-08")
        assertThat(find("sabato 8.05", today = april).times).isEmpty()
        // read in December it is five months away: the hour
        assertThat(times("sabato 8.05")).containsExactly("8.05=08:05")
        assertThat(dates("sabato il 10.05")).containsExactly("sabato il 10.05=2027-05-10")
        assertThat(times("sabato il 10.05")).isEmpty()
    }

    @Test
    fun `two figures with a slash that count something, or say always, are no date`() {
        for (text in listOf(
            "Assistenza clienti 24/7",
            "aperti 7/7",
            "arrivo tra 10/15 minuti",
            "tavolo per 3/4 persone",
            "tra 2/3 giorni",
            "ready in 2/3 days",
            "pedalata di 10/12 km",
            "(1/2) Gentile cliente, la aspettiamo",
            "a presto\n[2/2] e grazie",
            "passo verso le 5/6",
            "ci vediamo alle 5/6",
            "ore 10/11",
        )) {
            assertThat(dates(text)).isEmpty()
            assertThat(times(text)).isEmpty()
        }
    }

    @Test
    fun `where a date is said, the same figures are one`() {
        assertThat(dates("chiuso il 24/7")).containsExactly("24/7=2027-07-24")
        assertThat(dates("sabato 24/7")).containsExactly("sabato 24/7=2027-07-24")
        assertThat(dates("Data: 7/7")).containsExactly("7/7=2027-07-07")
        assertThat(dates("il 25/12 giorno di festa")).containsExactly("25/12=2026-12-25")
        assertThat(dates("12/12 ore 10")).containsExactly("12/12=2026-12-12")
        assertThat(dates("12/12 h. 10")).containsExactly("12/12=2026-12-12")
        assertThat(dates("la visita (12/12) è confermata")).containsExactly("12/12=2026-12-12")
        assertThat(dates("alle 10 del 5/6")).containsExactly("5/6=2027-06-05")
    }

    @Test
    fun `round the clock is no midnight`() {
        for (text in listOf("Assistenza H24", "reperibile h 24", "aperto 24h", "24 ore su 24")) {
            assertThat(times(text)).isEmpty()
        }
        assertThat(times("ore 24")).containsExactly("24=00:00")
        assertThat(times("alle 24")).containsExactly("24=00:00")
    }

    @Test
    fun `a range's end is not taken on trust`() {
        assertThat(times("sabato 12/12 ore 20:00 - 4 persone")).containsExactly("20:00=20:00")
        assertThat(times("ore 20:30 - 2 adulti")).containsExactly("20:30=20:30")
        assertThat(times("visita alle 10:30 - 15 minuti prima presentarsi")).containsExactly("10:30=10:30")
        assertThat(times("alle 10:30 - sei pregato di arrivare prima")).containsExactly("10:30=10:30")
        assertThat(times("alle 10:30 - una conferma arriverà")).containsExactly("10:30=10:30")
        assertThat(times("from 10:30 until due course")).containsExactly("10:30=10:30")
        assertThat(times("ore 10 - 02 1234567")).containsExactly("10=10:00")
        assertThat(times("delivery takes between 3 and 5 days")).isEmpty()
        assertThat(times("from 3 to 5 days")).isEmpty()
    }

    @Test
    fun `an end that is one still is`() {
        assertThat(times("10:30 - noon")).containsExactly("10:30=10:30 - noon=12:00")
        assertThat(times("dalle nove alle undici")).containsExactly("nove=09:00 - undici=11:00")
        assertThat(times("tra le due e le tre")).containsExactly("due=14:00 - tre=15:00")
        assertThat(times("ore 9 - 12 presso lo studio")).containsExactly("9=09:00 - 12=12:00")
        assertThat(times("3-4pm 12/12")).containsExactly("3=15:00 - 4pm=16:00")
    }

    @Test
    fun `a figure that counts something is no hour`() {
        for (text in listOf(
            "⏰ 15 minuti prima",
            "Time: 2 hours",
            "valido per le due settimane",
            "grazie alle 3 colleghe",
            "insieme alle 2 figlie",
            "un tavolo alle 4 persone",
        )) {
            assertThat(times(text)).isEmpty()
        }
        assertThat(times("alle 9 e 15 minuti")).containsExactly("9 e 15=09:15")
        assertThat(times("fino alle 18")).containsExactly("18=18:00")
    }

    @Test
    fun `a price written with no sign of its money is no hour`() {
        for (text in listOf("Ticket 20.00", "costo: 15.50", "Totale 12.30", "al prezzo di 9.50", "total: 10.30")) {
            assertThat(times(text)).isEmpty()
        }
        assertThat(times("Ticket: ritiro alle 20.00")).containsExactly("20.00=20:00")
        assertThat(times("costo 20 euro, ore 15.30")).containsExactly("15.30=15:30")
    }

    @Test
    fun `a date and its time joined in one run are read each`() {
        for (text in listOf(
            "Appuntamento 12/12/2026-10:30",
            "12/12/2026,10:30",
            "12.12.2026-10.30",
            "il 12/12-10:30",
        )) {
            val found = find(text)
            assertThat(found.dates.single().date.value).isEqualTo(LocalDate.of(2026, 12, 12))
            assertThat(found.times.single().start.value).isEqualTo(LocalTime.of(10, 30))
            assertThat(found.dates.single().time).isSameInstanceAs(found.times.single())
        }
        assertThat(dates("Appuntamento 12/12/2026-10:30")).containsExactly("12/12/2026=2026-12-12")
        assertThat(times("Appuntamento 12/12/2026-10:30")).containsExactly("10:30=10:30")
        // a run that is no date and its hour is still read whole or not at all
        assertThat(dates("800.123.123-10")).isEmpty()
        assertThat(dates("12/12/2026-10")).isEmpty()
        assertThat(dates("1.234,56")).isEmpty()
    }

    @Test
    fun `sett after tra is weeks, and giù is no June`() {
        assertThat(dates("ci vediamo tra 2 sett")).containsExactly("tra 2 sett=2026-12-17")
        assertThat(dates("il 2 sett")).containsExactly("2 sett=2027-09-02")
        assertThat(dates("scendo giù 5 minuti")).isEmpty()
        assertThat(dates("scendo giu 5 minuti")).isEmpty()
        assertThat(dates("ne butto 5 giù")).isEmpty()
        assertThat(dates("il 5 giu")).containsExactly("5 giu=2027-06-05")
        assertThat(dates("giu 5")).containsExactly("giu 5=2027-06-05")
    }

    @Test
    fun `a word that starts a sentence is no label`() {
        val interview = "Phone interview with Acme on Thursday at 2pm"
        assertThat(dates(interview)).containsExactly("Thursday=2026-12-10")
        assertThat(times(interview)).containsExactly("2pm=14:00")
        val review = "Code review domani alle 15"
        assertThat(dates(review)).containsExactly("domani=2026-12-04")
        assertThat(times(review)).containsExactly("15=15:00")
        val demo = "Mobile app demo Friday at 10"
        assertThat(dates(demo)).containsExactly("Friday=2026-12-04")
        assertThat(times(demo)).containsExactly("10=10:00")
        val booking = "Codice prenotazione 4512, visita il 12/12/2026 alle 10:30"
        assertThat(dates(booking)).containsExactly("12/12/2026=2026-12-12")
        assertThat(times(booking)).containsExactly("10:30=10:30")
    }

    @Test
    fun `a label that is a word alone silences its figures and nothing after them`() {
        val text = "Tel 02 1234567 il 12/12 alle 10"
        assertThat(dates(text)).containsExactly("12/12=2026-12-12")
        assertThat(times(text)).containsExactly("10=10:00")
        assertThat(dates("Cell +39 333 12 12 2026 entro il 10/12")).containsExactly("10/12=2026-12-10")
        // with its full stop or its colon it speaks for its line, as ever
        assertThat(dates("Tel. 02 1234567 il 12/12 alle 10")).isEmpty()
        assertThat(dates("Tel: 02 1234567 il 12/12 alle 10")).isEmpty()
    }

    @Test
    fun `the part of the day said after a range's end speaks for its start`() {
        assertThat(times("dalle 8 alle 10 di sera")).containsExactly("8=20:00 - 10 di sera=22:00")
        assertThat(times("from 8 to 10 in the evening")).containsExactly("8=20:00 - 10 in the evening=22:00")
        assertThat(times("dalle 6 alle 7 di mattina")).containsExactly("6=06:00 - 7 di mattina=07:00")
        assertThat(times("dalle 3 alle 5 del pomeriggio")).containsExactly("3=15:00 - 5 del pomeriggio=17:00")
        // a start that part of the day would put after the end is as written
        assertThat(times("dalle 10 alle 2 del pomeriggio")).containsExactly("10=10:00 - 2 del pomeriggio=14:00")
        // and a night's range may cross midnight
        assertThat(times("dalle 11 alle 1 di notte")).containsExactly("11=23:00 - 1 di notte=01:00")
        assertThat(times("dalle 10 alle 12 di notte")).containsExactly("10=22:00 - 12 di notte=00:00")
        // a start that says its own half is not moved
        assertThat(times("dalle 08:00 alle 10 di sera")).containsExactly("08:00=08:00 - 10 di sera=22:00")
    }

    @Test
    fun `a day with the part of it said after is a day, and no hour`() {
        for (text in listOf("ci vediamo il 12 di mattina", "il 12 di pomeriggio", "il 12 nel pomeriggio")) {
            assertThat(dates(text)).containsExactly("12=2026-12-12")
            assertThat(times(text)).isEmpty()
            assertThat(find(text).vague).hasSize(1)
        }
        assertThat(dates("the 12th in the morning")).containsExactly("12th=2026-12-12")
        assertThat(times("the 12th in the morning")).isEmpty()
        assertThat(vague("ci vediamo il 12 di mattina")).containsExactly("mattina")
    }

    @Test
    fun `twelve at night is midnight`() {
        assertThat(times("alle 12 di notte")).containsExactly("12 di notte=00:00")
        assertThat(times("at 12 at night")).containsExactly("12 at night=00:00")
        assertThat(times("alle 11 di notte")).containsExactly("11 di notte=23:00")
    }

    @Test
    fun `the first of a month has its year too`() {
        assertThat(dates("primo dicembre 2027")).containsExactly("primo dicembre 2027=2027-12-01")
        assertThat(dates("dal primo dicembre 2027")).containsExactly("primo dicembre 2027=2027-12-01")
        assertThat(dates("primo marzo 2028")).containsExactly("primo marzo 2028=2028-03-01")
        assertThat(dates("primo dic. 2027")).containsExactly("primo dic. 2027=2027-12-01")
    }

    @Test
    fun `a course is no street`() {
        val start = "Inizio corso 15 gennaio ore 18:30"
        assertThat(dates(start)).containsExactly("15 gennaio=2027-01-15")
        assertThat(times(start)).containsExactly("18:30=18:30")
        assertThat(dates("lezione del corso giovedì 10 dicembre")).containsExactly("giovedì 10 dicembre=2026-12-10")
        assertThat(dates("prossimo corso 12/12")).containsExactly("12/12=2026-12-12")
        // the street it is named after: with its capitals, or where "in" brings in a place
        assertThat(dates("Corso 22 Marzo 15")).isEmpty()
        assertThat(dates("corso 22 Marzo")).isEmpty()
        assertThat(dates("ci vediamo in corso 22 marzo")).isEmpty()
    }

    @Test
    fun `the quarter is taken off the hour said`() {
        assertThat(times("alle 7 meno un quarto")).containsExactly("7 meno un quarto=06:45")
        assertThat(times("quarter to 7")).containsExactly("quarter to 7=06:45")
        assertThat(times("alle 1 meno un quarto")).containsExactly("1 meno un quarto=12:45")
        assertThat(times("a quarter to 1")).containsExactly("a quarter to 1=12:45")
        assertThat(times("alle 3 meno un quarto")).containsExactly("3 meno un quarto=14:45")
        assertThat(times("all'una meno un quarto")).containsExactly("una meno un quarto=12:45")
        assertThat(times("alle 7 meno dieci")).containsExactly("7 meno dieci=06:50")
        assertThat(times("a quarter to 1pm")).containsExactly("a quarter to 1pm=12:45")
    }

    @Test
    fun `an address is set aside with what is written against it left out`() {
        assertThat(times("scrivi a mario.10.30@example.com, grazie")).isEmpty()
        val text = "Scrivi a <info@example.com>, (a@b.it) o \"c@d.org\". Vedi (https://example.com/a) e example.org/b."
        assertThat(asides(text))
            .containsExactly("info@example.com", "a@b.it", "c@d.org", "https://example.com/a", "example.org/b")
            .inOrder()
        assertThat(asides("email:mario@example.com; sito: www.example.com.")).containsExactly(
            "mario@example.com",
            "www.example.com",
        )
        assertThat(asides("alle 10.30, il 12/12. (sabato)")).isEmpty()
    }

    // The review of 23 Dec 2026

    @Test
    fun `a morning's shift from 1 to 6 is no evening that ends the day after`() {
        val shifts = mapOf(
            "dalle 6 alle 14" to "06:00-14:00",
            "dalle 6 alle 12" to "06:00-12:00",
            "dalle 5 alle 13" to "05:00-13:00",
            "dalle 6 alle 09:30" to "06:00-09:30",
            "domani 6-14" to "06:00-14:00",
            "from 6 to 14" to "06:00-14:00",
            // the afternoon's still, where its end is after it
            "dalle 4 alle 6" to "16:00-18:00",
            "dalle 6 alle 8" to "18:00-20:00",
            "dalle 2 alle 10" to "14:00-22:00",
            "dalle 5 alle 3" to "17:00-03:00",
            "dalle 22 alle 6" to "22:00-06:00",
        )
        for ((text, said) in shifts) assertWithMessage(text).that(clock(text)).isEqualTo(said)
    }

    @Test
    fun `the minutes after noon and midnight`() {
        val hours = mapOf(
            "a mezzogiorno e un quarto" to "12:15",
            "a mezzogiorno e venti" to "12:20",
            "a mezzogiorno e mezzo" to "12:30",
            "a mezzogiorno meno dieci" to "11:50",
            "a mezzanotte meno un quarto" to "23:45",
            "a mezzogiorno e 4 persone" to "12:00",
        )
        for ((text, said) in hours) assertWithMessage(text).that(clock(text)).isEqualTo(said)
    }

    @Test
    fun `the part of the day said earlier in the sentence is the hour's`() {
        val hours = mapOf(
            "stasera cinema alle 9" to "21:00",
            "domani sera partita alle 9" to "21:00",
            "domani mattina sveglia alle 6" to "06:00",
            "domani mattina presto alle 6" to "06:00",
            "tomorrow morning run at 6" to "06:00",
            "sabato notte alle 2" to "02:00",
            "sabato notte alle 11" to "23:00",
            // another sentence's, another date's, and a greeting: not this hour's
            "Ci sentiamo in serata. Domani alle 9" to "09:00",
            "stasera ti chiamo, visita domani alle 9" to "09:00",
            "buona notte, domani alle 5" to "17:00",
        )
        for ((text, said) in hours) assertWithMessage(text).that(clock(text)).isEqualTo(said)
        // a dinner is the evening's, whatever the sentence said before it
        assertThat(read("Ci sentiamo domani mattina per la cena alle 8").start?.value).isEqualTo(LocalTime.of(20, 0))
    }

    @Test
    fun `this evening and this morning in Italian are today`() {
        assertThat(dates("questa sera alle 8")).containsExactly("questa sera=2026-12-03")
        assertThat(dates("questa mattina alle 11")).containsExactly("questa mattina=2026-12-03")
        assertThat(dates("questo pomeriggio alle 5")).containsExactly("questo pomeriggio=2026-12-03")
        assertThat(clock("questa sera alle 8")).isEqualTo("20:00")
        assertThat(dates("in questa serata speciale")).isEmpty()
    }

    @Test
    fun `the day an hour or an appointment is of`() {
        assertThat(dates("mezzogiorno del 26 pranzo")).containsExactly("26=2026-12-26")
        assertThat(dates("cena alle 20 del 26")).containsExactly("26=2026-12-26")
        assertThat(dates("la riunione del 28 alle 15")).containsExactly("28=2026-12-28")
        val noon = read("mezzogiorno del 26 pranzo")
        assertThat(noon.start?.value).isEqualTo(LocalTime.NOON)
        assertThat(noon.title?.value).isEqualTo("Pranzo")
        // what counts, costs or shares something is no day
        for (text in listOf("interno del 12 piano", "sconto del 10 per cento", "fattura del 20 euro", "il 20%")) {
            assertWithMessage(text).that(dates(text)).isEmpty()
        }
    }

    @Test
    fun `a day and a month with a dot, right before an hour`() {
        assertThat(dates("31.12 ore 20 cenone")).containsExactly("31.12=2026-12-31")
        assertThat(times("31.12 ore 20 cenone")).containsExactly("20=20:00")
        assertThat(dates("torneo 12.12, ore 15")).containsExactly("12.12=2026-12-12")
        assertThat(dates("28.12 alle 9 prelievo")).containsExactly("28.12=2026-12-28")
        // from one hour to another, and a price
        assertThat(dates("treno 9.10 alle 10.05")).isEmpty()
        assertThat(dates("prezzo 28.10 ore 20")).isEmpty()
    }

    @Test
    fun `a length with its minutes said short`() {
        assertThat(lengths("per un'ora e 30")).containsExactly("un'ora e 30=PT1H30M")
        assertThat(lengths("per un'ora e un quarto")).containsExactly("un'ora e un quarto=PT1H15M")
        assertThat(lengths("durata 1h30")).containsExactly("1h30=PT1H30M")
        assertThat(lengths("durata 1h 30min")).containsExactly("1h 30min=PT1H30M")
        assertThat(lengths("durata 1 ora e 20 minuti")).containsExactly("1 ora e 20 minuti=PT1H20M")
        assertThat(lengths("per tre quarti d'ora")).containsExactly("tre quarti d'ora=PT45M")
        assertThat(lengths("per 2,5 ore")).containsExactly("2,5 ore=PT2H30M")
        assertThat(lengths("for 1.5 hours")).containsExactly("1.5 hours=PT1H30M")
        assertThat(lengths("per un'ora e 4 persone")).containsExactly("un'ora=PT1H")
        assertThat(lengths("per un'ora e 10 persone")).containsExactly("un'ora=PT1H")
        // its word is taken with it, and is no title
        assertThat(title("domani alle 15 durata 90 minuti")).isNull()
    }

    /** The time of [text]'s draft, a range as its two ends: "06:00-14:00". */
    private fun clock(text: String): String =
        read(text).let { listOfNotNull(it.start?.value, it.end?.value).joinToString("-") }

    private fun asides(text: String): List<String> {
        val tokens = Tokens.of(text)
        return (0 until tokens.size).map { tokens[it] }.filter { it.kind == TokenKind.ASIDE }
            .map { text.substring(it.start, it.end) }
    }

    private fun lengths(text: String): List<String> = find(text).lengths.map { it.length.said(text) }

    private fun vague(text: String): List<String> = find(text).vague.map { it.span.of(text) }
}
