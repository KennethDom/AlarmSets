package com.app.alarmsets

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.engine.AlarmReconciler
import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.platform.Actions
import com.app.alarmsets.ui.status.StatusScreen
import com.app.alarmsets.ui.theme.AlarmSetsTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var reconciler: AlarmReconciler
    @Inject lateinit var repository: AlarmRepository

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // shortcut: se pide aquí hasta que exista la pantalla de primer uso (fase 5).
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        // shortcut: en la fase 1 la pantalla de estado es la principal; la de grupos llega en la fase 2.
        setContent {
            AlarmSetsTheme {
                Scaffold(Modifier.fillMaxSize()) { padding -> StatusScreen(Modifier.padding(padding)) }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            reconciler.reconcile(Reason.APP_OPEN)
            // Si la pantalla que suena no apareció (sin notificaciones o sin pantalla completa), se abre aquí.
            if (repository.activeRinging.first() != null) {
                startActivity(Intent().setComponent(ComponentName(this@MainActivity, Actions.RING_ACTIVITY)))
            }
        }
    }
}
