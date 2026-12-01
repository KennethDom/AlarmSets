#!/usr/bin/env bash
# Uso: ring_soon.sh <juego> [dificultad]  — pone la alarma de las 7:00 a sonar en el siguiente minuto con ese juego.
set -e
ADB="$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
S="$(dirname "$0")/../app/build/emulator-db"
P=com.app.alarmsets
D=/data/user_de/0/$P/databases
mkdir -p "$S"
"$ADB" shell am force-stop $P
for f in alarmsets.db alarmsets.db-wal alarmsets.db-shm; do
  MSYS_NO_PATHCONV=1 "$ADB" exec-out run-as $P sh -c "cat $D/$f 2>/dev/null" > "$S/$f" || true
done
IFS=: read H M SEC < <("$ADB" shell date +%H:%M:%S | tr -d '\r')
H=$((10#$H)); M=$((10#$M)); SEC=$((10#$SEC))
python -I - "$S/alarmsets.db" "$1" "${2:-normal}" "$H" "$M" "$SEC" <<'EOF'
import sqlite3, sys
db, game, diff, h, m, s = sys.argv[1], sys.argv[2], sys.argv[3], int(sys.argv[4]), int(sys.argv[5]), int(sys.argv[6])
t = h * 60 + m + (2 if s > 40 else 1)
c = sqlite3.connect(db)
c.execute("PRAGMA wal_checkpoint(TRUNCATE)")
row = c.execute("SELECT id FROM alarms ORDER BY id LIMIT 1").fetchone()
c.execute("UPDATE alarms SET hour=?, minute=?, days=127, enabled=1, dismissGameId=?, difficulty=?, label='' WHERE id=?", (t // 60 % 24, t % 60, game, diff, row[0]))
c.execute("DELETE FROM ring_sessions")
c.commit()
c.execute("PRAGMA journal_mode=DELETE")
c.close()
print("alarm", row[0], "at %02d:%02d" % (t // 60 % 24, t % 60))
EOF
MSYS_NO_PATHCONV=1 "$ADB" push "$(cygpath -w "$S/alarmsets.db")" /data/local/tmp/alarmsets.db >/dev/null
MSYS_NO_PATHCONV=1 "$ADB" shell run-as $P sh -c "'rm -f $D/alarmsets.db-wal $D/alarmsets.db-shm; cp /data/local/tmp/alarmsets.db $D/alarmsets.db'"
"$ADB" shell am start -n $P/.MainActivity >/dev/null
