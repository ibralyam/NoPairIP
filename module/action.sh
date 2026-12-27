#!/system/bin/sh
sh ${0%/*}/report.sh 2>&1 | tee /data/local/tmp/nopairip_report.txt
echo "disimpan: /data/local/tmp/nopairip_report.txt"
