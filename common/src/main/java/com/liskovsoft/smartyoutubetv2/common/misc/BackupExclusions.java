package com.liskovsoft.smartyoutubetv2.common.misc;

import com.liskovsoft.sharedutils.helpers.FileHelpers;
import com.liskovsoft.sharedutils.helpers.Helpers;

import java.io.File;

/**
 * MATERIAL: adapted from NewTube (MIT), BackupExclusions. Files the local backup never copies to shared storage
 * (Android/media, Documents/SmartTubeBackup), so the YouTube and Google Drive sign-in tokens stay out of it.
 */
public final class BackupExclusions {
    /** {parent dir name, file name} */
    private static final String[][] SIGN_IN_FILES = {
            {"global_prefs", "media_service_account_data"}, // YouTube accounts with refresh tokens
            {"global_prefs", "oauth2_account_data"},        // Google Drive backup sign-in
            {"shared_prefs", "AuthTokenCache.xml"}          // cached access header + refresh token
    };

    /** {parent dir name, file name} of MediaServiceData, which the backup keeps */
    private static final String[] MEDIA_SERVICE_DATA = {"global_prefs", "media_service_data"};
    /**
     * Its fields with the tokens a run keeps for the next one: the selected account's authorization header (an access token)
     * and the TV client's poToken. See MediaServiceData#restoreData (keptAuthHeader, keptTvPoToken) and KeptTokens.
     */
    private static final int[] KEPT_TOKEN_FIELDS = {27, 28};

    private BackupExclusions() {
    }

    /** MATERIAL: MediaServiceData without the kept tokens; the rest unchanged. The data itself when it has none. */
    public static String withoutKeptTokens(String data) {
        String[] split = Helpers.splitData(data);

        if (split == null) {
            return data;
        }

        boolean changed = false;

        for (int field : KEPT_TOKEN_FIELDS) {
            if (field < split.length && Helpers.parseStr(split[field]) != null) {
                split[field] = null;
                changed = true;
            }
        }

        return changed ? Helpers.mergeData((Object[]) split) : data;
    }

    /** MATERIAL: removes the kept tokens from the copy of MediaServiceData in a backup's files dir. */
    public static void removeKeptTokens(File filesBackupDir) {
        File file = new File(new File(filesBackupDir, MEDIA_SERVICE_DATA[0]), MEDIA_SERVICE_DATA[1]);

        if (!file.isFile()) {
            return;
        }

        String data = FileHelpers.getFileContents(file);
        String scrubbed = withoutKeptTokens(data);

        if (scrubbed != null && !scrubbed.equals(data)) {
            FileHelpers.stringToFile(scrubbed, file);
        }
    }

    public static boolean isSignInFile(File file) {
        if (file == null) {
            return false;
        }

        File parent = file.getParentFile();
        String parentName = parent != null ? parent.getName() : null;

        for (String[] entry : SIGN_IN_FILES) {
            if (entry[0].equals(parentName) && entry[1].equals(file.getName())) {
                return true;
            }
        }

        return false;
    }

    /** MATERIAL: frequency in days; -1 (None) and 0 mean the periodic local backup must not run. */
    public static boolean isAutoBackupEnabled(int freqDays) {
        return freqDays > 0;
    }
}
