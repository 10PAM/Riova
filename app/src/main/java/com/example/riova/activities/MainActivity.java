// Declare package
package com.example.riova.activities;

// Required imports
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.riova.R;
import com.example.riova.fragments.DashboardFragment;
import com.example.riova.fragments.GeneralWellnessFragment;
import com.example.riova.fragments.GuideFragment;
import com.example.riova.fragments.JournalAppendFragment;
import com.example.riova.fragments.JournalFragment;
import com.example.riova.fragments.LoginFragment;
import com.example.riova.fragments.LogoutFragment;
import com.example.riova.fragments.MeditationFragment;
import com.example.riova.fragments.MindfulnessFragment;
import com.example.riova.fragments.RegisterFragment;
import com.example.riova.fragments.ResetPasswordFragment;
import com.example.riova.fragments.SettingsFragment;
import com.example.riova.utilities.Constants;
import com.example.riova.utilities.FontScaler;

/**
 * Entry class.
 */
public class MainActivity extends AppCompatActivity {

    // Navigation components
    private ImageButton button_dashboard;
    private ImageButton button_mindful;
    private ImageButton button_settings;
    private ImageButton button_journal;
    private ImageButton button_meditation;
    private ImageButton button_genwell;
    private TextView header_active_title;
    private String currentPage = Constants.TAG_DASHBOARD;

    /**
     * Program creation start; Initializes and connects all files and methods together.
     *
     * @param savedInstanceState If the activity is being re-initialized after
     *     previously being shut down then this Bundle contains the data it most
     *     recently supplied in {@link #onSaveInstanceState}.  <b><i>Note: Otherwise it is null.</i></b>
     *
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Calls parent class with this.
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        // Sets initial layout view
        setContentView(R.layout.navigation_core);

        // Initiates fragments
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .add(R.id.fragment_container, new DashboardFragment(), Constants.TAG_DASHBOARD)
                    .add(R.id.fragment_container, new JournalFragment(), Constants.TAG_JOURNAL)
                    .add(R.id.fragment_container, new GeneralWellnessFragment(), Constants.TAG_GENWELL)
                    .add(R.id.fragment_container, new MindfulnessFragment(), Constants.TAG_MINDFULNESS)
                    .add(R.id.fragment_container, new MeditationFragment(), Constants.TAG_MEDITATION)
                    .add(R.id.fragment_container, new SettingsFragment(), Constants.TAG_SETTINGS)
                    .add(R.id.fragment_container_high, new ResetPasswordFragment(), Constants.TAG_RESETPASSWORD)
                    .add(R.id.fragment_container_high, new RegisterFragment(), Constants.TAG_REGISTER)
                    .add(R.id.fragment_container_high, new LogoutFragment(), Constants.TAG_LOGOUT)
                    .add(R.id.fragment_container_high, new LoginFragment(), Constants.TAG_LOGIN)
                    .add(R.id.fragment_container_high, new JournalAppendFragment(), Constants.TAG_JOURNAL_APPEND)
                    .add(R.id.fragment_container_high, new GuideFragment(), Constants.TAG_GUIDE)
                    .commitNow();
        }

        // Setup initial page. NOTE: setInitialView() called once only before viewChange().
        initializeViews();
        setListeners();
        setInitialView(currentPage);
    }

    /**
     * Initializes all views.
     */
    private void initializeViews() {
        // Initialize navigation objects
        button_dashboard = findViewById(R.id.button_dashboard);
        button_mindful = findViewById(R.id.button_mindfullness);
        button_journal = findViewById(R.id.button_journal);
        button_meditation = findViewById(R.id.button_meditation);
        button_genwell = findViewById(R.id.button_genwell);
        button_settings = findViewById(R.id.button_settings);
        header_active_title = findViewById(R.id.header_description);
    }

    /**
     * Sets all user-facing UI listeners.
     */
    private void setListeners() {
        // Define footer navigation buttons' functionality
        button_dashboard.setOnClickListener(v -> viewChange(Constants.TAG_DASHBOARD));
        button_settings.setOnClickListener(v -> viewChange(Constants.TAG_SETTINGS));
        button_mindful.setOnClickListener(v -> viewChange(Constants.TAG_MINDFULNESS));
        button_journal.setOnClickListener(v -> viewChange(Constants.TAG_JOURNAL));
        button_meditation.setOnClickListener(v -> viewChange(Constants.TAG_MEDITATION));
        button_genwell.setOnClickListener(v -> viewChange(Constants.TAG_GENWELL));
    }

    /**
     * Sets the initial view of the app.
     *
     * @param PAGE_TAG the tag of the initial page.
     */
    private void setInitialView(final String PAGE_TAG) {
        ImageButton button = getCorrespondingPageButton(PAGE_TAG);

        if (button == null) {
            return;
        }

        // Sets navigation header title to corresponding page's title
        header_active_title.setText(button.getContentDescription());

        // Resets active button images
        button_dashboard.setImageResource(R.drawable.inactive_button);
        button_mindful.setImageResource(R.drawable.inactive_button);
        button_journal.setImageResource(R.drawable.inactive_button);
        button_meditation.setImageResource(R.drawable.inactive_button);
        button_genwell.setImageResource(R.drawable.inactive_button);

        // Sets active button image on clicked button if not settings
        if (button.getId() != button_settings.getId()) {
            button.setImageResource(R.drawable.ic_action_name);
        }

        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();

        // Hides all visible fragments, then shows specified fragment
        transaction.hide(fragmentManager.findFragmentByTag(Constants.TAG_JOURNAL));
        transaction.hide(fragmentManager.findFragmentByTag(Constants.TAG_SETTINGS));
        transaction.hide(fragmentManager.findFragmentByTag(Constants.TAG_GENWELL));
        transaction.hide(fragmentManager.findFragmentByTag(Constants.TAG_MINDFULNESS));
        transaction.hide(fragmentManager.findFragmentByTag(Constants.TAG_MEDITATION));
        transaction.hide(fragmentManager.findFragmentByTag(Constants.TAG_RESETPASSWORD));
        transaction.hide(fragmentManager.findFragmentByTag(Constants.TAG_REGISTER));
        transaction.hide(fragmentManager.findFragmentByTag(Constants.TAG_LOGOUT));
        transaction.hide(fragmentManager.findFragmentByTag(Constants.TAG_JOURNAL_APPEND));
        transaction.hide(fragmentManager.findFragmentByTag(Constants.TAG_GUIDE));
        transaction.show(fragmentManager.findFragmentByTag(PAGE_TAG));
        transaction.commit();
    }

    /**
     * Retrieves the corresponding navigation button to the page being opened.
     *
     * @param TAG_FRAGMENT The TAG of the Fragment being Opened.
     * @return Returns the corresponding image button if found; else returns null.
     */
    private ImageButton getCorrespondingPageButton(String TAG_FRAGMENT) {
        if (TAG_FRAGMENT.equals(Constants.TAG_DASHBOARD)) {
            return button_dashboard;
        } else if (TAG_FRAGMENT.equals(Constants.TAG_SETTINGS)) {
            return button_settings;
        } else if (TAG_FRAGMENT.equals(Constants.TAG_MINDFULNESS)) {
            return button_mindful;
        } else if (TAG_FRAGMENT.equals(Constants.TAG_JOURNAL)) {
            return button_journal;
        } else if (TAG_FRAGMENT.equals(Constants.TAG_MEDITATION)) {
            return button_meditation;
        } else if (TAG_FRAGMENT.equals(Constants.TAG_GENWELL)) {
            return button_genwell;
        } else {
            return null; // Worst case
        }
    }

    /**
     * Changes the view following navigation button click.
     *
     * @param TAG_FRAGMENT the TAG of page being shown.
     */
    public void viewChange(final String TAG_FRAGMENT) {
        if (TAG_FRAGMENT.isEmpty()) {
            return; // Worst Case!
        }
        ImageButton button = getCorrespondingPageButton(TAG_FRAGMENT);
        if (button == null) {
            return;
        }

        // Prevents reopening the same page
        if (TAG_FRAGMENT.equals(this.currentPage)) {
            return;
        }

        // Resets active button images
        button_dashboard.setImageResource(R.drawable.inactive_button);
        button_mindful.setImageResource(R.drawable.inactive_button);
        button_journal.setImageResource(R.drawable.inactive_button);
        button_meditation.setImageResource(R.drawable.inactive_button);
        button_genwell.setImageResource(R.drawable.inactive_button);

        // Sets active button image on clicked button if not settings
        if (button.getId() != button_settings.getId()) {
            button.setImageResource(R.drawable.ic_action_name);
        }

        // Sets text for navigation header
        header_active_title.setText(button.getContentDescription());

        // Shows a new page; Hides previous page.
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.hide(fragmentManager.findFragmentByTag(currentPage));
        Fragment shownFragment = fragmentManager.findFragmentByTag(TAG_FRAGMENT);
        transaction.show(shownFragment);
        currentPage = TAG_FRAGMENT;
        transaction.commit();

        // Re-apply the saved font-size setting to the page we just switched to.
        // Fragments are created once at startup, so their own onViewCreated
        // scaling runs only then; without this, a font-size change made in
        // Settings would not take effect on other pages until the app restarts.
        if (shownFragment != null && shownFragment.getView() != null) {
            FontScaler.applyFromPrefs(shownFragment.getView(), this);
        }
    }
}
