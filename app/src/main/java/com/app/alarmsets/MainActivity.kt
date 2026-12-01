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
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.engine.AlarmReconciler
import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.platform.Actions
import com.app.alarmsets.ui.editor.AlarmEditorScreen
import com.app.alarmsets.ui.groupwizard.GroupWizardScreen
import com.app.alarmsets.ui.home.HomeScreen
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

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // shortcut: se pide aquí hasta que exista la pantalla de primer uso (fase 5).
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            AlarmSetsTheme {
                val nav = rememberNavController()
                NavHost(nav, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            onNewAlarm = { groupId -> nav.navigate("editor?groupId=${groupId ?: -1}") },
                            onEditAlarm = { id -> nav.navigate("editor?alarmId=$id") },
                            onNewGroup = { nav.navigate("wizard") },
                            onStatus = { nav.navigate("status") },
                        )
                    }
                    composable(
                        "editor?alarmId={alarmId}&groupId={groupId}",
                        arguments = listOf(
                            navArgument("alarmId") { type = NavType.LongType; defaultValue = -1L },
                            navArgument("groupId") { type = NavType.LongType; defaultValue = -1L },
                        ),
                    ) { AlarmEditorScreen(onDone = { nav.popBackStack() }) }
                    composable("wizard") { GroupWizardScreen(onDone = { nav.popBackStack() }) }
                    composable("status") {
                        Scaffold(
                            topBar = {
                                TopAppBar(
                                    title = { Text(stringResource(R.string.status_title)) },
                                    navigationIcon = {
                                        IconButton(onClick = { nav.popBackStack() }) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                                        }
                                    },
                                )
                            },
                        ) { padding -> StatusScreen(Modifier.padding(padding)) }
                    }
                }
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
