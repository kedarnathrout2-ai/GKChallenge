package com.smartgk.challenge.ui

import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.smartgk.challenge.R
import com.smartgk.challenge.data.Prefs
import com.smartgk.challenge.logic.DailyReminder
import com.smartgk.challenge.reminder.Reminders

/** Settings block for the daily reminder: on or off, plus the time. */
@Composable
fun ReminderSettings(prefs: Prefs) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(prefs.reminderOn) }
    var hour by remember { mutableIntStateOf(prefs.reminderHour) }
    var minute by remember { mutableIntStateOf(prefs.reminderMinute) }
    var denied by remember { mutableStateOf(false) }

    fun turnOn() {
        denied = false
        on = true
        prefs.reminderOn = true
        Reminders.schedule(context, prefs)
    }

    val askPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) turnOn() else denied = true
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.reminder_title), style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.reminder_on), modifier = Modifier.weight(1f))
            Switch(
                checked = on,
                onCheckedChange = { value ->
                    if (!value) {
                        on = false
                        denied = false
                        prefs.reminderOn = false
                        Reminders.cancel(context)
                    } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        Reminders.canNotify(context)
                    ) {
                        turnOn()
                    } else {
                        askPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
        }
        if (on) {
            OutlinedButton(
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, h, m ->
                            hour = h
                            minute = m
                            prefs.reminderHour = h
                            prefs.reminderMinute = m
                            Reminders.schedule(context, prefs)
                        },
                        hour,
                        minute,
                        true
                    ).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.reminder_time, DailyReminder.label(hour, minute)))
            }
        }
        if (denied) Text(stringResource(R.string.reminder_denied))
    }
}
