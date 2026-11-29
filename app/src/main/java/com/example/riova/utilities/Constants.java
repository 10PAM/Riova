package com.example.riova.utilities;

import com.example.riova.models.Journal;

import java.util.HashMap;

public class Constants {

    // User settings keys.
    public static final String KEY_PREFERENCE_NAME = "riova_prefs";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_THEME_DARK = "theme_dark";
    private static final String KEY_FONT_SIZE = "font_size";
    public static final String KEY_VOLUME = "master_volume";
    public static final String KEY_REMINDERS = "reminders_enabled";
    public static final String KEY_KEEP_LOGGED_IN = "keep_logged_in";

    // User profile Keys
    public static final String KEY_UUID = "UUID";
    public static final String KEY_COLLECTION_USERS = "User";
    public static final String KEY_NAME = "name";
    public static final String KEY_EMAIL = "email";
    public static final String KEY_PASSWORD = "password";
    public static final String KEY_USER_ID = "userid";
    public static final String KEY_IS_SIGNED_IN = "isSignedIn";
    public static final String KEY_SKIPPED_SIGNIN = "skippedSignIn";

    // Journal Keys
    public static final String KEY_COLLECTION_JOURNALS = "Journal";
    public static final String KEY_JOURNAL_OWNER_ID = "ownerId";
    public static final String KEY_JOURNAL_TITLE = "title";
    public static final String KEY_JOURNAL_TIMESTAMP = "date_object";
    public static final String KEY_JOURNAL_CONTENT = "content";
    public static final String KEY_JOURNAL_ID_APPEND = "";


    // Tags to find and retrieve pages' fragments
    public static final String TAG_DASHBOARD = "page_dashboard";
    public static final String TAG_LOGIN = "page_login";
    public static final String TAG_RESETPASSWORD = "page_resetpassword";
    public static final String TAG_JOURNAL = "page_journal";
    public static final String TAG_JOURNAL_APPEND = "page_journal_append";
    public static final String TAG_GENWELL = "page_genwell";
    public static final String TAG_MEDITATION = "page_meditation";
    public static final String TAG_MINDFULNESS = "page_mindfulness";
    public static final String TAG_SETTINGS = "page_settings";
    public static final String TAG_REGISTER = "page_register";
    public static final String TAG_LOGOUT = "page_logout";
    public static final String TAG_GUIDE = "page_guide";
    public static final String[] page_tag_array = {TAG_DASHBOARD, TAG_LOGIN, TAG_RESETPASSWORD, TAG_JOURNAL,
    TAG_GENWELL, TAG_MEDITATION, TAG_MINDFULNESS, TAG_SETTINGS, TAG_REGISTER, TAG_LOGOUT, TAG_JOURNAL_APPEND, TAG_GUIDE};

}
