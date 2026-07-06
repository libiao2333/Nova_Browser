// Copyright 2024 The Nova Browser Authors. All rights reserved.
// Use of this source code is governed by a BSD-style license that can be
// found in the LICENSE file.

package org.chromium.chrome.browser.sync;

import android.content.Context;
import android.util.Log;

import androidx.annotation.Nullable;

import org.chromium.chrome.browser.sync.SyncDataContract.BookmarkItem;
import org.chromium.chrome.browser.sync.SyncDataContract.HistoryItem;
import org.chromium.chrome.browser.sync.SyncDataContract.SyncData;
import org.chromium.chrome.browser.sync.SyncDataContract.TabGroupItem;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages the serialization and deserialization of sync data (bookmarks, history, tab groups)
 * to/from JSON format for cloud sync via OpenList WebDAV.
 */
public class SyncDataManager {
    private static final String TAG = "SyncDataManager";

    private static SyncDataManager sInstance;

    private SyncDataManager() {}

    /**
     * Returns the singleton instance.
     */
    public static SyncDataManager getInstance() {
        if (sInstance == null) {
            sInstance = new SyncDataManager();
        }
        return sInstance;
    }

    /**
     * Exports all syncable data (bookmarks, history, tab groups) to a JSON string.
     *
     * @param context The application context.
     * @param deviceId A unique identifier for this device.
     * @param deviceName A human-readable name for this device.
     * @return JSON string containing all sync data, or null on failure.
     */
    @Nullable
    public String exportToJson(Context context, String deviceId, String deviceName) {
        try {
            JSONObject root = new JSONObject();

            root.put("deviceId", deviceId);
            root.put("deviceName", deviceName);
            root.put("syncTimestamp", System.currentTimeMillis());

            // TODO(Nova): Read bookmarks from BookmarkModel
            // BookmarkModel bookmarkModel = ...;
            // List<BookmarkItem> bookmarks = readBookmarks(bookmarkModel);
            List<BookmarkItem> bookmarks = new ArrayList<>();
            root.put("bookmarks", bookmarksToJson(bookmarks));

            // TODO(Nova): Read history from HistoryService/BrowsingHistoryService
            // HistoryService historyService = ...;
            // List<HistoryItem> historyItems = readHistory(historyService);
            List<HistoryItem> historyItems = new ArrayList<>();
            root.put("history", historyToJson(historyItems));

            // TODO(Nova): Read tab groups from TabGroupModelFilter/TabModel
            // TabGroupModelFilter tabGroupFilter = ...;
            // List<TabGroupItem> tabGroups = readTabGroups(tabGroupFilter);
            List<TabGroupItem> tabGroups = new ArrayList<>();
            root.put("tabGroups", tabGroupsToJson(tabGroups));

            String json = root.toString(2); // Pretty-print with 2-space indent
            Log.d(TAG, "Exported sync data: " + json.length() + " chars");
            return json;
        } catch (JSONException e) {
            Log.e(TAG, "Failed to export sync data to JSON", e);
            return null;
        }
    }

    /**
     * Imports sync data from a JSON string.
     *
     * @param context The application context.
     * @param json The JSON string containing sync data.
     * @return The parsed SyncData object, or null on failure.
     */
    @Nullable
    public SyncData importFromJson(Context context, String json) {
        try {
            JSONObject root = new JSONObject(json);

            SyncData data = new SyncData();
            data.deviceId = root.optString("deviceId", "");
            data.deviceName = root.optString("deviceName", "");
            data.syncTimestamp = root.optLong("syncTimestamp", 0);
            data.bookmarks = jsonToBookmarks(root.optJSONArray("bookmarks"));
            data.history = jsonToHistory(root.optJSONArray("history"));
            data.tabGroups = jsonToTabGroups(root.optJSONArray("tabGroups"));

            // TODO(Nova): Merge imported data into local storage
            // mergeBookmarks(data.bookmarks);
            // mergeHistory(data.history);
            // mergeTabGroups(data.tabGroups);

            Log.d(TAG, "Imported sync data from device: " + data.deviceName);
            return data;
        } catch (JSONException e) {
            Log.e(TAG, "Failed to import sync data from JSON", e);
            return null;
        }
    }

    // ---- Bookmark serialization ----

    private JSONArray bookmarksToJson(List<BookmarkItem> bookmarks) {
        JSONArray array = new JSONArray();
        for (BookmarkItem item : bookmarks) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", item.id);
                obj.put("url", item.url);
                obj.put("title", item.title);
                obj.put("favicon", item.favicon);
                obj.put("timestamp", item.timestamp);
                obj.put("folder", item.folder);
                array.put(obj);
            } catch (JSONException e) {
                Log.w(TAG, "Failed to serialize bookmark: " + item.id, e);
            }
        }
        return array;
    }

    private List<BookmarkItem> jsonToBookmarks(@Nullable JSONArray array) {
        List<BookmarkItem> list = new ArrayList<>();
        if (array == null) return list;
        for (int i = 0; i < array.length(); i++) {
            try {
                JSONObject obj = array.getJSONObject(i);
                BookmarkItem item = new BookmarkItem();
                item.id = obj.optString("id", "");
                item.url = obj.optString("url", "");
                item.title = obj.optString("title", "");
                item.favicon = obj.optString("favicon", "");
                item.timestamp = obj.optLong("timestamp", 0);
                item.folder = obj.optString("folder", "");
                list.add(item);
            } catch (JSONException e) {
                Log.w(TAG, "Failed to deserialize bookmark", e);
            }
        }
        return list;
    }

    // ---- History serialization ----

    private JSONArray historyToJson(List<HistoryItem> historyItems) {
        JSONArray array = new JSONArray();
        for (HistoryItem item : historyItems) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", item.id);
                obj.put("url", item.url);
                obj.put("title", item.title);
                obj.put("visitTime", item.visitTime);
                obj.put("visitCount", item.visitCount);
                array.put(obj);
            } catch (JSONException e) {
                Log.w(TAG, "Failed to serialize history item: " + item.id, e);
            }
        }
        return array;
    }

    private List<HistoryItem> jsonToHistory(@Nullable JSONArray array) {
        List<HistoryItem> list = new ArrayList<>();
        if (array == null) return list;
        for (int i = 0; i < array.length(); i++) {
            try {
                JSONObject obj = array.getJSONObject(i);
                HistoryItem item = new HistoryItem();
                item.id = obj.optString("id", "");
                item.url = obj.optString("url", "");
                item.title = obj.optString("title", "");
                item.visitTime = obj.optLong("visitTime", 0);
                item.visitCount = obj.optInt("visitCount", 0);
                list.add(item);
            } catch (JSONException e) {
                Log.w(TAG, "Failed to deserialize history item", e);
            }
        }
        return list;
    }

    // ---- Tab group serialization ----

    private JSONArray tabGroupsToJson(List<TabGroupItem> tabGroups) {
        JSONArray array = new JSONArray();
        for (TabGroupItem group : tabGroups) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("groupId", group.groupId);
                obj.put("title", group.title);
                obj.put("tabs", tabsToJson(group.tabs));
                array.put(obj);
            } catch (JSONException e) {
                Log.w(TAG, "Failed to serialize tab group: " + group.groupId, e);
            }
        }
        return array;
    }

    private List<TabGroupItem> jsonToTabGroups(@Nullable JSONArray array) {
        List<TabGroupItem> list = new ArrayList<>();
        if (array == null) return list;
        for (int i = 0; i < array.length(); i++) {
            try {
                JSONObject obj = array.getJSONObject(i);
                TabGroupItem group = new TabGroupItem();
                group.groupId = obj.optString("groupId", "");
                group.title = obj.optString("title", "");
                group.tabs = jsonToTabs(obj.optJSONArray("tabs"));
                list.add(group);
            } catch (JSONException e) {
                Log.w(TAG, "Failed to deserialize tab group", e);
            }
        }
        return list;
    }

    private JSONArray tabsToJson(List<SyncDataContract.TabItem> tabs) {
        JSONArray array = new JSONArray();
        for (SyncDataContract.TabItem tab : tabs) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("url", tab.url);
                obj.put("title", tab.title);
                obj.put("favicon", tab.favicon);
                obj.put("timestamp", tab.timestamp);
                array.put(obj);
            } catch (JSONException e) {
                Log.w(TAG, "Failed to serialize tab", e);
            }
        }
        return array;
    }

    private List<SyncDataContract.TabItem> jsonToTabs(@Nullable JSONArray array) {
        List<SyncDataContract.TabItem> list = new ArrayList<>();
        if (array == null) return list;
        for (int i = 0; i < array.length(); i++) {
            try {
                JSONObject obj = array.getJSONObject(i);
                SyncDataContract.TabItem tab = new SyncDataContract.TabItem();
                tab.url = obj.optString("url", "");
                tab.title = obj.optString("title", "");
                tab.favicon = obj.optString("favicon", "");
                tab.timestamp = obj.optLong("timestamp", 0);
                list.add(tab);
            } catch (JSONException e) {
                Log.w(TAG, "Failed to deserialize tab", e);
            }
        }
        return list;
    }
}
