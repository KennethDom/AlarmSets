ADB="$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
for i in $(seq 1 120); do
  "$ADB" shell dumpsys activity activities | grep -q "topResumedActivity=.*RingActivity" && exit 0
  "$ADB" shell dumpsys activity services com.app.alarmsets | grep -q "RingingService" && "$ADB" shell am start -n com.app.alarmsets/.MainActivity >/dev/null 2>&1
  sleep 1
done
