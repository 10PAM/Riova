package com.example.riova.fragments;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.riova.R;
import com.example.riova.utilities.Constants;
import com.google.firebase.auth.FirebaseAuth;

/**
 * This class handles the user password reset functionality.
 * In general, the user enters an email, the email is looked
 * for within the database, and if email is valid, a one-time
 * passcode is sent to reset the password for the account.
 * The new password is then saved to the database and a
 * notification is sent to the email.
 */
public class ResetPasswordFragment extends Fragment {

    private FirebaseAuth firebaseAuth;
    private View mainView;
    private EditText inputEmail;
    private Button resetPasswordButton;
    private Button backToLogin;
    private TextView messagePrompt;

    /**
     * Constructs this Fragment.
     */
    public ResetPasswordFragment() {
        super(R.layout.reset_password);
    }

    /**
     * Handles the View's Creation Status.
     *
     * @param view The View returned by main.
     * @param savedInstanceState If non-null, this fragment is being re-constructed
     * from a previous saved state as given here.
     */
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mainView = view;
        initialize();
    }

    /**
     * Initializes this Fragment.
     */
    private void initialize() {
        firebaseAuth = FirebaseAuth.getInstance();
        backToLogin = mainView.findViewById(R.id.button_backtologin);
        inputEmail = mainView.findViewById(R.id.resetPasswordEmailInput);
        resetPasswordButton = mainView.findViewById(R.id.button_reset_password);
        messagePrompt = mainView.findViewById(R.id.message_resetPassword);
        setListeners();
    }

    /**
     * Sets up all user-facing button and input listeners.
     */
    private void setListeners() {
        backToLogin.setOnClickListener(v -> {
            showPage(Constants.TAG_LOGIN);
        });
        resetPasswordButton.setOnClickListener(v -> {
            resetUserPassword();
        });
    }

    /**
     * Sends instructions to reset user password.
     */
    private void resetUserPassword() {
        if (!validEmailInput()) {
            return;
        }
        loading(true);
        displayMessage("Sending Password Recovery Instructions to Email...");
        firebaseAuth.sendPasswordResetEmail(inputEmail.getText().toString().strip())
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        displayMessage("Reset Password Instructions Sent to Email");
                    } else {
                        displayMessage("Error Sending Password Recovery Email");
                    }
                });
        loading(false);
    }

    /**
     * Shows a Fragment using Tag.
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

    /**
     * Displays a visible message temporarily.
     *
     * @param message The message to be displayed.
     */
    private void displayMessage(String message) {
        messagePrompt.setText(message);
    }

    /**
     * Displays the loading icon over the button, indicating searching database process.
     *
     * @param isLoading Loading indicator boolean.
     */
    private void loading(Boolean isLoading) {
        if (isLoading) {
            resetPasswordButton.setVisibility(View.INVISIBLE);
        } else {
            resetPasswordButton.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Resets all UI when View is re-shown.
     */
    private void resetPage() {
        messagePrompt.setText("");
        inputEmail.setText("");
        loading(false);
    }

    /**
     * Checks That the Email Format is Valid Prior to Sending Reset Email Instructions.
     *
     * @return Returns true if email format is valid; false otherwise.
     */
    private boolean validEmailInput() {
        if (inputEmail.toString().trim().isEmpty()) {
            displayMessage("Please Enter Your Email");
            return false;
        }else if (!Patterns.EMAIL_ADDRESS.matcher(inputEmail.getText().toString().trim()).matches()) {
            displayMessage("Please Enter a Valid Email");
            return false;
        } else {
            displayMessage("");
            return true;
        }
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
     * Handles this Fragment's destroyal.
     */
    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }
}