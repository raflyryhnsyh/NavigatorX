package com.example.geostride.firebase;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class FirebaseAuthHelper {

    private final FirebaseAuth firebaseAuth;

    public FirebaseAuthHelper() {
        firebaseAuth = FirebaseAuth.getInstance();
    }

    public FirebaseAuth getAuth() {
        return firebaseAuth;
    }

    public FirebaseUser getCurrentUser() {
        return firebaseAuth.getCurrentUser();
    }

    public boolean isLoggedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    public void login(String email,
                      String password,
                      AuthListener listener) {

        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        listener.onSuccess(firebaseAuth.getCurrentUser());

                    } else {

                        listener.onFailure(
                                task.getException() != null ?
                                        task.getException().getMessage()
                                        : "Login gagal"
                        );

                    }

                });

    }

    public void register(String email,
                         String password,
                         AuthListener listener) {

        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        listener.onSuccess(firebaseAuth.getCurrentUser());

                    } else {

                        listener.onFailure(
                                task.getException() != null ?
                                        task.getException().getMessage()
                                        : "Register gagal"
                        );

                    }

                });

    }

    public void resetPassword(String email,
                              SimpleListener listener) {

        firebaseAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        listener.onSuccess();

                    } else {

                        listener.onFailure(
                                task.getException() != null ?
                                        task.getException().getMessage()
                                        : "Gagal mengirim email"
                        );

                    }

                });

    }

    public void logout() {
        firebaseAuth.signOut();
    }

    public interface AuthListener {

        void onSuccess(@NonNull FirebaseUser user);

        void onFailure(String message);

    }

    public interface SimpleListener {

        void onSuccess();

        void onFailure(String message);

    }

}