package com.example.util;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.CancellationSignal;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;

import com.example.R;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

/**
 * Pure Java Google Sign-In helper using Jetpack Credential Manager (GetSignInWithGoogleOption).
 */
public final class GoogleSignInHelper {

    public interface SignInCallback {
        void onSuccess(FirebaseUser user);
        void onCancelled();
        void onError(String message);
    }

    private GoogleSignInHelper() {}

    public static Activity findActivity(Context context) {
        Context current = context;
        while (current instanceof ContextWrapper) {
            if (current instanceof Activity) {
                return (Activity) current;
            }
            current = ((ContextWrapper) current).getBaseContext();
        }
        return null;
    }

    public static void signInWithGoogle(Context context, SignInCallback callback) {
        Activity activity = findActivity(context);
        if (activity == null) {
            callback.onError("Unable to launch Google Sign-In without an Activity context.");
            return;
        }

        String clientId;
        try {
            clientId = context.getString(R.string.default_web_client_id);
        } catch (Exception e) {
            callback.onError("Google Sign-In configuration missing (default_web_client_id).");
            return;
        }

        GetSignInWithGoogleOption signInOption = new GetSignInWithGoogleOption.Builder(clientId).build();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build();

        CredentialManager credentialManager = CredentialManager.create(activity);
        credentialManager.getCredentialAsync(
                activity,
                request,
                new CancellationSignal(),
                ContextCompat.getMainExecutor(activity),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse result) {
                        Credential credential = result.getCredential();
                        if (credential instanceof CustomCredential
                                && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
                            try {
                                GoogleIdTokenCredential googleCred = GoogleIdTokenCredential.createFrom(credential.getData());
                                AuthCredential firebaseCred = GoogleAuthProvider.getCredential(googleCred.getIdToken(), null);
                                FirebaseAuth.getInstance()
                                        .signInWithCredential(firebaseCred)
                                        .addOnSuccessListener(authResult -> callback.onSuccess(authResult.getUser()))
                                        .addOnFailureListener(e -> {
                                            Log.e("Auth", "Firebase Google Sign-In failed", e);
                                            callback.onError(e.getLocalizedMessage() != null
                                                    ? e.getLocalizedMessage()
                                                    : "Firebase authentication failed.");
                                        });
                            } catch (Exception e) {
                                Log.e("Auth", "Failed to parse Google ID token", e);
                                callback.onError("Could not parse Google Sign-In credential.");
                            }
                        } else {
                            callback.onError("Unexpected credential type returned.");
                        }
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        if (e instanceof GetCredentialCancellationException) {
                            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: " + e.getMessage(), e);
                            callback.onCancelled();
                        } else {
                            Log.e("Auth", "Google Sign-In failed", e);
                            callback.onError(e.getLocalizedMessage() != null
                                    ? e.getLocalizedMessage()
                                    : "Google Sign-In failed.");
                        }
                    }
                }
        );
    }

    public static void signOut(Context context, Runnable onComplete) {
        CredentialManager credentialManager = CredentialManager.create(context);
        credentialManager.clearCredentialStateAsync(
                new ClearCredentialStateRequest(),
                new CancellationSignal(),
                ContextCompat.getMainExecutor(context),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void result) {
                        FirebaseAuth.getInstance().signOut();
                        if (onComplete != null) onComplete.run();
                    }

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                        Log.w("Auth", "Failed to clear credential state: " + e.getMessage());
                        FirebaseAuth.getInstance().signOut();
                        if (onComplete != null) onComplete.run();
                    }
                }
        );
    }
}
