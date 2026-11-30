/*
Programmer (Team Novelty) {
    - Fulya Bilgin, CWU Student ID: 50593580
}
File: Mindfulness.java
About: Mindfulness page. Shows a daily motivational quote and a daily
       encouragement quote (chosen once per day and kept stable), plus extras:
         - New Quote: re-roll both quotes on demand.
         - Share: send the current quotes via any app (Messages, Instagram...).
         - Save / Saved: keep favorite quotes locally and view them.
         - Breathing exercise: an animated inhale/exhale guide.
         - Gratitude: a short prompt saved to the Dashboard activity feed.
*/

package com.example.riova.fragments;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.riova.R;
import com.example.riova.utilities.ActivityLog;
import com.example.riova.utilities.Constants;
import com.example.riova.utilities.FontScaler;

import org.json.JSONArray;
import org.json.JSONException;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

public class MindfulnessFragment extends Fragment {

    // Reuse the app's preference file; keys specific to this page.
    private static final String PREFS = "riova_prefs";
    private static final String KEY_DATE = "mindfulness_date";
    private static final String KEY_MOTIVATIONAL = "mindfulness_motivational_index";
    private static final String KEY_ENCOURAGEMENT = "mindfulness_encouragement_index";
    private static final String KEY_FAVORITES = "favorite_quotes";

    // The quotes currently shown (used by Share and Save).
    private String currentMotivational = "";
    private String currentEncouragement = "";

    private ValueAnimator breathingAnimator;
    private boolean breathingInhale = true;

    public MindfulnessFragment() {
        super(R.layout.mindfullness);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        showDailyQuotes(view);
        setupNewQuote(view);
        setupShare(view);
        setupFavorites(view);
        setupBreathing(view);
        setupGratitude(view);

        // Apply the user's saved font-size setting to this page.
        FontScaler.applyFromPrefs(view, requireContext());
    }

    /**
     * Picks the day's quotes (once per day, kept stable) and shows them.
     *
     * @param view the fragment's root view.
     */
    private void showDailyQuotes(View view) {
        String[] motivational = getResources().getStringArray(R.array.motivational_quotes);
        String[] encouragement = getResources().getStringArray(R.array.encouragement_quotes);

        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS, 0);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(Calendar.getInstance().getTime());

        int motivationalIndex;
        int encouragementIndex;

        // Pick new quotes only when the stored day differs from today.
        if (today.equals(prefs.getString(KEY_DATE, ""))) {
            motivationalIndex = prefs.getInt(KEY_MOTIVATIONAL, 0);
            encouragementIndex = prefs.getInt(KEY_ENCOURAGEMENT, 0);
        } else {
            Random random = new Random();
            motivationalIndex = random.nextInt(motivational.length);
            encouragementIndex = random.nextInt(encouragement.length);
            prefs.edit()
                    .putString(KEY_DATE, today)
                    .putInt(KEY_MOTIVATIONAL, motivationalIndex)
                    .putInt(KEY_ENCOURAGEMENT, encouragementIndex)
                    .apply();
        }

        // Guard indices in case a list changed size since the last save.
        motivationalIndex = Math.min(motivationalIndex, motivational.length - 1);
        encouragementIndex = Math.min(encouragementIndex, encouragement.length - 1);

        applyQuotes(view, motivational[motivationalIndex], encouragement[encouragementIndex]);
    }

    /**
     * Sets the two quote TextViews and remembers the current quotes.
     */
    private void applyQuotes(View view, String motivational, String encouragement) {
        currentMotivational = motivational;
        currentEncouragement = encouragement;
        ((TextView) view.findViewById(R.id.text_motivational_quote)).setText(motivational);
        ((TextView) view.findViewById(R.id.text_encouragement_quote)).setText(encouragement);
    }

    /**
     * Wires the "New Quote" button to re-roll both quotes and persist the choice
     * so it stays until the next manual roll or the next day.
     */
    private void setupNewQuote(View view) {
        view.findViewById(R.id.button_new_quote).setOnClickListener(v -> {
            String[] motivational = getResources().getStringArray(R.array.motivational_quotes);
            String[] encouragement = getResources().getStringArray(R.array.encouragement_quotes);
            Random random = new Random();
            int motivationalIndex = random.nextInt(motivational.length);
            int encouragementIndex = random.nextInt(encouragement.length);

            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    .format(Calendar.getInstance().getTime());
            requireContext().getSharedPreferences(PREFS, 0).edit()
                    .putString(KEY_DATE, today)
                    .putInt(KEY_MOTIVATIONAL, motivationalIndex)
                    .putInt(KEY_ENCOURAGEMENT, encouragementIndex)
                    .apply();

            applyQuotes(view, motivational[motivationalIndex], encouragement[encouragementIndex]);
            FontScaler.applyFromPrefs(view, requireContext());
        });
    }

    /**
     * Wires the "Share" button to send the current quotes through any app.
     */
    private void setupShare(View view) {
        view.findViewById(R.id.button_share_quote).setOnClickListener(v -> {
            String text = currentMotivational + "\n\n" + currentEncouragement
                    + getString(R.string.mindfulness_share_signature);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(intent,
                    getString(R.string.mindfulness_share_title)));
        });
    }

    /**
     * Wires the Save and Saved buttons for a local-only favorites list.
     */
    private void setupFavorites(View view) {
        view.findViewById(R.id.button_save_favorite).setOnClickListener(v -> {
            JSONArray favorites = loadFavorites();
            addFavorite(favorites, currentMotivational);
            addFavorite(favorites, currentEncouragement);
            requireContext().getSharedPreferences(PREFS, 0).edit()
                    .putString(KEY_FAVORITES, favorites.toString()).apply();
            Toast.makeText(requireContext(),
                    R.string.mindfulness_saved_toast, Toast.LENGTH_SHORT).show();
        });

        view.findViewById(R.id.button_view_favorites)
                .setOnClickListener(v -> showFavoritesDialog());
    }

    private JSONArray loadFavorites() {
        String raw = requireContext().getSharedPreferences(PREFS, 0)
                .getString(KEY_FAVORITES, "[]");
        try {
            return new JSONArray(raw);
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    /** Adds a quote if it is non-empty and not already saved. */
    private void addFavorite(JSONArray favorites, String quote) {
        if (quote == null || quote.trim().isEmpty()) {
            return;
        }
        for (int i = 0; i < favorites.length(); i++) {
            if (quote.equals(favorites.optString(i))) {
                return;
            }
        }
        favorites.put(quote);
    }

    private void showFavoritesDialog() {
        JSONArray favorites = loadFavorites();
        if (favorites.length() == 0) {
            Toast.makeText(requireContext(),
                    R.string.mindfulness_favorites_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        String[] items = new String[favorites.length()];
        for (int i = 0; i < favorites.length(); i++) {
            items[i] = favorites.optString(i);
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.mindfulness_favorites_title)
                .setItems(items, null)
                .setNegativeButton(R.string.mindfulness_close, null)
                .setPositiveButton(R.string.mindfulness_clear, (dialog, which) -> {
                    requireContext().getSharedPreferences(PREFS, 0).edit()
                            .remove(KEY_FAVORITES).apply();
                    Toast.makeText(requireContext(),
                            R.string.mindfulness_favorites_cleared, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    /**
     * Wires the breathing exercise: tapping Start scales the circle up and down
     * a few times while the label cycles between "Inhale…" and "Exhale…".
     */
    private void setupBreathing(View view) {
        View circle = view.findViewById(R.id.view_breathing_circle);
        TextView label = view.findViewById(R.id.text_breathing);
        Button button = view.findViewById(R.id.button_breathing);

        button.setOnClickListener(v -> {
            if (breathingAnimator != null && breathingAnimator.isRunning()) {
                breathingAnimator.cancel();
                return;
            }
            startBreathing(circle, label, button);
        });
    }

    private void startBreathing(View circle, TextView label, Button button) {
        breathingInhale = true;
        breathingAnimator = ValueAnimator.ofFloat(0.6f, 1f);
        breathingAnimator.setDuration(4000);
        breathingAnimator.setRepeatCount(5); // 6 phases ~ 3 full breaths
        breathingAnimator.setRepeatMode(ValueAnimator.REVERSE);

        breathingAnimator.addUpdateListener(animation -> {
            float scale = (float) animation.getAnimatedValue();
            circle.setScaleX(scale);
            circle.setScaleY(scale);
        });

        breathingAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationStart(Animator animation) {
                label.setText(R.string.mindfulness_breathing_inhale);
                button.setText(R.string.mindfulness_breathing_stop);
            }

            @Override
            public void onAnimationRepeat(Animator animation) {
                breathingInhale = !breathingInhale;
                label.setText(breathingInhale
                        ? R.string.mindfulness_breathing_inhale
                        : R.string.mindfulness_breathing_exhale);
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                resetBreathing(circle, label, button);
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                resetBreathing(circle, label, button);
            }
        });

        breathingAnimator.start();
    }

    private void resetBreathing(View circle, TextView label, Button button) {
        circle.setScaleX(0.6f);
        circle.setScaleY(0.6f);
        label.setText(R.string.mindfulness_breathing_hint);
        button.setText(R.string.mindfulness_breathing_start);
    }

    /**
     * Wires the gratitude prompt: saving a non-empty note records it to the
     * Dashboard activity feed and clears the field.
     */
    private void setupGratitude(View view) {
        EditText input = view.findViewById(R.id.edit_gratitude);
        view.findViewById(R.id.button_gratitude_save).setOnClickListener(v -> {
            String note = input.getText().toString().trim();
            if (note.isEmpty()) {
                Toast.makeText(requireContext(),
                        R.string.mindfulness_gratitude_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            ActivityLog.record(requireContext(), getString(R.string.activity_gratitude, note));
            input.setText("");
            Toast.makeText(requireContext(),
                    R.string.mindfulness_gratitude_saved, Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onPause() {
        super.onPause();
        if (breathingAnimator != null) {
            breathingAnimator.cancel();
        }
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (hidden && breathingAnimator != null) {
            breathingAnimator.cancel();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (breathingAnimator != null) {
            breathingAnimator.cancel();
            breathingAnimator = null;
        }
    }
}
