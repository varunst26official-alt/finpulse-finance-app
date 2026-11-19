package app.lifeos.commandcentre;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.util.Log;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "GoogleDriveAuth")
public class GoogleDriveAuthPlugin extends Plugin {
    private static final String TAG = "GoogleDriveAuthPlugin";

    @PluginMethod
    public void checkEnvironment(PluginCall call) {
        try {
            PackageManager pm = getContext().getPackageManager();
            boolean hasPlayServices = false;
            try {
                pm.getPackageInfo("com.google.android.gms", 0);
                hasPlayServices = true;
            } catch (PackageManager.NameNotFoundException ignored) {
                hasPlayServices = false;
            }

            int accountCount = 0;
            String suggestedEmail = null;
            try {
                AccountManager am = AccountManager.get(getContext());
                Account[] accounts = am.getAccountsByType("com.google");
                accountCount = accounts != null ? accounts.length : 0;
                if (accountCount > 0 && accounts[0].name != null) {
                    suggestedEmail = accounts[0].name;
                }
            } catch (SecurityException se) {
                Log.w(TAG, "AccountManager read skipped (permission not granted)", se);
            }

            JSObject ret = new JSObject();
            ret.put("hasGooglePlayServices", hasPlayServices);
            ret.put("deviceAccountCount", accountCount);
            if (suggestedEmail != null) {
                ret.put("suggestedEmail", suggestedEmail);
            }
            call.resolve(ret);
        } catch (Exception e) {
            Log.e(TAG, "checkEnvironment failed", e);
            call.reject("Failed to inspect Google environment: " + e.getMessage(), e);
        }
    }

    @PluginMethod
    public void openOAuthBrowser(PluginCall call) {
        String authUrl = call.getString("authUrl");
        if (authUrl == null || authUrl.isEmpty()) {
            call.reject("authUrl is required");
            return;
        }
        try {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(authUrl));
            browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(browserIntent);

            JSObject ret = new JSObject();
            ret.put("launched", true);
            call.resolve(ret);
        } catch (Exception e) {
            Log.e(TAG, "openOAuthBrowser failed", e);
            call.reject("Failed to launch browser for Google OAuth: " + e.getMessage(), e);
        }
    }
}
