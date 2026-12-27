package io.github.ibralyam.nopairip;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {
    static final String MOD = "/data/adb/modules/nopairip/scope.sh";
    final List<CheckBox> boxes = new ArrayList<>();

    boolean active() { return false; }

    int dp(int v) {
        return (int) TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView sv = new ScrollView(this);
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(dp(16), dp(16), dp(16), dp(16));
        sv.addView(ll);

        ll.addView(tv("NoPairIP", 24, true));
        ll.addView(tv(active()
            ? "Status: active (module loaded by LSPosed)"
            : "Status: inactive. Enable NoPairIP in LSPosed, select target apps in Scope, then force stop the app.",
            15, true));
        ll.addView(tv("Hook: LicenseClient, LicenseActivity, LicenseResponseHelper, LicenseContentProvider, "
            + "SignatureCheck, VMRunner, StartupLauncher, and GMS availability checks. "
            + "Play Integrity and billing are not spoofed.", 13, false));

        ll.addView(tv("Candidate apps (declare GMS metadata, GMS not installed):", 15, true));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        ll.addView(list);

        final PackageManager pm = getPackageManager();
        boolean hasGms;
        try { pm.getPackageInfo("com.google.android.gms", 0); hasGms = true; }
        catch (Throwable t) { hasGms = false; }
        if (hasGms) ll.addView(tv("GMS detected on this device. This module is for ROMs without Play Services.", 13, false));

        List<ApplicationInfo> apps = pm.getInstalledApplications(128);
        Collections.sort(apps, new Comparator<ApplicationInfo>() {
            @Override public int compare(ApplicationInfo a, ApplicationInfo b) {
                return pm.getApplicationLabel(a).toString()
                    .compareToIgnoreCase(pm.getApplicationLabel(b).toString());
            }
        });

        int count = 0;
        for (ApplicationInfo ai : apps) {
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
            if (ai.packageName.equals(getPackageName())) continue;
            if (ai.metaData == null || !ai.metaData.containsKey("com.google.android.gms.version")) continue;
            CheckBox cb = new CheckBox(this);
            cb.setText(pm.getApplicationLabel(ai) + "\n" + ai.packageName);
            cb.setTag(ai.packageName);
            cb.setChecked(true);
            list.addView(cb);
            boxes.add(cb);
            count++;
        }
        if (count == 0) list.addView(tv("None.", 13, false));

        Button copy = new Button(this);
        copy.setText("Copy package list");
        copy.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                    .setPrimaryClip(ClipData.newPlainText("pkgs", sel()));
                Toast.makeText(MainActivity.this, "Copied", Toast.LENGTH_SHORT).show();
            }
        });
        Button apply = new Button(this);
        apply.setText("Apply LSPosed scope (root)");
        apply.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { root(); }
        });
        ll.addView(copy);
        ll.addView(apply);
        ll.addView(tv("Manual scope: LSPosed > Modules > NoPairIP > select apps. Then force stop each app.", 12, false));

        setContentView(sv);
    }

    String sel() {
        StringBuilder sb = new StringBuilder();
        for (CheckBox cb : boxes) if (cb.isChecked()) sb.append(cb.getTag()).append('\n');
        return sb.toString();
    }

    void root() {
        final String pkgs = sel().trim().replace('\n', ' ');
        if (pkgs.isEmpty()) {
            Toast.makeText(this, "No packages selected", Toast.LENGTH_SHORT).show();
            return;
        }
        new Thread(new Runnable() {
            @Override public void run() {
                String out;
                try {
                    Process p = Runtime.getRuntime().exec(new String[]{
                        "su", "-c", "sh " + MOD + " " + pkgs
                    });
                    BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line).append('\n');
                    p.waitFor();
                    out = sb.toString().trim();
                    if (out.isEmpty()) out = "done";
                } catch (Throwable t) {
                    out = "Root denied. Allow su for NoPairIP in your root manager.";
                }
                final String msg = out;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    TextView tv(String s, int size, boolean bold) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(size);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setPadding(0, dp(6), 0, dp(6));
        return v;
    }
}
