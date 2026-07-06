// Copyright 2024 The Nova Browser Authors. All rights reserved.
// Use of this source code is governed by a BSD-style license that can be
// found in the LICENSE file.

package org.chromium.chrome.browser.sync;

import android.content.Context;
import android.util.Log;

import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Manages the lifecycle of the embedded OpenList service.
 * OpenList runs as a local HTTP/WebDAV server on 127.0.0.1:5244,
 * providing a unified interface to various cloud storage providers.
 */
public class OpenListServiceManager {
    private static final String TAG = "OpenListServiceManager";
    private static final String OPENLIST_BINARY = "openlist";
    private static final String BIND_ADDRESS = "127.0.0.1";
    private static final int PORT = 5244;
    private static final int MAX_READY_RETRIES = 10;
    private static final int READY_RETRY_DELAY_MS = 500;

    private static OpenListServiceManager sInstance;

    @Nullable
    private Process mProcess;
    private Context mContext;

    private OpenListServiceManager() {}

    /**
     * Returns the singleton instance.
     */
    public static OpenListServiceManager getInstance() {
        if (sInstance == null) {
            sInstance = new OpenListServiceManager();
        }
        return sInstance;
    }

    /**
     * Extracts the openlist binary from assets to the app's internal files directory.
     * Only performs extraction if the file does not already exist.
     *
     * @param context The application context.
     * @return The extracted openlist File, or null if extraction failed.
     */
    @Nullable
    public File extractOpenList(Context context) {
        try {
            File destFile = new File(context.getFilesDir(), OPENLIST_BINARY);
            if (destFile.exists()) {
                Log.d(TAG, "OpenList binary already exists: " + destFile.getAbsolutePath());
                return destFile;
            }

            Log.d(TAG, "Extracting OpenList binary from assets...");
            InputStream in = context.getAssets().open(OPENLIST_BINARY);
            FileOutputStream out = new FileOutputStream(destFile);

            byte[] buffer = new byte[8192];
            int bytesRead;
            long totalBytes = 0;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
                totalBytes += bytesRead;
            }

            out.flush();
            out.close();
            in.close();

            // Set executable permission
            if (!destFile.setExecutable(true, false)) {
                Log.w(TAG, "Failed to set executable permission on OpenList binary");
            }

            Log.d(TAG, "OpenList binary extracted successfully: "
                    + destFile.getAbsolutePath() + " (" + totalBytes + " bytes)");
            return destFile;
        } catch (IOException e) {
            Log.e(TAG, "Failed to extract OpenList binary", e);
            return null;
        }
    }

    /**
     * Starts the OpenList service in the background.
     * Should only be called from the browser process.
     *
     * @param context The application context.
     * @param isBrowserProcess Whether the current process is the browser process.
     * @return true if the service was started or is already running, false on failure.
     */
    public boolean startService(Context context, boolean isBrowserProcess) {
        if (!isBrowserProcess) {
            Log.d(TAG, "Not browser process, skipping OpenList startup");
            return false;
        }

        if (isServiceRunning()) {
            Log.d(TAG, "OpenList service is already running");
            return true;
        }

        mContext = context.getApplicationContext();

        File openListBin = extractOpenList(context);
        if (openListBin == null) {
            Log.e(TAG, "Cannot start OpenList: binary not available");
            return false;
        }

        try {
            ProcessBuilder pb = new ProcessBuilder(
                    openListBin.getAbsolutePath(),
                    "server",
                    "--bind", BIND_ADDRESS,
                    "--port", String.valueOf(PORT)
            );
            pb.directory(context.getFilesDir());
            pb.redirectErrorStream(true);

            mProcess = pb.start();

            Log.i(TAG, "OpenList started on port " + PORT);
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Failed to start OpenList service", e);
            return false;
        }
    }

    /**
     * Stops the OpenList service if it is running.
     */
    public void stopService() {
        if (mProcess != null) {
            Log.d(TAG, "Stopping OpenList service...");
            mProcess.destroy();
            mProcess = null;
            Log.i(TAG, "OpenList service stopped");
        }
    }

    /**
     * Checks whether the OpenList process is currently alive.
     *
     * @return true if the process is running.
     */
    public boolean isServiceRunning() {
        if (mProcess == null) {
            return false;
        }
        try {
            mProcess.exitValue();
            // If we get here, the process has exited
            return false;
        } catch (IllegalThreadStateException e) {
            // Process is still running
            return true;
        }
    }

    /**
     * Checks whether the OpenList service is ready to accept requests.
     * Polls the /api/public/settings endpoint until it returns 200 or max retries reached.
     *
     * @return true if the service is ready.
     */
    public boolean isServiceReady() {
        for (int i = 0; i < MAX_READY_RETRIES; i++) {
            try {
                URL url = new URL("http://" + BIND_ADDRESS + ":" + PORT + "/api/public/settings");
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(2000);
                connection.setReadTimeout(2000);
                connection.setRequestMethod("GET");

                int responseCode = connection.getResponseCode();
                connection.disconnect();

                if (responseCode == 200) {
                    Log.d(TAG, "OpenList service is ready (attempt " + (i + 1) + ")");
                    return true;
                }
            } catch (IOException e) {
                // Service not ready yet
            }

            try {
                Thread.sleep(READY_RETRY_DELAY_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }

        Log.w(TAG, "OpenList service did not become ready after " + MAX_READY_RETRIES + " retries");
        return false;
    }

    /**
     * Returns the WebDAV base URL for file operations.
     */
    public String getWebDavUrl() {
        return "http://" + BIND_ADDRESS + ":" + PORT + "/dav/";
    }

    /**
     * Returns the OpenList web management UI URL.
     */
    public String getManagementUrl() {
        return "http://" + BIND_ADDRESS + ":" + PORT;
    }
}
