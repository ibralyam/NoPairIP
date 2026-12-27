package io.github.ibralyam.nopairip;

import android.content.Context;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class Hook implements IXposedHookLoadPackage {

    static final String GMS  = "com.google.android.gms";
    static final String VEND = "com.android.vending";
    static final String SELF = "io.github.ibralyam.nopairip";
    static String PK = "?";
    static int sc = 0;
    static ClassLoader CL;

    // toggle agresif: matikan kalau ada app VM-heavy yang crash setelah modul aktif
    static final boolean HOOK_VM_LAYER = true;
    static final boolean HOOK_SIGNATURE = true;

    static void d(String msg) {
        XposedBridge.log("NoPairIP[" + PK + "] " + msg);
    }

    static String simple(String s) {
        int i = s.lastIndexOf('.');
        return i < 0 ? s : s.substring(i + 1);
    }

    static String st() {
        int n = sc++;
        return n >= 6 ? "" : "\n" + android.util.Log.getStackTraceString(new Throwable());
    }

    static boolean fromPairip() {
        for (StackTraceElement e : Thread.currentThread().getStackTrace()) {
            if (e.getClassName().startsWith("com.pairip.")) return true;
        }
        return false;
    }

    static boolean fake(Object p) {
        return GMS.equals(p) || VEND.equals(p);
    }

    // mode: 0=null/void, 1=true, 2=false, 3=zero(int)
    static void hookOne(String cls, String method, int mode) {
        Class<?> c = XposedHelpers.findClassIfExists(cls, CL);
        if (c == null) return;
        try {
            int n = XposedBridge.hookAllMethods(c, method, new XC_MethodReplacement() {
                @Override protected Object replaceHookedMethod(MethodHookParam p) {
                    d("bypass " + simple(cls) + "." + method);
                    switch (mode) {
                        case 1: return Boolean.TRUE;
                        case 2: return Boolean.FALSE;
                        case 3: return Integer.valueOf(0);
                        default: return null;
                    }
                }
            }).size();
            if (n > 0) d("hooked " + simple(cls) + "." + method + " x" + n);
        } catch (Throwable t) {
            d("hook fail " + cls + "." + method + ": " + t);
        }
    }

    static void hookVoid(String cls, String... ms) {
        for (String m : ms) hookOne(cls, m, 0);
    }
    static void hookTrue(String cls, String... ms) {
        for (String m : ms) hookOne(cls, m, 1);
    }
    static void hookFalse(String cls, String... ms) {
        for (String m : ms) hookOne(cls, m, 2);
    }
    static void hookZero(String cls, String... ms) {
        for (String m : ms) hookOne(cls, m, 3);
    }

    static void hookLog(String cls, String... ms) {
        Class<?> c = XposedHelpers.findClassIfExists(cls, CL);
        if (c == null) return;
        for (String m : ms) {
            try {
                int n = XposedBridge.hookAllMethods(c, m, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        d("called " + simple(cls) + "." + m);
                    }
                }).size();
                if (n > 0) d("log " + simple(cls) + "." + m + " x" + n);
            } catch (Throwable t) {
                d("log fail " + cls + "." + m + ": " + t);
            }
        }
    }

    static android.content.pm.ApplicationInfo fai(String pkg) {
        android.content.pm.ApplicationInfo ai = new android.content.pm.ApplicationInfo();
        ai.packageName = pkg;
        ai.enabled = true;
        ai.uid = 10000;
        ai.flags = 8388613;
        ai.processName = pkg;
        ai.targetSdkVersion = 34;
        ai.minSdkVersion = 21;
        String p = "/system/priv-app/" + pkg + "/" + pkg + ".apk";
        ai.publicSourceDir = p;
        ai.sourceDir = p;
        ai.dataDir = "/data/user/0/" + pkg;
        ai.nativeLibraryDir = "/system/lib64";
        return ai;
    }

    static android.content.pm.PackageInfo fpi(String pkg) {
        android.content.pm.PackageInfo pi = new android.content.pm.PackageInfo();
        pi.packageName = pkg;
        boolean isGms = GMS.equals(pkg);
        pi.versionName = isGms ? "24.40.13 (190400-000000000)" : "41.0.0-31 [0] [PR] 0";
        pi.setLongVersionCode(isGms ? 244013000L : 84100000L);
        pi.firstInstallTime = 1L;
        pi.lastUpdateTime = 1L;
        pi.applicationInfo = fai(pkg);
        return pi;
    }

    // ---------- GMS layer ----------

    static void avail() {
        String[] classes = {
            "com.google.android.gms.common.GoogleApiAvailability",
            "com.google.android.gms.common.GoogleApiAvailabilityLight",
            "com.google.android.gms.common.GooglePlayServicesUtil",
            "com.google.android.gms.common.GooglePlayServicesUtilLight"
        };
        for (String name : classes) {
            Class<?> c = XposedHelpers.findClassIfExists(name, CL);
            d("class " + simple(name) + (c != null ? " present" : " absent"));
            if (c == null) continue;
            try {
                XposedBridge.hookAllMethods(c, "isGooglePlayServicesAvailable", new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        Object r = p.getResult();
                        if (r instanceof Integer && (Integer) r != 0) p.setResult(0);
                    }
                });
                hookFalse(name, "isUserResolvableError", "isUserRecoverableError",
                    "showErrorDialogFragment", "showErrorNotification");
                hookOne(name, "getErrorDialog", 0);
                hookOne(name, "getErrorResolutionIntent", 0);
                hookOne(name, "getErrorResolutionPendingIntent", 0);
                XposedBridge.hookAllMethods(c, "makeGooglePlayServicesAvailable", new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        try {
                            Class<?> tasks = p.thisObject.getClass().getClassLoader()
                                .loadClass("com.google.android.gms.tasks.Tasks");
                            p.setResult(XposedHelpers.callStaticMethod(tasks, "forResult", 0));
                        } catch (Throwable ignore) {}
                    }
                });
            } catch (Throwable t) { d(name + ": " + t); }
        }
    }

    static void pm() {
        try {
            Class<?> apm = Class.forName("android.app.ApplicationPackageManager");
            XposedBridge.hookAllMethods(apm, "getPackageInfoAsUser", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (p.args.length > 0 && fake(p.args[0])) {
                        if (p.hasThrowable()) p.setResult(fpi((String) p.args[0]));
                    }
                }
            });
            XposedBridge.hookAllMethods(apm, "getApplicationInfoAsUser", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (p.args.length > 0 && fake(p.args[0])) {
                        if (p.hasThrowable()) p.setResult(fai((String) p.args[0]));
                    }
                }
            });
            XposedBridge.hookAllMethods(apm, "getApplicationEnabledSetting", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (p.hasThrowable() && p.args.length > 0 && fake(p.args[0])) p.setResult(1);
                }
            });
        } catch (Throwable t) { d("pm fail " + t); }
    }

    // ---------- PairIP comprehensive ----------

    static void hookLicenseClient(String cls) {
        hookVoid(cls,
            "checkLicense", "initializeLicenseCheck",
            "bindToLicensingService", "connectToLicensingService",
            "retryOrThrow", "handleError",
            "processResponse", "populateInputDataForLicenseCheckV2",
            "populateInputDataForReportAutoVerifiedLicense",
            "reportSuccessfulLicenseCheck", "onServiceConnected",
            "onServiceDisconnected", "scheduleAppShutdown",
            "startErrorDialogActivity", "startPaywallActivity",
            "scheduleRepeatedLicenseCheck", "handleTrialEnd",
            "unbindFromLicensingService");
        hookTrue(cls, "performLocalInstallerCheck", "isLocalCheckPassed", "isForeground");
    }

    static void hookLicenseActivity(String cls) {
        hookVoid(cls,
            "showErrorDialog", "showPaywallAndCloseApp",
            "closeApp", "exitApp", "closeAllTasks",
            "logAndShowErrorDialog");
    }

    static void hookLicenseResponse(String helper, String validator) {
        hookVoid(helper, "validateResponse", "verifySignature", "base64ToJson");
        hookOne(helper, "getRepeatedCheckMetadata", 0);
        hookVoid(validator, "validateResponse");
    }

    static void hookVMRunner() {
        if (!HOOK_VM_LAYER) return;
        hookVoid("com.pairip.StartupLauncher", "launch");
        hookOne("com.pairip.VMRunner", "invoke", 0);
        hookOne("com.pairip.VMRunner", "decrypt", 0);
        hookOne("com.pairip.VMRunner", "createInvokeRunnable", 0);
        hookOne("com.pairip.VMRunner", "getVmByteCode", 0);
        hookOne("com.pairip.VMRunner", "readByteCode", 0);
        hookVoid("com.pairip.VMRunner", "setContext");
    }

    static void hookSignature() {
        if (!HOOK_SIGNATURE) return;
        hookVoid("com.pairip.SignatureCheck", "verifyIntegrity");
        hookTrue("com.pairip.SignatureCheck", "verifySignatureMatches");
    }

    static void hookSystemExit() {
        try {
            XposedHelpers.findAndHookMethod(System.class, "exit", int.class, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (fromPairip()) {
                        d("block System.exit");
                        p.setResult(null);
                    }
                }
            });
        } catch (Throwable t) { d("System.exit fail " + t); }

        try {
            XposedHelpers.findAndHookMethod(Runtime.class, "exit", int.class, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (fromPairip()) {
                        d("block Runtime.exit");
                        p.setResult(null);
                    }
                }
            });
        } catch (Throwable t) { d("Runtime.exit fail " + t); }
    }

    static void hookNativeLoad() {
        try {
            XposedHelpers.findAndHookMethod(System.class, "loadLibrary", String.class, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if ("pairipcore".equals(p.args[0])) {
                        d("block System.loadLibrary(pairipcore)");
                        p.setResult(null);
                    }
                }
            });
        } catch (Throwable t) { d("loadLibrary fail " + t); }

        try {
            XposedHelpers.findAndHookMethod(Runtime.class, "loadLibrary", String.class, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if ("pairipcore".equals(p.args[0])) {
                        d("block Runtime.loadLibrary(pairipcore)");
                        p.setResult(null);
                    }
                }
            });
        } catch (Throwable t) { d("Runtime.loadLibrary fail " + t); }

        try {
            XposedHelpers.findAndHookMethod(System.class, "load", String.class, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    String path = String.valueOf(p.args[0]);
                    if (path.endsWith("libpairipcore.so")) {
                        d("block System.load(" + path + ")");
                        p.setResult(null);
                    }
                }
            });
        } catch (Throwable t) { d("System.load fail " + t); }
    }

    static void pairipComprehensive() {
        hookSignature();

        hookLicenseClient("com.pairip.licensecheck.LicenseClient");
        hookLicenseClient("com.pairip.licensecheck3.LicenseClientV3");

        hookLicenseActivity("com.pairip.licensecheck.LicenseActivity");
        hookLicenseActivity("com.pairip.licensecheck3.LicenseActivity");

        hookLicenseResponse(
            "com.pairip.licensecheck.LicenseResponseHelper",
            "com.pairip.licensecheck.ResponseValidator");
        hookLicenseResponse(
            "com.pairip.licensecheck3.LicenseResponseHelper",
            "com.pairip.licensecheck3.ResponseValidator");

        hookTrue("com.pairip.licensecheck.LicenseContentProvider", "onCreate");
        hookTrue("com.pairip.licensecheck3.LicenseContentProvider", "onCreate");

        // log-only untuk entry point yang gak boleh di-no-op total
        hookLog("com.pairip.application.Application", "attachBaseContext");
        hookLog("com.pairip.InitContextProvider", "tryToCreateContextForBindingApp");

        hookVMRunner();
        hookSystemExit();
        hookNativeLoad();
    }

    static void diag() {
        String[] deps = {
            "com.pairip.licensecheck.LicenseClient",
            "com.pairip.licensecheck.LicenseActivity",
            "com.pairip.licensecheck.LicenseResponseHelper",
            "com.pairip.licensecheck.LicenseContentProvider",
            "com.pairip.SignatureCheck",
            "com.pairip.VMRunner",
            "com.pairip.StartupLauncher",
            "com.pairip.InitContextProvider",
            "com.pairip.licensecheck3.LicenseClientV3",
            "com.google.android.play.core.integrity.IntegrityManagerFactory",
            "com.android.billingclient.api.BillingClient"
        };
        for (String name : deps) {
            d("dep " + simple(name) + (XposedHelpers.findClassIfExists(name, CL) != null ? " YES" : " no"));
        }
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        String pkg = lpparam.packageName;

        if (SELF.equals(pkg)) {
            Class<?> act = XposedHelpers.findClassIfExists(
                SELF + ".MainActivity", lpparam.classLoader);
            if (act != null) {
                XposedBridge.hookAllMethods(act, "active", new XC_MethodHook() {
                    @Override protected void afterHookedMethod(MethodHookParam p) {
                        p.setResult(Boolean.TRUE);
                    }
                });
            }
            return;
        }

        if (GMS.equals(pkg) || VEND.equals(pkg) || "android".equals(pkg)) return;

        PK = pkg;
        CL = lpparam.classLoader;
        d("loaded");
        avail();
        pm();
        diag();
        pairipComprehensive();
    }
}
