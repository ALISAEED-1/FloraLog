package com.example.data;

import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserInfo;
import com.google.firebase.firestore.FirebaseFirestoreException;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Structured JSON error logger for all Firestore operations.
 */
public final class FirestoreErrorHandler {

    public enum OperationType {
        CREATE("create"),
        UPDATE("update"),
        DELETE("delete"),
        LIST("list"),
        GET("get"),
        WRITE("write");

        private final String value;

        OperationType(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }
    }

    private FirestoreErrorHandler() {}

    public static String handleFirestoreError(Throwable exception, OperationType operationType, String path) {
        Throwable rootError = exception;
        Throwable current = exception;
        while (current != null) {
            if (current instanceof FirebaseFirestoreException) {
                rootError = current;
                break;
            }
            current = current.getCause();
        }

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        JSONObject errorInfoJson = new JSONObject();
        try {
            JSONArray providerArray = new JSONArray();
            if (currentUser != null) {
                for (UserInfo provider : currentUser.getProviderData()) {
                    JSONObject p = new JSONObject();
                    p.put("providerId", provider.getProviderId());
                    p.put("email", provider.getEmail());
                    providerArray.put(p);
                }
            }

            JSONObject authInfoJson = new JSONObject();
            authInfoJson.put("userId", currentUser != null ? currentUser.getUid() : JSONObject.NULL);
            authInfoJson.put("email", currentUser != null ? currentUser.getEmail() : JSONObject.NULL);
            authInfoJson.put("emailVerified", currentUser != null && currentUser.isEmailVerified());
            authInfoJson.put("tenantId", currentUser != null ? currentUser.getTenantId() : JSONObject.NULL);
            authInfoJson.put("providerInfo", providerArray);

            errorInfoJson.put("error", rootError != null && rootError.getMessage() != null
                    ? rootError.getMessage()
                    : String.valueOf(rootError));
            errorInfoJson.put("operationType", operationType.getValue());
            errorInfoJson.put("path", path);
            errorInfoJson.put("authInfo", authInfoJson);
        } catch (Exception ignored) {
            // Fallback to plain string representation
        }

        String jsonString = errorInfoJson.toString();
        Log.e("FirestoreError", "Firestore Error: " + jsonString);
        return jsonString;
    }
}
