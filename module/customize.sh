#!/system/bin/sh
ui_print ""
ui_print '  _   _       ____             _    ___ ____'
ui_print ' | \ | | ___ |  _ \ __ _ _ __ (_)  |_ _|  _ \'
ui_print ' |  \| |/ _ \| |_) / _` | __|| |   | || |_) |'
ui_print ' | |\  | (_) |  __/ (_| | |  | |   | ||  __/'
ui_print ' |_| \_|\___/|_|   \__,_|_|  |_|  |___|_|'
ui_print '            N o P a i r I P   v1.0.0'
ui_print '  by @ibralyam'
ui_print ""
[ "$API" -ge 30 ] || abort "! Android 11+ only (API $API)"
[ -f $MODPATH/nopairip.apk ] || abort "! apk missing, redownload"
rm -rf $MODPATH/META-INF
set_perm_recursive $MODPATH 0 0 0755 0644
for f in service.sh scope.sh report.sh action.sh uninstall.sh; do
  set_perm $MODPATH/$f 0 0 0755
done
ui_print "- Reboot. APK terpasang otomatis."
ui_print "- Lalu LSPosed > Modul > aktifkan NoPairIP."
ui_print "- Log: /data/local/tmp/nopairip.log"
