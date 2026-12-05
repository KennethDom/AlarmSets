# Uso: python tools/gen_strings.py app/src/main/res  (desde la raíz del proyecto)
# Genera res/values*/strings.xml: inglés por defecto (idioma de respaldo), español, portugués de Brasil, francés y alemán.
import os, sys
RES = sys.argv[1]
LANGS = ["en", "es", "pt", "fr", "de", "it"]
DIRS = {"en": "values", "es": "values-es", "pt": "values-pt-rBR", "fr": "values-fr", "de": "values-de", "it": "values-it"}

S = [
("channel_ringing", "Alarm ringing", "Alarma sonando", "Alarme tocando", "Alarme en cours", "Wecker klingelt", "Sveglia in corso"),
("channel_ringing_open", "Alarm ringing, screen open", "Alarma sonando, pantalla abierta", "Alarme tocando, tela aberta", "Alarme en cours, écran ouvert", "Wecker klingelt, Bildschirm offen", "Sveglia in corso, schermata aperta"),
("channel_status", "Status", "Estado", "Status", "État", "Status", "Stato"),
("ringing_title", "Alarm ringing", "Alarma sonando", "Alarme tocando", "Alarme en cours", "Wecker klingelt", "Sveglia in corso"),
("ringing_text", "Tap to turn it off", "Toca para apagarla", "Toque para desligar", "Touchez pour l'arrêter", "Tippen zum Ausschalten", "Tocca per spegnerla"),
("hold_for", "Hold for %1$d s", "Mantén presionado %1$d s", "Segure por %1$d s", "Maintenez %1$d s", "%1$d s gedrückt halten", "Tieni premuto %1$d s"),
("hold_short", "Hold", "Mantén", "Segure", "Maintenez", "Halten", "Tieni premuto"),
("emergency_hold", "Hold for 3 s", "Mantén presionado 3 s", "Segure por 3 s", "Maintenez 3 s", "3 s gedrückt halten", "Tieni premuto 3 s"),
("snooze", "Snooze %1$d min (%2$d left)", "Posponer %1$d min (quedan %2$d)", "Adiar %1$d min (restam %2$d)", "Répéter %1$d min (encore %2$d)", "Schlummern %1$d Min. (noch %2$d)", "Posticipa %1$d min (ne restano %2$d)"),
("missed_title", "Your %1$s alarm didn't ring", "Tu alarma de las %1$s no sonó", "Seu alarme das %1$s não tocou", "Votre alarme de %1$s n'a pas sonné", "Dein Wecker um %1$s hat nicht geklingelt", "La sveglia delle %1$s non ha suonato"),
("missed_text", "Tap to see how to prevent it", "Toca para ver cómo evitarlo", "Toque para ver como evitar", "Touchez pour voir comment l'éviter", "Tippe, um zu sehen, wie du das vermeidest", "Tocca per vedere come evitarlo"),
("status_title", "Alarm status", "Estado de las alarmas", "Status dos alarmes", "État des alarmes", "Weckerstatus", "Stato delle sveglie"),
("fix", "Fix", "Arreglar", "Corrigir", "Corriger", "Beheben", "Risolvi"),
("status_next_alarm", "Next alarm according to Android: %1$s", "Próxima alarma según Android: %1$s", "Próximo alarme segundo o Android: %1$s", "Prochaine alarme selon Android : %1$s", "Nächster Wecker laut Android: %1$s", "Prossima sveglia secondo Android: %1$s"),
("status_no_alarm", "No alarms scheduled", "No hay alarmas programadas", "Nenhum alarme programado", "Aucune alarme programmée", "Keine Wecker geplant", "Nessuna sveglia programmata"),
("health_exact", "Exact alarms", "Alarmas exactas", "Alarmes exatos", "Alarmes exactes", "Exakte Wecker", "Sveglie esatte"),
("health_exact_problem", "Without this permission alarms don't ring at the exact time.", "Sin este permiso las alarmas no suenan a la hora exacta.", "Sem esta permissão os alarmes não tocam na hora exata.", "Sans cette autorisation, les alarmes ne sonnent pas à l'heure exacte.", "Ohne diese Berechtigung klingeln Wecker nicht zur genauen Zeit.", "Senza questo permesso le sveglie non suonano all'ora esatta"),
("health_notifications", "Notifications", "Notificaciones", "Notificações", "Notifications", "Benachrichtigungen", "Notifiche"),
("health_notifications_problem", "Without notifications, the alarm screen and the missed-alarm notice don't appear.", "Sin notificaciones no aparece la pantalla de la alarma ni el aviso de alarmas que no sonaron.", "Sem notificações, a tela do alarme e o aviso de alarmes que não tocaram não aparecem.", "Sans notifications, l'écran de l'alarme et l'avis d'alarme manquée n'apparaissent pas.", "Ohne Benachrichtigungen erscheinen weder der Weckerbildschirm noch der Hinweis auf verpasste Wecker.", "Senza notifiche non compaiono la schermata della sveglia né l'avviso delle sveglie che non hanno suonato"),
("health_fullscreen", "Full screen", "Pantalla completa", "Tela cheia", "Plein écran", "Vollbild", "Schermo intero"),
("health_fullscreen_problem", "Without this permission the alarm doesn't appear over the lock screen.", "Sin este permiso la alarma no aparece sobre la pantalla de bloqueo.", "Sem esta permissão o alarme não aparece sobre a tela de bloqueio.", "Sans cette autorisation, l'alarme n'apparaît pas sur l'écran de verrouillage.", "Ohne diese Berechtigung erscheint der Wecker nicht auf dem Sperrbildschirm.", "Senza questo permesso la sveglia non compare sulla schermata di blocco"),
("health_battery", "Battery saver", "Ahorro de batería", "Economia de bateria", "Économie de batterie", "Energiesparen", "Risparmio batteria"),
("health_battery_problem", "Battery saver can close the app and make an alarm not ring.", "El ahorro de batería puede cerrar la app y hacer que una alarma no suene.", "A economia de bateria pode fechar o app e fazer um alarme não tocar.", "L'économie de batterie peut fermer l'appli et empêcher une alarme de sonner.", "Das Energiesparen kann die App schließen, sodass ein Wecker nicht klingelt.", "Il risparmio batteria può chiudere l'app e impedire a una sveglia di suonare"),
("health_overlay", "Open over other apps", "Abrir sobre otras apps", "Abrir sobre outros apps", "Ouvrir par-dessus les autres applis", "Über anderen Apps öffnen", "Apri sopra altre app"),
("health_overlay_problem", "Without this permission, while you use the phone the alarm shows as a notice at the top instead of full screen.", "Sin este permiso, mientras usas el teléfono la alarma sale como aviso arriba en vez de en pantalla completa.", "Sem esta permissão, enquanto você usa o celular o alarme aparece como aviso no topo em vez de tela cheia.", "Sans cette autorisation, quand vous utilisez le téléphone, l'alarme s'affiche en bandeau en haut au lieu du plein écran.", "Ohne diese Berechtigung erscheint der Wecker bei Nutzung des Handys oben als Hinweis statt im Vollbild.", "Senza questo permesso, mentre usi il telefono la sveglia compare come avviso in alto invece che a schermo intero"),
("rings_in", "Alarm set for %1$s from now", "La alarma sonará en %1$s", "O alarme vai tocar em %1$s", "L'alarme sonnera dans %1$s", "Der Wecker klingelt in %1$s", "La sveglia suonerà tra %1$s"),
("and_join", "%1$s and %2$s", "%1$s y %2$s", "%1$s e %2$s", "%1$s et %2$s", "%1$s und %2$s", "%1$s e %2$s"),
("health_volume", "Alarm volume", "Volumen de alarma", "Volume do alarme", "Volume de l'alarme", "Weckerlautstärke", "Volume sveglia"),
("health_volume_problem", "Alarm volume is very low (20% or less).", "El volumen de alarma está muy bajo (20 % o menos).", "O volume do alarme está muito baixo (20% ou menos).", "Le volume de l'alarme est très bas (20 % ou moins).", "Die Weckerlautstärke ist sehr niedrig (20 % oder weniger).", "Il volume della sveglia è molto basso (20% o meno)"),
("ok", "OK", "Aceptar", "OK", "OK", "OK", "OK"),
("cancel", "Cancel", "Cancelar", "Cancelar", "Annuler", "Abbrechen", "Annulla"),
("back", "Back", "Atrás", "Voltar", "Retour", "Zurück", "Indietro"),
("save", "Save", "Guardar", "Salvar", "Enregistrer", "Speichern", "Salva"),
("delete", "Delete", "Borrar", "Excluir", "Supprimer", "Löschen", "Elimina"),
("see", "View", "Ver", "Ver", "Voir", "Ansehen", "Vedi"),
("day_mon", "M", "L", "S", "L", "M", "L"),
("day_tue", "T", "M", "T", "M", "D", "M"),
("day_wed", "W", "M", "Q", "M", "M", "M"),
("day_thu", "T", "J", "Q", "J", "D", "G"),
("day_fri", "F", "V", "S", "V", "F", "V"),
("day_sat", "S", "S", "S", "S", "S", "S"),
("day_sun", "S", "D", "D", "D", "S", "D"),
("day_mon_long", "Mon", "Lun", "Seg", "Lun", "Mo", "Lun"),
("day_tue_long", "Tue", "Mar", "Ter", "Mar", "Di", "Mar"),
("day_wed_long", "Wed", "Mié", "Qua", "Mer", "Mi", "Mer"),
("day_thu_long", "Thu", "Jue", "Qui", "Jeu", "Do", "Gio"),
("day_fri_long", "Fri", "Vie", "Sex", "Ven", "Fr", "Ven"),
("day_sat_long", "Sat", "Sáb", "Sáb", "Sam", "Sa", "Sab"),
("day_sun_long", "Sun", "Dom", "Dom", "Dim", "So", "Dom"),
("days_once", "Once", "Una sola vez", "Uma vez", "Une seule fois", "Einmalig", "Una volta"),
("once_unscheduled", "Not scheduled", "Sin programar", "Não programado", "Non programmée", "Nicht geplant", "Non programmata"),
("once_today", "Today", "Hoy", "Hoje", "Aujourd'hui", "Heute", "Oggi"),
("once_tomorrow", "Tomorrow", "Mañana", "Amanhã", "Demain", "Morgen", "Domani"),
("skip", "Skip", "Descartar", "Pular", "Ignorer", "Überspringen", "Salta"),
("days_every", "Every day", "Todos los días", "Todos os dias", "Tous les jours", "Jeden Tag", "Tutti i giorni"),
("days_weekdays", "Mon - Fri", "Lun - vie", "Seg - sex", "Lun - ven", "Mo - Fr", "Lun - ven"),
("days_weekend", "Sat and Sun", "Sáb y dom", "Sáb e dom", "Sam et dim", "Sa und So", "Sab e dom"),
("days_various", "Various days", "Varios días", "Vários dias", "Plusieurs jours", "Verschiedene Tage", "Vari giorni"),
("days", "Days", "Días", "Dias", "Jours", "Tage", "Giorni"),
("game_slide", "Slide", "Deslizar", "Deslizar", "Glisser", "Wischen", "Scorri"),
("game_hold", "Press and hold", "Mantener presionado", "Manter pressionado", "Maintenir appuyé", "Gedrückt halten", "Tieni premuto"),
("game_math", "Math", "Matemáticas", "Matemática", "Calcul", "Rechnen", "Matematica"),
("game_tictactoe", "Tic-tac-toe", "Gato", "Jogo da velha", "Morpion", "Tic-Tac-Toe", "Tris"),
("game_balloons", "Balloons", "Globos", "Balões", "Ballons", "Ballons", "Palloncini"),
("game_slide_hint", "Slide to the end", "Desliza hasta el final", "Deslize até o fim", "Glissez jusqu'au bout", "Bis zum Ende wischen", "Scorri fino alla fine"),
("game_math_hint", "Solve a sum", "Resuelve una suma", "Resolva uma soma", "Résolvez une addition", "Löse eine Addition", "Risolvi una somma"),
("game_tictactoe_hint", "Make three in a row", "Haz tres en línea", "Faça três em linha", "Alignez-en trois", "Drei in einer Reihe", "Fai tris"),
("game_hold_hint", "Keep your finger down", "Deja el dedo unos segundos", "Mantenha o dedo alguns segundos", "Gardez le doigt appuyé", "Finger gedrückt lassen", "Tieni il dito premuto"),
("alarm_off", "Off", "Apagada", "Desligado", "Désactivée", "Aus", "Disattivata"),
("edit", "Edit", "Editar", "Editar", "Modifier", "Bearbeiten", "Modifica"),
("alarm_name", "Alarm name", "Nombre de la alarma", "Nome do alarme", "Nom de l'alarme", "Name des Weckers", "Nome della sveglia"),
("minigame", "Minigame", "Minijuego", "Minijogo", "Mini-jeu", "Minispiel", "Minigioco"),
("slide_to_dismiss", "Slide to turn off", "Desliza para apagar", "Deslize para desligar", "Glissez pour arrêter", "Zum Ausschalten wischen", "Scorri per spegnere"),
("slide_hint", "Drag the circle all the way", "Arrastra el círculo hasta el final", "Arraste o círculo até o fim", "Faites glisser le cercle jusqu'au bout", "Zieh den Kreis bis ans Ende", "Trascina il cerchio fino in fondo"),
("math_step", "Problem %1$d of %2$d", "Operación %1$d de %2$d", "Conta %1$d de %2$d", "Calcul %1$d sur %2$d", "Aufgabe %1$d von %2$d", "Operazione %1$d di %2$d"),
("try_again", "try again", "inténtalo otra vez", "tente de novo", "réessayez", "versuch es noch mal", "riprova"),
("key_delete", "Delete", "Borrar", "Apagar", "Effacer", "Löschen", "Cancella"),
("key_check", "Check", "Comprobar", "Conferir", "Vérifier", "Prüfen", "Verifica"),
("ttt_you_are_o", "You play as O", "Tú juegas con O", "Você joga com O", "Vous jouez avec O", "Du spielst mit O", "Giochi con la O"),
("ttt_your_turn", "Your turn", "Tu turno", "Sua vez", "À vous", "Du bist dran", "Tocca a te"),
("ttt_draw", "Draw · new game", "Empate · otra partida", "Empate · nova partida", "Égalité · nouvelle partie", "Unentschieden · neue Runde", "Pareggio · nuova partita"),
("ttt_cell", "Square %1$d", "Casilla %1$d", "Casa %1$d", "Case %1$d", "Feld %1$d", "Casella %1$d"),
("balloons_progress", "Pop %1$d balloons · %2$d of %3$d", "Revienta %1$d globos · %2$d de %3$d", "Estoure %1$d balões · %2$d de %3$d", "Éclatez %1$d ballons · %2$d sur %3$d", "Lass %1$d Ballons platzen · %2$d von %3$d", "Fai scoppiare %1$d palloncini · %2$d di %3$d"),
("balloon_n", "Balloon %1$d", "Globo %1$d", "Balão %1$d", "Ballon %1$d", "Ballon %1$d", "Palloncino %1$d"),
("tab_home", "Home", "Inicio", "Início", "Accueil", "Start", "Home"),
("tab_add", "Add", "Agregar", "Adicionar", "Ajouter", "Hinzufügen", "Aggiungi"),
("tab_settings", "Settings", "Ajustes", "Ajustes", "Réglages", "Einstellungen", "Impostazioni"),
("settings", "Settings", "Ajustes", "Ajustes", "Réglages", "Einstellungen", "Impostazioni"),
("new_group", "New group", "Nuevo grupo", "Novo grupo", "Nouveau groupe", "Neue Gruppe", "Nuovo gruppo"),
("no_group", "No group", "Sin grupo", "Sem grupo", "Sans groupe", "Ohne Gruppe", "Senza gruppo"),
("drop_same_time", "There's already an alarm at that time", "Ya hay una alarma a esa hora", "Já existe um alarme nesse horário", "Il y a déjà une alarme à cette heure", "Zu dieser Uhrzeit gibt es schon einen Wecker", "C'è già una sveglia a quell'ora"),
("moved_to_group", "Moved to %1$s", "Se movió a %1$s", "Movido para %1$s", "Déplacée dans %1$s", "Verschoben nach %1$s", "Spostata in %1$s"),
("add_alarm", "Add alarm", "Agregar alarma", "Adicionar alarme", "Ajouter une alarme", "Wecker hinzufügen", "Aggiungi sveglia"),
("delete_group", "Delete group", "Borrar grupo", "Excluir grupo", "Supprimer le groupe", "Gruppe löschen", "Elimina gruppo"),
("group_off", "Won't ring: group is off", "No sonará: grupo apagado", "Não vai tocar: grupo desligado", "Ne sonnera pas : groupe désactivé", "Klingelt nicht: Gruppe aus", "Non suonerà: gruppo disattivato"),
("group_status_off", "Off", "Apagado", "Desligado", "Désactivé", "Aus", "Disattivato"),
("group_status_none", "No active alarms", "Sin alarmas activas", "Nenhum alarme ativo", "Aucune alarme active", "Keine aktiven Wecker", "Nessuna sveglia attiva"),
("next_today", "Next: today at %1$s", "Siguiente: hoy a las %1$s", "Próximo: hoje às %1$s", "Prochaine : aujourd'hui à %1$s", "Nächster: heute um %1$s", "Prossima: oggi alle %1$s"),
("next_tomorrow", "Next: tomorrow at %1$s", "Siguiente: mañana a las %1$s", "Próximo: amanhã às %1$s", "Prochaine : demain à %1$s", "Nächster: morgen um %1$s", "Prossima: domani alle %1$s"),
("next_on_day", "Next: %1$s at %2$s", "Siguiente: el %1$s a las %2$s", "Próximo: %1$s às %2$s", "Prochaine : %1$s à %2$s", "Nächster: %1$s um %2$s", "Prossima: %1$s alle %2$s"),
("home_empty", "You don't have any alarms yet. Tap \"Add\" to create a group or an alarm.", "Todavía no tienes alarmas. Toca \"Agregar\" para crear un grupo o una alarma.", "Você ainda não tem alarmes. Toque em \"Adicionar\" para criar um grupo ou um alarme.", "Vous n'avez pas encore d'alarmes. Touchez « Ajouter » pour créer un groupe ou une alarme.", "Du hast noch keine Wecker. Tippe auf „Hinzufügen“, um eine Gruppe oder einen Wecker zu erstellen.", "Non hai ancora sveglie. Tocca \"Aggiungi\" per creare un gruppo o una sveglia"),
("dont_warn_volume", "Don't warn about volume again", "No volver a avisar del volumen", "Não avisar mais sobre o volume", "Ne plus avertir pour le volume", "Nicht mehr wegen der Lautstärke warnen", "Non avvisare più per il volume"),
("conflicts_title", "Alarms at the same time", "Alarmas a la misma hora", "Alarmes no mesmo horário", "Alarmes à la même heure", "Wecker zur gleichen Zeit", "Sveglie alla stessa ora"),
("conflicts_text", "These alarms from other groups ring at the same time on at least one of the same days:", "Estas alarmas de otros grupos suenan a la misma hora y en algún mismo día:", "Estes alarmes de outros grupos tocam no mesmo horário em algum dos mesmos dias:", "Ces alarmes d'autres groupes sonnent à la même heure au moins un même jour :", "Diese Wecker anderer Gruppen klingeln zur gleichen Zeit an mindestens einem gleichen Tag:", "Queste sveglie di altri gruppi suonano alla stessa ora in almeno uno stesso giorno:"),
("continue_anyway", "Continue", "Continuar", "Continuar", "Continuer", "Fortfahren", "Continua"),
("delete_group_title", "Are you sure?", "¿Seguro?", "Tem certeza?", "Vous êtes sûr ?", "Bist du sicher?", "Sei sicuro?"),
("new_alarm", "New alarm", "Nueva alarma", "Novo alarme", "Nouvelle alarme", "Neuer Wecker", "Nuova sveglia"),
("edit_alarm", "Edit alarm", "Editar alarma", "Editar alarme", "Modifier l'alarme", "Wecker bearbeiten", "Modifica sveglia"),
("delete_alarm", "Delete alarm", "Borrar alarma", "Excluir alarme", "Supprimer l'alarme", "Wecker löschen", "Elimina sveglia"),
("dismiss_with", "To turn off", "Para apagar", "Para desligar", "Pour arrêter", "Zum Ausschalten", "Per spegnerla"),
("difficulty", "Difficulty", "Dificultad", "Dificuldade", "Difficulté", "Schwierigkeit", "Difficoltà"),
("difficulty_easy", "Easy", "Fácil", "Fácil", "Facile", "Leicht", "Facile"),
("difficulty_normal", "Normal", "Normal", "Normal", "Normal", "Normal", "Normale"),
("difficulty_hard", "Hard", "Difícil", "Difícil", "Difficile", "Schwer", "Difficile"),
("snooze_minutes", "Snooze", "Posponer", "Adiar", "Répétition", "Schlummern", "Posticipa"),
("snooze_for", "Minutes", "Minutos", "Minutos", "Minutes", "Minuten", "Minuti"),
("snooze_times", "Times it can be snoozed", "Veces que se puede posponer", "Vezes que pode adiar", "Nombre de répétitions", "Wie oft schlummern", "Quante volte si può posticipare"),
("snooze_summary", "%1$d min · %2$d times", "%1$d min · %2$d veces", "%1$d min · %2$d vezes", "%1$d min · %2$d fois", "%1$d Min. · %2$d-mal", "%1$d min · %2$d volte"),
("tone_label", "Tone", "Tono", "Toque", "Sonnerie", "Ton", "Suoneria"),
("tone_default", "Phone's alarm tone", "El de alarma del teléfono", "Toque de alarme do celular", "Sonnerie d'alarme du téléphone", "Weckton des Telefons", "Suoneria sveglia del telefono"),
("vibrate", "Vibrate", "Vibrar", "Vibrar", "Vibrer", "Vibrieren", "Vibrazione"),
("no_name", "No name", "Sin nombre", "Sem nome", "Sans nom", "Ohne Namen", "Senza nome"),
("group", "Group", "Grupo", "Grupo", "Groupe", "Gruppe", "Gruppo"),
("cap_reached", "You reached the maximum of 200 alarms. Delete some to create more.", "Llegaste al máximo de 200 alarmas. Borra algunas para crear más.", "Você chegou ao máximo de 200 alarmes. Exclua alguns para criar mais.", "Vous avez atteint le maximum de 200 alarmes. Supprimez-en pour en créer d'autres.", "Du hast das Maximum von 200 Weckern erreicht. Lösche einige, um neue zu erstellen.", "Hai raggiunto il massimo di 200 sveglie. Eliminane alcune per crearne altre"),
("options", "Options", "Opciones", "Opções", "Options", "Optionen", "Opzioni"),
("options_for_all", "Options for all", "Opciones para todas", "Opções para todos", "Options pour toutes", "Optionen für alle", "Opzioni per tutte"),
("pick_time", "Pick a time", "Selecciona una hora", "Selecione um horário", "Choisissez une heure", "Uhrzeit wählen", "Scegli un orario"),
("one_alarm", "One alarm", "Una alarma", "Um alarme", "Une alarme", "Ein Wecker", "Una sveglia"),
("alarm_group", "Group of alarms", "Grupo de alarmas", "Grupo de alarmes", "Groupe d'alarmes", "Weckergruppe", "Gruppo di sveglie"),
("group_name", "Name", "Nombre", "Nome", "Nom", "Name", "Nome"),
("group_name_hint", "For example, Work", "Por ejemplo, Trabajo", "Por exemplo, Trabalho", "Par exemple, Travail", "Zum Beispiel Arbeit", "Per esempio, Lavoro"),
("icon", "Icon", "Ícono", "Ícone", "Icône", "Symbol", "Icona"),
("icon_n", "Icon %1$d", "Ícono %1$d", "Ícone %1$d", "Icône %1$d", "Symbol %1$d", "Icona %1$d"),
("times", "Times", "Horas", "Horários", "Heures", "Uhrzeiten", "Orari"),
("from", "From", "Desde", "De", "De", "Von", "Da"),
("to", "To", "Hasta", "Até", "À", "Bis", "A"),
("every", "Every", "Cada", "A cada", "Toutes les", "Alle", "Ogni"),
("range_too_many", "Maximum %1$d alarms: widen the interval or shorten the range.", "Máximo %1$d alarmas: amplía el intervalo o acorta el rango.", "Máximo de %1$d alarmes: aumente o intervalo ou encurte o período.", "%1$d alarmes au maximum : augmentez l'intervalle ou réduisez la plage.", "Höchstens %1$d Wecker: Vergrößere den Abstand oder verkürze den Zeitraum.", "Massimo %1$d sveglie: allarga l'intervallo o accorcia l'orario"),
("create_group", "Create group", "Crear grupo", "Criar grupo", "Créer le groupe", "Gruppe erstellen", "Crea gruppo"),
("theme", "Theme", "Tema", "Tema", "Thème", "Design", "Tema"),
("theme_system", "System", "Sistema", "Sistema", "Système", "System", "Sistema"),
("theme_light", "Light", "Claro", "Claro", "Clair", "Hell", "Chiaro"),
("theme_dark", "Dark", "Oscuro", "Escuro", "Sombre", "Dunkel", "Scuro"),
("language", "Language", "Idioma", "Idioma", "Langue", "Sprache", "Lingua"),
("sound", "Sound", "Sonido", "Som", "Son", "Ton", "Suono"),
("alarms", "Alarms", "Alarmas", "Alarmes", "Alarmes", "Wecker", "Sveglie"),
("all_good", "All good", "Todo en orden", "Tudo certo", "Tout va bien", "Alles in Ordnung", "Tutto a posto"),
("ob_welcome", "Wake up your way", "Despierta a tu ritmo", "Acorde no seu ritmo", "Réveillez-vous à votre rythme", "Wach auf, wie du willst", "Svegliati con il tuo ritmo"),
("ob_welcome_sub", "Alarms in groups and a game to turn them off.", "Alarmas en grupos y un juego para apagarlas.", "Alarmes em grupos e um jogo para desligá-los.", "Des alarmes en groupes et un jeu pour les arrêter.", "Wecker in Gruppen und ein Spiel zum Ausschalten.", "Sveglie in gruppi e un gioco per spegnerle"),
("ob_start", "Get started", "Empezar", "Começar", "Commencer", "Los geht's", "Inizia"),
("ob_language", "Which language?", "¿En qué idioma?", "Qual idioma?", "Quelle langue ?", "Welche Sprache?", "In che lingua?"),
("ob_use", "What will you use it for?", "¿Para qué la usarás?", "Para que você vai usar?", "Pour quoi l'utiliserez-vous ?", "Wofür nutzt du sie?", "Per cosa la userai?"),
("ob_school", "School", "Escuela", "Escola", "École", "Schule", "Scuola"),
("ob_work", "Work", "Trabajo", "Trabalho", "Travail", "Arbeit", "Lavoro"),
("ob_both", "Both", "Ambos", "Ambos", "Les deux", "Beides", "Entrambi"),
("ob_skip", "Skip", "Saltar", "Pular", "Passer", "Überspringen", "Salta"),
("ob_next", "Next", "Siguiente", "Próximo", "Suivant", "Weiter", "Avanti"),
("ob_allow", "Allow", "Permitir", "Permitir", "Autoriser", "Erlauben", "Consenti"),
("ob_not_now", "Not now", "Ahora no", "Agora não", "Plus tard", "Jetzt nicht", "Non ora"),
("ob_back", "Back", "Anterior", "Voltar", "Précédent", "Zurück", "Indietro"),
("ob_finish", "Finish", "Terminar", "Concluir", "Terminer", "Fertig", "Fine"),
("about", "About", "Acerca de", "Sobre", "À propos", "Über", "Info"),
("version", "Version", "Versión", "Versão", "Version", "Version", "Versione"),
]

# (clave, {idioma: (uno, otros)})
P = [
("alarm_count", {"en": ("%1$d alarm", "%1$d alarms"), "es": ("%1$d alarma", "%1$d alarmas"), "pt": ("%1$d alarme", "%1$d alarmes"), "fr": ("%1$d alarme", "%1$d alarmes"), "de": ("%1$d Wecker", "%1$d Wecker"), "it": ('%1$d sveglia', '%1$d sveglie')}),
("create_group_with", {"en": ("Create group with %1$d alarm", "Create group with %1$d alarms"), "es": ("Crear grupo con %1$d alarma", "Crear grupo con %1$d alarmas"), "pt": ("Criar grupo com %1$d alarme", "Criar grupo com %1$d alarmes"), "fr": ("Créer le groupe avec %1$d alarme", "Créer le groupe avec %1$d alarmes"), "de": ("Gruppe mit %1$d Wecker erstellen", "Gruppe mit %1$d Weckern erstellen"), "it": ('Crea gruppo con %1$d sveglia', 'Crea gruppo con %1$d sveglie')}),
("delete_group_text", {"en": ("Group %1$s and its %2$d alarm will be deleted.", "Group %1$s and its %2$d alarms will be deleted."), "es": ("Se borrarán el grupo %1$s y su %2$d alarma.", "Se borrarán el grupo %1$s y sus %2$d alarmas."), "pt": ("O grupo %1$s e seu %2$d alarme serão excluídos.", "O grupo %1$s e seus %2$d alarmes serão excluídos."), "fr": ("Le groupe %1$s et son alarme (%2$d) seront supprimés.", "Le groupe %1$s et ses %2$d alarmes seront supprimés."), "de": ("Die Gruppe %1$s und ihr %2$d Wecker werden gelöscht.", "Die Gruppe %1$s und ihre %2$d Wecker werden gelöscht."), "it": ('Verranno eliminati il gruppo %1$s e la sua %2$d sveglia', 'Verranno eliminati il gruppo %1$s e le sue %2$d sveglie')}),
("group_conflicts_snackbar", {"en": ("%1$d alarm matches %2$s", "%1$d alarms match %2$s"), "es": ("%1$d alarma coincide con %2$s", "%1$d alarmas coinciden con %2$s"), "pt": ("%1$d alarme coincide com %2$s", "%1$d alarmes coincidem com %2$s"), "fr": ("%1$d alarme coïncide avec %2$s", "%1$d alarmes coïncident avec %2$s"), "de": ("%1$d Wecker überschneidet sich mit %2$s", "%1$d Wecker überschneiden sich mit %2$s"), "it": ('%1$d sveglia coincide con %2$s', '%1$d sveglie coincidono con %2$s')}),
("seconds_left", {"en": ("%1$d second left to solve", "%1$d seconds left to solve"), "es": ("Queda %1$d segundo para resolver", "Quedan %1$d segundos para resolver"), "pt": ("Resta %1$d segundo para resolver", "Restam %1$d segundos para resolver"), "fr": ("Il reste %1$d seconde pour résoudre", "Il reste %1$d secondes pour résoudre"), "de": ("Noch %1$d Sekunde zum Lösen", "Noch %1$d Sekunden zum Lösen"), "it": ('Resta %1$d secondo per risolvere', 'Restano %1$d secondi per risolvere')}),
("days_count", {"en": ("%1$d day", "%1$d days"), "es": ("%1$d día", "%1$d días"), "pt": ("%1$d dia", "%1$d dias"), "fr": ("%1$d jour", "%1$d jours"), "de": ("%1$d Tag", "%1$d Tagen"), "it": ('%1$d giorno', '%1$d giorni')}),
("hours_count", {"en": ("%1$d hour", "%1$d hours"), "es": ("%1$d hora", "%1$d horas"), "pt": ("%1$d hora", "%1$d horas"), "fr": ("%1$d heure", "%1$d heures"), "de": ("%1$d Stunde", "%1$d Stunden"), "it": ('%1$d ora', '%1$d ore')}),
("minutes_count", {"en": ("%1$d minute", "%1$d minutes"), "es": ("%1$d minuto", "%1$d minutos"), "pt": ("%1$d minuto", "%1$d minutos"), "fr": ("%1$d minute", "%1$d minutes"), "de": ("%1$d Minute", "%1$d Minuten"), "it": ('%1$d minuto', '%1$d minuti')}),
("problem_count", {"en": ("%1$d problem", "%1$d problems"), "es": ("%1$d problema", "%1$d problemas"), "pt": ("%1$d problema", "%1$d problemas"), "fr": ("%1$d problème", "%1$d problèmes"), "de": ("%1$d Problem", "%1$d Probleme"), "it": ('%1$d problema', '%1$d problemi')}),
]

# Nombres de cada idioma en su propio idioma: no se traducen.
FIXED = [("app_name", "AlarmSets"), ("lang_es", "Español"), ("lang_en", "English"), ("lang_pt", "Português"), ("lang_fr", "Français"), ("lang_de", "Deutsch"), ("lang_it", "Italiano")]

def esc(t):
    if t.endswith(".") and not t.endswith(".."):
        t = t[:-1]
    t = t.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')
    return t

for i, lang in enumerate(LANGS):
    out = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    if lang == "en":
        out += [f'    <string name="{k}" translatable="false">{esc(v)}</string>' for k, v in FIXED]
    for row in S:
        out.append(f'    <string name="{row[0]}">{esc(row[1 + i])}</string>')
    for key, forms in P:
        one, other = forms[lang]
        out.append(f'    <plurals name="{key}">')
        out.append(f'        <item quantity="one">{esc(one)}</item>')
        if lang in ("es", "pt", "fr", "it"):
            out.append(f'        <item quantity="many">{esc(other)}</item>')
        out.append(f'        <item quantity="other">{esc(other)}</item>')
        out.append("    </plurals>")
    out.append("</resources>")
    d = os.path.join(RES, DIRS[lang])
    os.makedirs(d, exist_ok=True)
    with open(os.path.join(d, "strings.xml"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(out) + "\n")
print("ok", len(S), "strings,", len(P), "plurals")
