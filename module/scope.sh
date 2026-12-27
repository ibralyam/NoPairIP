#!/system/bin/sh
PK=io.github.ibralyam.nopairip; DB=/data/adb/lspd/config/modules_config.db
[ $# -gt 0 ] || { echo "usage: scope.sh pkg [pkg...]"; exit 1; }
[ -f $DB ] || { echo "LSPosed DB tidak ada"; exit 1; }
SQ=
for s in sqlite3 /system/bin/sqlite3 /data/adb/ksu/bin/sqlite3 /data/adb/magisk/sqlite3; do
  command -v $s >/dev/null 2>&1 && { SQ=$s; break; }
done
if [ -z "$SQ" ]; then
  echo "sqlite3 tidak ada. Scope manual di LSPosed:"
  for p in "$@"; do echo "  $p"; done
  exit 2
fi
AP=$(pm path $PK 2>/dev/null | head -n1 | cut -d: -f2)
[ -n "$AP" ] || { echo "APK belum terpasang"; exit 1; }
Q="INSERT OR IGNORE INTO modules(module_pkg_name,apk_path,enabled) VALUES('$PK','$AP',1);UPDATE modules SET enabled=1,apk_path='$AP' WHERE module_pkg_name='$PK';"
for p in "$@"; do
  case $p in *[!A-Za-z0-9._]*) continue ;; esac
  Q="$Q INSERT OR IGNORE INTO scope(mid,app_pkg_name,user_id) SELECT mid,'$p',0 FROM modules WHERE module_pkg_name='$PK';"
done
$SQ $DB "$Q" && echo "OK $# app. Reboot agar LSPosed memuat." || echo "gagal tulis DB"
