#!/system/bin/sh
# Chạy RepositoryQueryTimingTest trên máy, mỗi mức N một tiến trình riêng.
# Android 13 đóng băng tiến trình nền (cgroup.freeze), nên trong lúc đo phải giữ app ở tiền cảnh
# (mở MainActivity trong cùng tiến trình được instrument) và giữ màn hình sáng.
# Chạy: adb push tools/perf-s8-device.sh /data/local/tmp/ &&
#   adb shell "nohup sh /data/local/tmp/perf-s8-device.sh > /sdcard/Download/s8-run.txt 2>&1 &"
OUT=/sdcard/Download/s8
mkdir -p $OUT
for N in ${SIZES:-1000 10000 20000 50000}; do
  am force-stop com.billlocket.app
  echo "=== N=$N start $(date +%T)"
  am instrument -w -e class com.billlocket.app.perf.RepositoryQueryTimingTest \
    -e perfTiming true -e perfSizes $N \
    com.billlocket.app.test/androidx.test.runner.AndroidJUnitRunner > $OUT/instrument-$N.txt 2>&1 &
  IPID=$!
  sleep 3
  am start -n com.billlocket.app/.MainActivity > /dev/null 2>&1
  T=0
  while kill -0 $IPID 2>/dev/null; do
    sleep 20; T=$((T + 20))
    input keyevent KEYCODE_WAKEUP
    am start -n com.billlocket.app/.MainActivity > /dev/null 2>&1
    if [ $T -ge 2400 ]; then echo "=== N=$N timeout"; kill $IPID; fi
  done
  wait $IPID
  echo "=== N=$N exit $? $(date +%T)"
  cp /sdcard/Android/data/com.billlocket.app/files/perf/repository_timing.csv $OUT/timing-$N.csv 2>/dev/null
done
input keyevent KEYCODE_HOME
echo "ALL DONE $(date +%T)"
