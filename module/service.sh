#!/system/bin/sh
D=${0%/*}; L=/data/local/tmp/nopairip.log; PK=io.github.ibralyam.nopairip
l() { echo "$(date '+%m-%d %H:%M:%S') $*" >> $L; }
until [ "$(getprop sys.boot_completed)" = 1 ]; do sleep 3; done
sleep 5
l "boot sdk=$(getprop ro.build.version.sdk) gms=$(pm list packages com.google.android.gms 2>/dev/null | wc -l)"
WV=$(sed -n 's/^versionCode=//p' $D/module.prop)
IV=$(dumpsys package $PK 2>/dev/null | sed -n 's/.*versionCode=\([0-9]*\).*/\1/p' | head -n1)
if [ -z "$IV" ] || [ "$IV" -lt "$WV" ]; then
  cp $D/nopairip.apk /data/local/tmp/nopairip.apk && chmod 644 /data/local/tmp/nopairip.apk
  O=$(pm install -r /data/local/tmp/nopairip.apk 2>&1); l "install: $O"
  rm -f /data/local/tmp/nopairip.apk
else
  l "apk up-to-date ($IV)"
fi
[ -f /data/adb/lspd/config/modules_config.db ] && l "lsposed db found" || l "lsposed db NOT found"
