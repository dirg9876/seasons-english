package io.github.dirg9876.seasonsenglish;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class Updates {
    static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    static final String REPO_URL = "https://github.com/dirg9876/seasons-english";
    static final String APK_NAME = "seasons-english.apk";

    static final class Release {
        final String versionName;
        final int versionCode;
        final long size;
        final String sha256;

        Release(JSONObject metadata) throws Exception {
            versionName = metadata.getString("versionName");
            versionCode = metadata.getInt("versionCode");
            size = metadata.getLong("size");
            sha256 = metadata.getString("sha256");
            if (!versionName.matches("[0-9]+\\.[0-9]+\\.[0-9]+") || versionCode < 1
                    || size < 1 || !sha256.matches("[0-9a-f]{64}")) {
                throw new IOException("Invalid update metadata");
            }
        }
    }

    static Release latest() throws Exception {
        String nonce = "?check=" + System.currentTimeMillis();
        String tag = null;
        try {
            JSONObject info = readJson(new URL(
                    "https://api.github.com/repos/dirg9876/seasons-english/releases/latest" + nonce),
                    262144);
            String candidate = info.getString("tag_name");
            if (!candidate.matches("v[0-9]+\\.[0-9]+\\.[0-9]+")) {
                throw new IOException("Invalid release tag");
            }
            tag = candidate;
        } catch (Exception e) {
            android.util.Log.w("SeasonsUpdates", "Release API unavailable; using direct metadata", e);
        }
        String path = tag == null ? "/releases/latest/download/update.json"
                : "/releases/download/" + tag + "/update.json";
        Release release = new Release(readJson(new URL(REPO_URL + path + nonce), 8192));
        if (tag != null && !tag.equals("v" + release.versionName)) {
            throw new IOException("Release tag does not match update metadata");
        }
        return release;
    }

    private static JSONObject readJson(URL url, int maxBytes) throws Exception {
        HttpURLConnection connection = open(url);
        try (InputStream input = connection.getInputStream()) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (output.size() + count > maxBytes) throw new IOException("Invalid response size");
                output.write(buffer, 0, count);
            }
            return new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
        } finally {
            connection.disconnect();
        }
    }

    static void download(Context context, Release release) throws Exception {
        URL url = new URL(REPO_URL + "/releases/download/v" + release.versionName + "/" + APK_NAME);
        File temp = File.createTempFile("update-", ".apk", context.getCacheDir());
        try {
            downloadVerified(url, temp, release);
            verifyPackage(context, temp, release.versionCode);
            if (!temp.renameTo(UpdateProvider.apk(context))) throw new IOException("Could not save update");
        } finally {
            temp.delete();
        }
    }

    private static void downloadVerified(URL url, File file, Release release) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        HttpURLConnection connection = open(url);
        try (DigestInputStream input = new DigestInputStream(connection.getInputStream(), digest);
             FileOutputStream output = new FileOutputStream(file)) {
            byte[] buffer = new byte[16384];
            long total = 0;
            int count;
            while ((count = input.read(buffer)) != -1) {
                total += count;
                if (total > release.size) throw new IOException("APK is too large");
                output.write(buffer, 0, count);
            }
            StringBuilder hex = new StringBuilder(64);
            for (byte value : digest.digest()) hex.append(String.format(Locale.ROOT, "%02x", value & 0xff));
            if (total != release.size || !release.sha256.contentEquals(hex)) {
                throw new IOException("APK checksum does not match the release");
            }
        } finally {
            connection.disconnect();
        }
    }

    @SuppressWarnings("deprecation")
    private static void verifyPackage(Context context, File apk, int versionCode) throws Exception {
        PackageManager manager = context.getPackageManager();
        PackageInfo installed = manager.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES);
        PackageInfo downloaded = manager.getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNATURES);
        if (downloaded == null || !installed.packageName.equals(downloaded.packageName)
                || versionCode != downloaded.versionCode || downloaded.versionCode <= installed.versionCode
                || installed.signatures == null || !Arrays.equals(installed.signatures, downloaded.signatures)) {
            throw new IOException("APK package, version or signature does not match");
        }
    }

    private static HttpURLConnection open(URL url) throws IOException {
        for (int attempt = 0; attempt < 6; attempt++) {
            String host = url.getHost();
            if (!"https".equals(url.getProtocol()) || !("github.com".equals(host)
                    || "api.github.com".equals(host)
                    || "release-assets.githubusercontent.com".equals(host)
                    || "objects.githubusercontent.com".equals(host))) {
                throw new IOException("Unexpected GitHub download URL");
            }
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0");
            connection.setRequestProperty("Pragma", "no-cache");
            connection.setRequestProperty("User-Agent", "Seasons-English-Android");
            if ("api.github.com".equals(host)) {
                connection.setRequestProperty("Accept", "application/vnd.github+json");
            }
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(20000);
            int status;
            try {
                status = connection.getResponseCode();
                if (status == HttpURLConnection.HTTP_OK) return connection;
                String location = connection.getHeaderField("Location");
                if (status < 300 || status >= 400 || location == null) {
                    throw new IOException("GitHub returned HTTP " + status);
                }
                url = new URL(url, location);
            } catch (IOException e) {
                connection.disconnect();
                throw e;
            }
            connection.disconnect();
        }
        throw new IOException("Too many GitHub redirects");
    }

    private Updates() {}
}
