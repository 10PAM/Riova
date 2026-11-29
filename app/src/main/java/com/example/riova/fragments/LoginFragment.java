package com.example.riova.fragments;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.riova.R;
import com.example.riova.activities.MainActivity;
import com.example.riova.utilities.Constants;
import com.example.riova.utilities.PreferencesHandler;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.UUID;

/**
 * This class handles the user sign in functionality.
 * The preference manager saves the user's login
 * indefinitely until the user requests to sign out.
 */
public class LoginFragment extends Fragment {

    // Key UI Elements
    private EditText inputEmail;
    private EditText inputPassword;
    private Button buttonLogin;
    private Button buttonRegister;
    private Button buttonSkip;
    private Button buttonResetPassword;
    private TextView messagePrompt;
    private PreferencesHandler preferenceHandler;
    private FirebaseAuth firebaseAuth;

    public LoginFragment() {
        super(R.layout.login_screen);
    }

    /**
     * Checks if user is logged in already, if so, sign up display is skipped.
     *
     * @param view The View returned by creation.
     * @param savedInstanceState If non-null, this fragment is being re-constructed
     * from a previous saved state as given here.
     */
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();

        preferenceHandler = new PreferencesHandler(getContext().getApplicationContext());

        preferenceHandler.putString(Constants.KEY_JOURNAL_ID_APPEND, ""); // Reset journal append ID

        // app ID for local Firestore app data use
        // create and save local ID into preferences, and that is owner of journals
        preferenceHandler.putString(Constants.KEY_UUID, getUUID());

        // Only skip the login screen automatically when the user is signed in
        // AND has turned on "Keep me logged in" in Settings. If that setting is
        // off, the login screen is shown on every launch even though a previous
        // session exists, so the user has to sign in again.
        if (preferenceHandler.getBoolean(Constants.KEY_IS_SIGNED_IN)
                && preferenceHandler.getBoolean(Constants.KEY_KEEP_LOGGED_IN)) {
            showPage(Constants.TAG_DASHBOARD);
        } else if (preferenceHandler.getBoolean(Constants.KEY_SKIPPED_SIGNIN)) {
            skippedSignIn();
        }

        buttonLogin = view.findViewById(R.id.button_loginLogin);
        inputEmail = view.findViewById(R.id.input_loginEmail);
        inputPassword = view.findViewById(R.id.input_loginPassword);
        buttonSkip = view.findViewById(R.id.button_skip);
        buttonRegister = view.findViewById(R.id.button_loginRegister);
        buttonResetPassword = view.findViewById(R.id.button_resetpassword);
        messagePrompt = view.findViewById(R.id.message_login);

        buttonLogin.setOnClickListener(v -> {
            if (validLogin()) {
                preferenceHandler.putBoolean(Constants.KEY_SKIPPED_SIGNIN, false);
                loginUser();
            }
        });

        buttonSkip.setOnClickListener(v -> {
            skippedSignIn();
        });

        buttonRegister.setOnClickListener(v -> {
            showPage(Constants.TAG_REGISTER);
        });

        buttonResetPassword.setOnClickListener(v -> {
            showPage(Constants.TAG_RESETPASSWORD);
        });
    }

    /**
     * Handles skipped sign-in setup.
     */
    private void skippedSignIn() {
        showPage(Constants.TAG_DASHBOARD);
        preferenceHandler.putBoolean(Constants.KEY_SKIPPED_SIGNIN, true);
        preferenceHandler.putBoolean(Constants.KEY_IS_SIGNED_IN, false);
        if (preferenceHandler.getString(Constants.KEY_UUID) == null) {
            Toast.makeText(getContext(), "UUID IS NULL?", Toast.LENGTH_SHORT).show();
            preferenceHandler.putString(Constants.KEY_USER_ID, getUUID());
        }
    }

    /**
     * Creates a Unique local ID for users to save and access data when not signed in.
     * NOTE: 2^122 chance of getting a duplicate, leading to data being able to retrieved
     * by two users who generate the same ID from Firestore when online. - Mario Aguilera Piceno
     *
     * @return Returns a created ID.
     */
    private String getUUID() {
        if (preferenceHandler.getString(Constants.KEY_UUID) != null) {
            return preferenceHandler.getString(Constants.KEY_UUID);
        }
        String keyValue = UUID.randomUUID().toString();
        preferenceHandler.putString(Constants.KEY_UUID, keyValue);
        return keyValue;
    }

    /**
     * Searches database for valid user sign in credentials.
     */
    private void loginUser() {
        if (getActivity() == null) {
            return;
        }

        loading(true);

        firebaseAuth.signInWithEmailAndPassword(inputEmail.getText().toString().trim(),
                inputPassword.getText().toString().trim()).addOnCompleteListener(getActivity(), task -> {
            if (task.isSuccessful()) {
                preferenceHandler.putBoolean(Constants.KEY_IS_SIGNED_IN, true);
                preferenceHandler.putBoolean(Constants.KEY_SKIPPED_SIGNIN, false);
                FirebaseFirestore database = FirebaseFirestore.getInstance();
                database.collection(Constants.KEY_COLLECTION_USERS)
                        .whereEqualTo(Constants.KEY_EMAIL, inputEmail.getText().toString().trim())
                        .whereEqualTo(Constants.KEY_PASSWORD, inputPassword.getText().toString().trim())
                        .get()
                        .addOnCompleteListener(taskB -> {
                            if (taskB.isSuccessful() && taskB.getResult() != null && taskB.getResult().getDocuments().size() > 0) {
                                DocumentSnapshot documentSnapshot = taskB.getResult().getDocuments().get(0);

                                preferenceHandler.putString(Constants.KEY_USER_ID, documentSnapshot.getId());
                                preferenceHandler.putString(Constants.KEY_NAME, documentSnapshot.getString(Constants.KEY_NAME));
                                preferenceHandler.putString(Constants.KEY_JOURNAL_OWNER_ID, documentSnapshot.getId());

                                showPage(Constants.TAG_DASHBOARD);
                                displayMessage("Logged In!");
                            } else {
                                loading(false);
                            }
                        });
            } else {
                displayMessage("Error Signing In!");
                loading(false);
            }
        });
    }

    /**
     * Displays the loading icon over the button, indicating searching database process.
     *
     * @param isLoading Loading indicator boolean.
     */
    private void loading(Boolean isLoading) {
        if (isLoading) {
            buttonLogin.setVisibility(View.INVISIBLE);
        } else {
            buttonLogin.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Determines if the Sign in credentials are properly formatted prior to searching database
     *
     * @return Returns true if valid-credentials; false otherwise.
     */
    private boolean validLogin() {
        if (inputEmail.getText().toString().trim().isEmpty()) {
            displayMessage("Please Enter your Email");
            return false;
        }else if (!Patterns.EMAIL_ADDRESS.matcher(inputEmail.getText().toString().trim()).matches()) {
            displayMessage("Please Enter valid Email");
            return false;
        }else if (inputPassword.getText().toString().trim().isEmpty()) {
            displayMessage("Please Enter your Password");
            return false;
        } else {
            displayMessage("");
            return true;
        }
    }

    /**
     * Displays a visible message temporarily.
     *
     * @param message The message to be displayed.
     */
    private void displayMessage(String message) {
        messagePrompt.setText(message);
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
        if (getActivity() != null) {
            ((MainActivity) getActivity()).viewChange(tag);
        }
        transaction.show(fragmentManager.findFragmentByTag(tag));
        transaction.commit();
    }

    /**
     * Resets all UI when View is re-shown.
     */
    private void resetPage() {
        // reset button visibility and display message
        displayMessage("");
        inputEmail.setText("");
        inputPassword.setText("");
        loading(false);
    }

    /**
     * Handles the View's Hidden Status Changed. (Detect When View is Shown Again).
     *
     * @param isHidden True if the fragment is now hidden, false otherwise.
     */
    @Override
    public void onHiddenChanged(boolean isHidden) {
        resetPage();
    }

    /**
     * Handles this Fragment's Destroyal.
     */
    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }
}