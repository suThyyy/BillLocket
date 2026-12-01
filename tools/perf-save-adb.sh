#!/usr/bin/env bash
# Đo "bấm Lưu→chi tiết" CŨ/MỚI bằng uiautomator (ổn định hơn perf-save.ps1). Chạy bằng Git Bash:
#   bash tools/perf-save-adb.sh old 7 docs/assets/perf/rmx3370-dot2/save-old.csv
# usage: save_bench.sh old|new rounds outfile
export MSYS_NO_PATHCONV=1
A="$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
MODE=$1; ROUNDS=${2:-7}; OUT=$3
FLAG=false; [ "$MODE" = new ] && FLAG=true
dump() { "$A" shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; "$A" shell cat /sdcard/ui.xml; }
# find center of node whose attr equals value; retries
find_node() {
  local attr=$1 val=$2 i
  for i in 1 2 3 4 5 6; do
    local b
    b=$(dump | grep -o "$attr=\"$val\"[^>]*bounds=\"\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]\"" | head -1 | grep -o '\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]')
    if [ -n "$b" ]; then
      echo "$b" | sed 's/\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]/\1 \2 \3 \4/' | awk '{print int(($1+$3)/2), int(($2+$4)/2)}'
      return 0
    fi
    sleep 0.7
  done
  return 1
}
tap_node() { local p; p=$(find_node "$1" "$2") || { echo "  !! không thấy $2" >&2; return 1; }; "$A" shell input tap $p; }

"$A" shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez save $FLAG >/dev/null
echo "mode,round,save_ms,widget_ms,widgets" > "$OUT"
for r in $(seq 1 "$ROUNDS"); do
  "$A" shell am force-stop com.billlocket.app
  "$A" shell am start -n com.billlocket.app/.MainActivity >/dev/null; sleep 3
  tap_node content-desc "Ghi lại" || continue; sleep 1.5
  tap_node text "Bỏ qua ảnh" || continue; sleep 4.5
  tap_node text "0" || continue; sleep 0.4
  "$A" shell input text 50000; sleep 0.5
  "$A" shell input keyevent KEYCODE_BACK; sleep 0.8
  p=$(find_node content-desc "Lưu giao dịch") || continue
  "$A" logcat -c
  "$A" shell input tap $p
  sleep 3
  LOG=$("$A" logcat -d -s PerfStats:I)
  s=$(echo "$LOG" | grep -o 'bấm Lưu→chi tiết mode=[^ ]* ms=[0-9]*' | grep -o 'ms=[0-9]*' | cut -d= -f2 | tail -1)
  w=$(echo "$LOG" | grep -o 'làm mới widget mode=[^ ]* ms=[0-9]* rows=[0-9]*' | tail -1)
  wm=$(echo "$w" | grep -o 'ms=[0-9]*' | cut -d= -f2); wr=$(echo "$w" | grep -o 'rows=[0-9]*' | cut -d= -f2)
  echo "$MODE,$r,$s,$wm,$wr" | tee -a "$OUT"
  tap_node content-desc "Xóa giao dịch?" && sleep 0.8 && tap_node text "Xóa"
  sleep 5
done
"$A" shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez save true >/dev/null
