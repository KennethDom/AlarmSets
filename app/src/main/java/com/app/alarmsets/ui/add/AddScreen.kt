package com.app.alarmsets.ui.add

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.app.alarmsets.R
import com.app.alarmsets.designs.Design
import com.app.alarmsets.ui.common.ScreenTitle
import com.app.alarmsets.ui.common.Segmented
import com.app.alarmsets.ui.editor.AlarmEditorViewModel
import com.app.alarmsets.ui.editor.AlarmForm
import com.app.alarmsets.ui.groupwizard.GroupForm
import com.app.alarmsets.ui.theme.LocalDesign

/** Pestaña Agregar: una alarma o un grupo de alarmas. */
@Composable
fun AddScreen(onDone: () -> Unit, modifier: Modifier = Modifier) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val forms = rememberSaveableStateHolder()
    val plain = LocalDesign.current == Design.PLAIN
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        // Liso no lleva título: la alarma trae su propia barra de cerrar y guardar.
        if (!plain) ScreenTitle(stringResource(if (tab == 0) R.string.new_alarm else R.string.new_group))
        Segmented(
            listOf(stringResource(R.string.one_alarm), stringResource(R.string.alarm_group)), tab, { tab = it },
            Modifier.padding(top = if (plain) 12.dp else 0.dp, bottom = 14.dp),
        )
        // Cada formulario guarda lo suyo: al pasar a "Una alarma" y volver, el grupo sigue como se dejó.
        forms.SaveableStateProvider(tab) {
            if (tab == 0) {
                AlarmForm(onDone)
            } else {
                // Creado el grupo, se olvida lo escrito y se vuelve a "Una alarma": la próxima vez Agregar abre en blanco.
                GroupForm(onDone = { forms.removeState(1); tab = 0; onDone() })
            }
        }
    }
}

/** Editar una alarma, o crear una dentro de un grupo desde su tarjeta. */
@Composable
fun EditAlarmScreen(onDone: () -> Unit, modifier: Modifier = Modifier, vm: AlarmEditorViewModel = hiltViewModel()) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        // Liso ya trae su barra con cerrar, título y guardar.
        if (LocalDesign.current != Design.PLAIN) {
            ScreenTitle(stringResource(if (vm.isNew) R.string.new_alarm else R.string.edit_alarm), onBack = onDone)
        }
        AlarmForm(onDone, vm)
    }
}
