package com.callbackdev.tempo.feature.fromtext

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.callbackdev.tempo.core.designsystem.components.DENSE_TARGETS_TAG
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import com.callbackdev.tempo.core.designsystem.R as DesignR

/**
 * Material's date picker in its dialog, opened on [shown]. Material counts its dates in UTC, as
 * the midnights it hands back: read as UTC here, so the date picked is the date touched in every
 * zone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateDialog(shown: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = shown.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = picker.selectedDateMillis
                    if (millis != null) onPick(LocalDate.ofInstant(Instant.ofEpochMilli(millis), ZoneOffset.UTC))
                    onDismiss()
                },
                modifier = Modifier.testTag(FromTextTags.PICKER_OK),
            ) { Text(stringResource(R.string.from_text_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(DesignR.string.action_cancel)) } },
    ) {
        DatePicker(state = picker, modifier = Modifier.testTag(DENSE_TARGETS_TAG))
    }
}

/**
 * Material's time picker in a dialog, opened on [shown], on the reader's clock. Its dial's hours
 * stand on a circle and follow a drag: packed on purpose, each still its own labelled node.
 *
 * @param title what the time is: the start, the end.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimeDialog(
    title: String,
    shown: LocalTime,
    uses24Hour: Boolean,
    onPick: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val picker = rememberTimePickerState(initialHour = shown.hour, initialMinute = shown.minute, is24Hour = uses24Hour)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            // At a large text size, or on a phone on its side, the dial is taller than the dialog.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.verticalScroll(rememberScrollState()).testTag(DENSE_TARGETS_TAG),
            ) {
                TimePicker(state = picker)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onPick(LocalTime.of(picker.hour, picker.minute))
                    onDismiss()
                },
                modifier = Modifier.testTag(FromTextTags.PICKER_OK),
            ) { Text(stringResource(R.string.from_text_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(DesignR.string.action_cancel)) } },
    )
}
