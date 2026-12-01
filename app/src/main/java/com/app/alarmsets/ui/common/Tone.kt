package com.app.alarmsets.ui.common

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.app.alarmsets.R
import com.app.alarmsets.platform.Ringtones

/** Abre el selector de tonos; [onPicked] recibe null para el tono del teléfono. */
@Composable
fun rememberTonePicker(onPicked: (String?) -> Unit): (current: String?) -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) onPicked(Ringtones.picked(it.data))
    }
    return { current -> launcher.launch(Ringtones.pickerIntent(current)) }
}

@Composable
fun toneName(uri: String?): String {
    val context = LocalContext.current
    return remember(uri) { Ringtones.title(context, uri) } ?: stringResource(R.string.tone_default)
}
