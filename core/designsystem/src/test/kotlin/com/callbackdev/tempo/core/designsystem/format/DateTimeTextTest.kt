package com.callbackdev.tempo.core.designsystem.format

import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.tempo.core.model.DateStyle
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

/** The hero clock's parts and the dates, as Android's CLDR data writes them for the app's languages. */
@RunWith(AndroidJUnit4::class)
class DateTimeTextTest {
    private val tenTwenty: LocalTime = LocalTime.of(10, 20)
    private val evening: LocalTime = LocalTime.of(21, 5)

    @Test
    fun `the 24-hour clock has figures alone`() {
        val parts = DateTimeText.timeParts(tenTwenty, Locale.UK, uses24Hour = true)
        assertThat(parts).isEqualTo(TimeParts("10:20", null, markerFirst = false))
        assertThat(DateTimeText.timeParts(evening, Locale.ITALY, uses24Hour = true).figures).isEqualTo("21:05")
    }

    @Test
    fun `the 12-hour clock sets its marker apart, with no space left on the figures`() {
        val parts = DateTimeText.timeParts(evening, Locale.US, uses24Hour = false)
        assertThat(parts.figures).isEqualTo("9:05")
        assertThat(parts.marker).isEqualTo("PM")
        assertThat(parts.markerFirst).isFalse()
        // The two parts, joined, are the time the locale writes.
        val whole = DateTimeText.time(evening, Locale.US, uses24Hour = false)
        assertThat(whole.filterNot { it.isWhitespace() }).isEqualTo(parts.figures + parts.marker)
    }

    @Test
    fun `a locale that writes the marker first says so`() {
        val parts = DateTimeText.timeParts(tenTwenty, Locale.KOREA, uses24Hour = false)
        assertThat(parts.marker).isNotNull()
        assertThat(parts.markerFirst).isTrue()
        assertThat(parts.figures).isEqualTo("10:20")
    }

    @Test
    fun `a date is capitalised as it starts a line, a numeric one left alone`() {
        val date = LocalDate.of(2026, 10, 7)
        assertThat(DateTimeText.date(date, Locale.ITALY, DateStyle.LONG)).isEqualTo("Mercoledì 7 ottobre")
        assertThat(DateTimeText.date(date, Locale.UK, DateStyle.NUMERIC)).isEqualTo("07/10/2026")
    }

    /**
     * A date's form is the locale's, read from the phone, and the phone's data change with its
     * Android: British English wrote its short date with a comma up to Android 15 and writes it
     * without one from Android 16 (CLDR 46, `en_GB`, the day of the week with a day and a month).
     * The app writes what the phone does, so each form is held on its own image.
     */
    @Test
    @Config(sdk = [35, 37])
    fun `a short date is written as the phone's Android writes it`() {
        val date = LocalDate.of(2026, 10, 7)
        val british = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) "Wed 7 Oct" else "Wed, 7 Oct"
        assertThat(DateTimeText.date(date, Locale.UK, DateStyle.MEDIUM)).isEqualTo(british)
        // With its year the form is one on both.
        assertThat(DateTimeText.date(date, Locale.UK, DateStyle.MEDIUM, withYear = true)).isEqualTo("Wed, 7 Oct 2026")
    }

    @Test
    fun `a date says its year where it is asked to, in the locale's own order`() {
        val date = LocalDate.of(2027, 1, 12)
        assertThat(DateTimeText.date(date, Locale.UK, DateStyle.MEDIUM, withYear = true)).isEqualTo("Tue, 12 Jan 2027")
        assertThat(
            DateTimeText.date(date, Locale.ITALY, DateStyle.MEDIUM, withYear = true),
        ).isEqualTo("Mar 12 gen 2027")
        assertThat(DateTimeText.date(date, Locale.US, DateStyle.LONG, withYear = true))
            .isEqualTo("Tuesday, January 12, 2027")
        assertThat(DateTimeText.date(date, Locale.ITALY, DateStyle.LONG, startsLine = false, withYear = true))
            .isEqualTo("martedì 12 gennaio 2027")
    }

    @Test
    fun `a date over two lines breaks after its first word, capital first`() {
        val date = LocalDate.of(2026, 10, 7)
        fun broken(locale: Locale, style: DateStyle) = DateTimeText.dateOverTwoLines(date, locale, style)
        assertThat(broken(Locale.ITALY, DateStyle.LONG)).isEqualTo("Mercoledì\n7 ottobre")
        assertThat(broken(Locale.ITALY, DateStyle.MEDIUM)).isEqualTo("Mer\n7 ott")
        assertThat(broken(Locale.US, DateStyle.LONG)).isEqualTo("Wednesday,\nOctober 7")
        assertThat(broken(Locale.ITALY, DateStyle.NUMERIC)).isNull()
        // The pattern's space, not the text's: a weekday of two words is one, and so is a literal.
        assertThat(broken(Locale.forLanguageTag("vi-VN"), DateStyle.LONG)).startsWith("Thứ Tư,\n")
        assertThat(broken(Locale.forLanguageTag("es-ES"), DateStyle.LONG)).isEqualTo("Miércoles,\n7 de octubre")
    }

    @Test
    fun `a date inside a sentence keeps the locale's own case`() {
        val date = LocalDate.of(2026, 10, 14)
        assertThat(DateTimeText.date(date, Locale.ITALY, DateStyle.LONG, startsLine = false))
            .isEqualTo("mercoledì 14 ottobre")
        assertThat(DateTimeText.date(date, Locale.UK, DateStyle.LONG, startsLine = false))
            .isEqualTo("Wednesday 14 October")
    }
}
