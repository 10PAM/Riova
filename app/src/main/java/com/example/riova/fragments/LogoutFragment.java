package com.example.riova.fragments;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.riova.R;
import com.example.riova.utilities.Constants;
import com.example.riova.utilities.PreferencesHandler;
import com.google.firebase.auth.FirebaseAuth;

/**
 * This class handles the user sign out functionality.
 */
public class LogoutFragment extends Fragment {

    public LogoutFragment() {
        super(R.layout.logout);
    }

    private PreferencesHandler preferenceHandler;
    private FirebaseAuth firebaseAuth;

    /**
     * Memory management from
     *
     * @param view The View returned by created View.
     * @param savedInstanceState If non-null, this fragment is being re-constructed
     * from a previous saved state as given here.
     */
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();

        preferenceHandler = new PreferencesHandler(getContext().getApplicationContext());

        view.findViewById(R.id.button_hidelogout).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPage(Constants.TAG_SETTINGS);
            }
        });

        // If user has account; Skips.
        view.findViewById(R.id.button_logout).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // showLogin();
                logoutUser();
            }
        });
    }

    /**
     * Clear out local preferences to require sign-in.
     * Resets Journal Fragment View.
     * Saves UUID prior to clearing out preferences.
     */
    private void logoutUser() {
        String valueUUID = preferenceHandler.getString(Constants.KEY_UUID);
        firebaseAuth.signOut();
        preferenceHandler.clear();
        preferenceHandler.putString(Constants.KEY_USER_ID, valueUUID);
        preferenceHandler.putString(Constants.KEY_UUID, valueUUID);
        preferenceHandler.putBoolean(Constants.KEY_SKIPPED_SIGNIN, false);
        preferenceHandler.putBoolean(Constants.KEY_IS_SIGNED_IN, false);
        showPage(Constants.TAG_LOGIN);
    }

    /**
     * Shows a Fragment.
     *
     * @param tag The tag of the fragment to be displayed.
     */
    private void showPage(String tag) {
        FragmentManager fragmentManager = getParentFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        for (int i = 0; i < Constants.page_tag_array.length; ++i) {
            transaction.hide(fragmentManager.findFragmentByTag(Constants.page_tag_array[i]));
        }
        transaction.show(fragmentManager.findFragmentByTag(tag));
        transaction.commit();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }
}