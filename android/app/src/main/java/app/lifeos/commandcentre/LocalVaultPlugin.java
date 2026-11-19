package app.lifeos.commandcentre;

import android.os.Environment;
import android.util.Log;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

@CapacitorPlugin(name = "LocalVault")
public class LocalVaultPlugin extends Plugin {
    private static final String TAG = "LocalVaultPlugin";
    private static final String VAULT_DIR = "quantra_vaults";

    private File getVaultFile(String key) {
        String safeKey = key.replaceAll("[^a-zA-Z0-9_-]", "_");
        File dir = new File(getContext().getFilesDir(), VAULT_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new File(dir, safeKey + ".json");
    }

    @PluginMethod
    public void writeVault(PluginCall call) {
        String key = call.getString("key");
        String data = call.getString("data");
        if (key == null || data == null) {
            call.reject("key and data are required");
            return;
        }
        try {
            File file = getVaultFile(key);
            try (FileOutputStream fos = new FileOutputStream(file, false)) {
                fos.write(data.getBytes(StandardCharsets.UTF_8));
            }
            JSObject ret = new JSObject();
            ret.put("success", true);
            ret.put("path", file.getAbsolutePath());
            ret.put("sizeBytes", file.length());
            call.resolve(ret);
        } catch (Exception e) {
            Log.e(TAG, "writeVault failed", e);
            call.reject("Failed to write vault: " + e.getMessage(), e);
        }
    }

    @PluginMethod
    public void readVault(PluginCall call) {
        String key = call.getString("key");
        if (key == null) {
            call.reject("key is required");
            return;
        }
        try {
            File file = getVaultFile(key);
            if (!file.exists()) {
                JSObject ret = new JSObject();
                ret.put("exists", false);
                call.resolve(ret);
                return;
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)
            )) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
            JSObject ret = new JSObject();
            ret.put("exists", true);
            ret.put("data", sb.toString().trim());
            ret.put("sizeBytes", file.length());
            ret.put("updatedAt", file.lastModified());
            call.resolve(ret);
        } catch (Exception e) {
            Log.e(TAG, "readVault failed", e);
            call.reject("Failed to read vault: " + e.getMessage(), e);
        }
    }

    @PluginMethod
    public void deleteVault(PluginCall call) {
        String key = call.getString("key");
        if (key == null) {
            call.reject("key is required");
            return;
        }
        try {
            File file = getVaultFile(key);
            boolean deleted = !file.exists() || file.delete();
            JSObject ret = new JSObject();
            ret.put("deleted", deleted);
            call.resolve(ret);
        } catch (Exception e) {
            Log.e(TAG, "deleteVault failed", e);
            call.reject("Failed to delete vault: " + e.getMessage(), e);
        }
    }

    @PluginMethod
    public void statVault(PluginCall call) {
        String key = call.getString("key");
        if (key == null) {
            call.reject("key is required");
            return;
        }
        try {
            File file = getVaultFile(key);
            JSObject ret = new JSObject();
            ret.put("exists", file.exists());
            ret.put("path", file.getAbsolutePath());
            ret.put("sizeBytes", file.exists() ? file.length() : 0);
            ret.put("updatedAt", file.exists() ? file.lastModified() : 0);
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("Failed to stat vault: " + e.getMessage(), e);
        }
    }

    @PluginMethod
    public void exportBackup(PluginCall call) {
        String fileName = call.getString("fileName");
        String data = call.getString("data");
        if (fileName == null || data == null) {
            call.reject("fileName and data are required");
            return;
        }
        try {
            File baseDir = getContext().getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
            if (baseDir == null) {
                baseDir = getContext().getFilesDir();
            }
            File backupDir = new File(baseDir, "QuantraBackups");
            if (!backupDir.exists()) {
                backupDir.mkdirs();
            }
            File outFile = new File(backupDir, fileName);
            try (FileOutputStream fos = new FileOutputStream(outFile, false)) {
                fos.write(data.getBytes(StandardCharsets.UTF_8));
            }
            JSObject ret = new JSObject();
            ret.put("success", true);
            ret.put("path", outFile.getAbsolutePath());
            call.resolve(ret);
        } catch (Exception e) {
            Log.e(TAG, "exportBackup failed", e);
            call.reject("Failed to export backup: " + e.getMessage(), e);
        }
    }
}
