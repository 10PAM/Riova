/*
Programmer (Team Novelty) {
    - Fulya Bilgin, CWU Student ID: 50593580
}
File: Dashboard.java
About: Landing page shown after login. Displays the current date, a
       month-specific wellness quote, a user-guide dialog, and a list of
       featured recent app updates.

       Data (quotes + updates) currently lives in res/values/arrays.xml so it
       is easy to maintain. This is structured so the source can later be
       swapped for the cloud (Firebase) without changing the UI code.
*/

package com.example.riova.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.riova.R;
import com.example.riova.activities.MainActivity;
import com.example.riova.utilities.ActivityLog;
import com.example.riova.utilities.Constants;
import com.example.riova.utilities.FontScaler;
import com.example.riova.utilities.PreferencesHandler;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class DashboardFragment extends Fragment {

    public DashboardFragment() {
        super(R.layout.dashboard);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        refreshGreeting(view);
        showCurrentDate(view);
        updateStreak(view);
        showGoalProgress(view);
        showMeditationWeek(view);
        showMonthQuote(view);
        setupQuickActions(view);
        setupGuideButton(view);
        populateActivity(view);
        populateUpdates(view);

        // Apply the user's saved font-size setting to this page.
        FontScaler.applyFromPrefs(view, requireContext());

        // If signed in, pull the cloud activity feed and refresh it in place.
        ActivityLog.pull(requireContext(), () -> {
            if (!isAdded()) {
                return;
            }
            View root = getView();
            if (root != null) {
                populateActivity(root);
            }
        });
    }

    /**
     * Shows a time-of-day greeting ("Good morning/afternoon/evening, NAME.")
     * as the first element on the page, using the name saved at sign in /
     * registration under {@link Constants#KEY_NAME}. The greeting view is
     * "gone" by default (see dashboard.xml) so it takes up no space for guests
     * or anyone who has not saved a name; it is only shown when a name exists.
     *
     * @param view the fragment's root view.
     */
    private void refreshGreeting(View view) {
        TextView greeting = view.findViewById(R.id.text_greeting);

        String name = new PreferencesHandler(requireContext()).getString(Constants.KEY_NAME);
        if (name == null || name.trim().isEmpty()) {
            greeting.setVisibility(View.GONE);
            return;
        }

        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int template;
        if (hour < 12) {
            template = R.string.dashboard_greeting_morning;
        } else if (hour < 18) {
            template = R.string.dashboard_greeting_afternoon;
        } else {
            template = R.string.dashboard_greeting_evening;
        }

        greeting.setText(getString(template, name.trim()));
        greeting.setVisibility(View.VISIBLE);
    }

    /**
     * Formats today's date (e.g. "Sunday, November 8, 2026") and shows it.
     * Uses Calendar/SimpleDateFormat for compatibility with minSdk 24.
     *
     * @param view the fragment's root view.
     */
    private void showCurrentDate(View view) {
        TextView dateView = view.findViewById(R.id.text_date);
        SimpleDateFormat formatter =
                new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault());
        dateView.setText(formatter.format(Calendar.getInstance().getTime()));
    }

    /**
     * Selects and displays the quote for the current month. The quote list is
     * indexed 0-11 to match Calendar.MONTH (January = 0 ... December = 11).
     *
     * @param view the fragment's root view.
     */
    private void showMonthQuote(View view) {
        TextView quoteView = view.findViewById(R.id.text_month_quote);
        int month = Calendar.getInstance().get(Calendar.MONTH);
        String[] quotes = getResources().getStringArray(R.array.month_quotes);

        // Guard against an out-of-range index just in case the array changes.
        if (month >= 0 && month < quotes.length) {
            quoteView.setText(quotes[month]);
        }
    }

    /**
     * Fills the updates container with one row per recent app update, read from
     * res/values/arrays.xml.
     *
     * @param view the fragment's root view.
     */
    private void populateUpdates(View view) {
        LinearLayout container = view.findViewById(R.id.container_updates);
        container.removeAllViews();

        String[] updates = getResources().getStringArray(R.array.app_updates);
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (String update : updates) {
            // Reuse the shared list_item_update row layout for consistent styling.
            TextView row = (TextView) inflater.inflate(
                    R.layout.dashboard_update_item, container, false);
            row.setText(update);
            container.addView(row);
        }
    }

    /**
     * Wires the guide button to open the full-screen App Guide page. This opens
     * a themed fragment (GuideFragment) instead of a pop-up dialog so it matches
     * the rest of the app's look and navigation.
     *
     * @param view the fragment's root view.
     */
    private void setupGuideButton(View view) {
        view.findViewById(R.id.button_guide).setOnClickListener(v ->
                showPage(Constants.TAG_GUIDE));
    }

    /**
     * Updates and displays the daily streak - the number of consecutive days the
     * app has been opened. Counts up when yesterday was the last open, resets to
     * 1 otherwise, and is left unchanged for repeat opens on the same day.
     *
     * @param view the fragment's root view.
     */
    private void updateStreak(View view) {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(Constants.KEY_PREFERENCE_NAME, Context.MODE_PRIVATE);
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        Calendar calendar = Calendar.getInstance();
        String today = formatter.format(calendar.getTime());
        calendar.add(Calendar.DAY_OF_YEAR, -1);
        String yesterday = formatter.format(calendar.getTime());

        String lastDate = prefs.getString("streak_last_date", "");
        int streak = prefs.getInt("streak_count", 0);

        if (!today.equals(lastDate)) {
            streak = yesterday.equals(lastDate) ? streak + 1 : 1;
            prefs.edit()
                    .putString("streak_last_date", today)
                    .putInt("streak_count", streak)
                    .apply();
        } else if (streak == 0) {
            streak = 1;
            prefs.edit().putInt("streak_count", streak).apply();
        }

        ((TextView) view.findViewById(R.id.text_stat_streak))
                .setText(getString(R.string.dashboard_stats_streak, streak));
    }

    /**
     * Shows how many of today's General Wellness daily goals are completed. Reads
     * the Gen Well daily store; if its saved date is not today (a new day not yet
     * opened), shows 0 completed.
     *
     * @param view the fragment's root view.
     */
    private void showGoalProgress(View view) {
        SharedPreferences wellness = requireContext()
                .getSharedPreferences("riova_wellness_daily", Context.MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(Calendar.getInstance().getTime());

        int total = 4; // movement, food, calm, reflection
        int done = 0;
        if (today.equals(wellness.getString("date", ""))) {
            for (int i = 0; i < total; i++) {
                if (wellness.getBoolean("completed_" + i, false)) {
                    done++;
                }
            }
        }

        ((TextView) view.findViewById(R.id.text_stat_goals))
                .setText(getString(R.string.dashboard_stats_goals, done, total));
    }

    /**
     * Shows total meditation minutes recorded in the last seven days.
     *
     * @param view the fragment's root view.
     */
    private void showMeditationWeek(View view) {
        int minutes = ActivityLog.minutesThisWeek(requireContext());
        ((TextView) view.findViewById(R.id.text_stat_meditation))
                .setText(getString(R.string.dashboard_stats_meditation, minutes));
    }

    /**
     * Wires the quick-action buttons to jump straight to the Journal or
     * Meditation page using the activity's normal page navigation.
     *
     * @param view the fragment's root view.
     */
    private void setupQuickActions(View view) {
        view.findViewById(R.id.button_quick_journal).setOnClickListener(v ->
                openMainPage(Constants.TAG_JOURNAL));
        view.findViewById(R.id.button_quick_meditate).setOnClickListener(v ->
                openMainPage(Constants.TAG_MEDITATION));
    }

    /**
     * Navigates to a main page through the host activity so the footer and page
     * state stay in sync (unlike the overlay showPage used for the guide).
     *
     * @param tag the tag of the page to open.
     */
    private void openMainPage(String tag) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).viewChange(tag);
        }
    }

    /**
     * Fills the "Your Activity" container with the user's recent actions
     * (journaling, meditation, goals), newest first, or an empty-state message
     * when there is nothing yet.
     *
     * @param view the fragment's root view.
     */
    private void populateActivity(View view) {
        LinearLayout container = view.findViewById(R.id.container_activity);
        container.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        List<String> items = ActivityLog.getRecent(requireContext(), 5);

        if (items.isEmpty()) {
            TextView empty = (TextView) inflater.inflate(
                    R.layout.dashboard_update_item, container, false);
            empty.setText(R.string.dashboard_activity_empty);
            container.addView(empty);
            return;
        }

        for (String item : items) {
            TextView row = (TextView) inflater.inflate(
                    R.layout.dashboard_update_item, container, false);
            row.setText(item);
            container.addView(row);
        }
    }

    /**
     * Shows one page fragment by tag and hides all the others, matching the
     * hide/show navigation used across the app.
     *
     * @param tag the tag of the fragment to display.
     */
    private void showPage(String tag) {
        FragmentManager fragmentManager = getParentFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        for (String page_tag : Constants.page_tag_array) {
            transaction.hide(fragmentManager.findFragmentByTag(page_tag));
        }
        transaction.show(fragmentManager.findFragmentByTag(tag));
        transaction.commit();
    }

    /**
     * Re-checks the greeting whenever the Dashboard becomes visible again (for
     * example right after the user signs in), so the name appears without
     * needing to recreate the fragment.
     */
    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        View view = getView();
        if (!hidden && view != null) {
            // Refresh everything that can change while the user was on another
            // page (e.g. they journaled, meditated, or completed a goal).
            refreshGreeting(view);
            updateStreak(view);
            showGoalProgress(view);
            showMeditationWeek(view);
            populateActivity(view);
            FontScaler.applyFromPrefs(view, requireContext());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }
}
