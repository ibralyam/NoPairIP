#!/system/bin/sh
PK=io.github.ibralyam.nopairip
echo "== NoPairIP report =="
echo "android $(getprop ro.build.version.release) sdk $(getprop ro.build.version.sdk) $(getprop ro.product.device)"
for g in com.google.android.gms com.android.vending; do
  pm list packages $g | grep -q "package:$g$" && echo "$g: ada" || echo "$g: TIDAK ADA"
done
pm list packages $PK | grep -q "package:$PK$" && echo "apk: terpasang" || echo "apk: BELUM terpasang (reboot / lihat /data/local/tmp/nopairip.log)"
[ -d /data/adb/lspd ] && echo "lsposed: ada" || echo "lsposed: TIDAK ADA (wajib)"
DB=/data/adb/lspd/config/modules_config.db
SQ=
for s in sqlite3 /system/bin/sqlite3; do
  command -v $s >/dev/null 2>&1 && SQ=$s
done
[ -n "$SQ" ] && [ -f $DB ] && {
  echo "-- modul/scope di LSPosed:"
  $SQ $DB "SELECT m.module_pkg_name,m.enabled,s.app_pkg_name FROM modules m LEFT JOIN scope s ON s.mid=m.mid WHERE m.module_pkg_name='$PK';"
}
echo "-- kandidat (app user dgn meta-data GMS):"
C=
for p in $(pm list packages -3 | cut -d: -f2); do
  dumpsys package $p 2>/dev/null | grep -q 'com.google.android.gms.version' && {
    echo "  $p"
    C="$C $p"
  }
done
echo "-- terapkan: su -c sh ${0%/*}/scope.sh$C"
echo "-- log: tail /data/local/tmp/nopairip.log"
