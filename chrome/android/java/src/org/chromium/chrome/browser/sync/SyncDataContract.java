// Copyright 2024 The Nova Browser Authors. All rights reserved.
// Use of this source code is governed by a BSD-style license that can be
// found in the LICENSE file.

package org.chromium.chrome.browser.sync;

import java.util.List;

/**
 * Defines the data structures for Nova Browser's cloud sync feature.
 * Data is serialized to JSON and synced via OpenList's WebDAV interface.
 */
public class SyncDataContract {

    /**
     * Represents a single bookmark item.
     */
    public static class BookmarkItem {
        /** Unique identifier for this bookmark. */
        public String id;
        /** The URL of the bookmarked page. */
        public String url;
        /** The title/name of the bookmark. */
        public String title;
        /** The favicon URL for this bookmark. */
        public String favicon;
        /** Timestamp when the bookmark was created (Unix millis). */
        public long timestamp;
        /** The folder path this bookmark belongs to (e.g., "/bookmark_bar"). */
        public String folder;
    }

    /**
     * Represents a single browsing history entry.
     */
    public static class HistoryItem {
        /** Unique identifier for this history entry. */
        public String id;
        /** The URL visited. */
        public String url;
        /** The title of the page. */
        public String title;
        /** Timestamp of the last visit (Unix millis). */
        public long visitTime;
        /** Number of times this URL has been visited. */
        public int visitCount;
    }

    /**
     * Represents a tab within a tab group.
     */
    public static class TabItem {
        /** The URL of the tab. */
        public String url;
        /** The title of the tab. */
        public String title;
        /** The favicon URL. */
        public String favicon;
        /** Timestamp when the tab was added (Unix millis). */
        public long timestamp;
    }

    /**
     * Represents a group of tabs (tab group).
     */
    public static class TabGroupItem {
        /** Unique identifier for this tab group. */
        public String groupId;
        /** The title/name of the tab group. */
        public String title;
        /** The tabs in this group. */
        public List<TabItem> tabs;
    }

    /**
     * Top-level container for all syncable data.
     * This is the root object serialized to JSON.
     */
    public static class SyncData {
        /** Browser/device identifier. */
        public String deviceId;
        /** Device name for identification. */
        public String deviceName;
        /** Timestamp of this sync snapshot (Unix millis). */
        public long syncTimestamp;
        /** List of bookmarks. */
        public List<BookmarkItem> bookmarks;
        /** List of history entries. */
        public List<HistoryItem> history;
        /** List of tab groups. */
        public List<TabGroupItem> tabGroups;
    }

    private SyncDataContract() {}
}
