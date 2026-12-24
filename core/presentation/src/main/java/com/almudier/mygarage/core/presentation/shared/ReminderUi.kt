package com.almudier.mygarage.core.presentation.shared

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import com.almudier.mygarage.core.domain.maintenance.ReminderState
import com.almudier.mygarage.core.domain.maintenance.ReminderStatus
import com.almudier.mygarage.core.presentation.R
import com.almudier.mygarage.core.presentation.theme.GarageColors
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

/** "due in 3 weeks", "overdue 4 days", "not logged yet". */
@Composable
fun reminderDueText(status: ReminderStatus): String = reminderDueText(status, LocalResources.current)

/** The same words outside a composition of the app, such as the widget. */
fun reminderDueText(status: ReminderStatus, resources: Resources): String {
    val days = status.daysLeft ?: return resources.getString(R.string.reminder_no_record)
    return when {
        days < 0 -> resources.getString(R.string.reminder_overdue_days, -days.toInt())
        days == 0L -> resources.getString(R.string.reminder_due_today)
        days < 14 -> resources.getString(R.string.reminder_due_days, days.toInt())
        days < 70 -> resources.getString(R.string.reminder_due_weeks, (days / 7).toInt())
        else -> resources.getString(R.string.reminder_due_months, (days / 30).toInt())
    }
}

@Composable
fun reminderColor(state: ReminderState): Color = GarageDesignTheme.colors.reminderColorOf(state)

/** good → warning → danger as a reminder gets closer; dim when never logged. In a composition use [reminderColor]. */
fun GarageColors.reminderColorOf(state: ReminderState): Color = when (state) {
    ReminderState.ON_TRACK -> good
    ReminderState.DUE_SOON -> warning
    ReminderState.OVERDUE -> danger
    ReminderState.NO_RECORD -> dim
}
