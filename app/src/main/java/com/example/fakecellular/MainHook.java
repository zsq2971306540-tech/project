package com.example.fakecellular;

import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.wifi.WifiManager;
import android.telephony.TelephonyManager;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        XposedBridge.log("[FakeCellular] Loaded in: " + lpparam.packageName);

        // 1. 新版 API：NetworkCapabilities.hasTransport()
        try {
            XposedHelpers.findAndHookMethod(
                    NetworkCapabilities.class,
                    "hasTransport",
                    int.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            int transport = (int) param.args[0];
                            if (transport == NetworkCapabilities.TRANSPORT_WIFI) {
                                param.setResult(false);
                            } else if (transport == NetworkCapabilities.TRANSPORT_CELLULAR) {
                                param.setResult(true);
                            }
                        }
                    }
            );
        } catch (Throwable ignored) {}

        // 2. 按流量计费标记
        try {
            XposedHelpers.findAndHookMethod(
                    ConnectivityManager.class,
                    "isActiveNetworkMetered",
                    XC_MethodReplacement.returnConstant(true)
            );
        } catch (Throwable ignored) {}

        // 3. 旧版 API：NetworkInfo
        try {
            XposedHelpers.findAndHookMethod(NetworkInfo.class, "getType",
                    XC_MethodReplacement.returnConstant(ConnectivityManager.TYPE_MOBILE));
            XposedHelpers.findAndHookMethod(NetworkInfo.class, "getTypeName",
                    XC_MethodReplacement.returnConstant("MOBILE"));
            XposedHelpers.findAndHookMethod(NetworkInfo.class, "getSubtype",
                    XC_MethodReplacement.returnConstant(TelephonyManager.NETWORK_TYPE_LTE));
            XposedHelpers.findAndHookMethod(NetworkInfo.class, "getSubtypeName",
                    XC_MethodReplacement.returnConstant("LTE"));
        } catch (Throwable ignored) {}

        // 4. 隐藏 Wi-Fi 开关状态
        try {
            XposedHelpers.findAndHookMethod(WifiManager.class, "isWifiEnabled",
                    XC_MethodReplacement.returnConstant(false));
        } catch (Throwable ignored) {}

        // 5. 模拟 SIM 卡就绪与 4G/LTE 状态（针对模拟器无基站环境）
        try {
            XposedHelpers.findAndHookMethod(TelephonyManager.class, "getSimState",
                    XC_MethodReplacement.returnConstant(TelephonyManager.SIM_STATE_READY));
            XposedHelpers.findAndHookMethod(TelephonyManager.class, "getNetworkType",
                    XC_MethodReplacement.returnConstant(TelephonyManager.NETWORK_TYPE_LTE));
            XposedHelpers.findAndHookMethod(TelephonyManager.class, "getDataNetworkType",
                    XC_MethodReplacement.returnConstant(TelephonyManager.NETWORK_TYPE_LTE));
            XposedHelpers.findAndHookMethod(TelephonyManager.class, "getDataState",
                    XC_MethodReplacement.returnConstant(TelephonyManager.DATA_CONNECTED));
        } catch (Throwable ignored) {}
    }
}
