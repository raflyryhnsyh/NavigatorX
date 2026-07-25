package com.example.geostride.firebase;

import androidx.annotation.NonNull;

import com.example.geostride.models.User;
import com.google.firebase.database.*;

public class FirebaseDatabaseHelper {

    private final DatabaseReference userRef;

    public FirebaseDatabaseHelper() {
        userRef = FirebaseDatabase
                .getInstance()
                .getReference("users");
    }

    public void saveUser(User user,
                         DatabaseListener listener) {

        userRef.child(user.getUid())
                .setValue(user)
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(e ->
                        listener.onFailure(e.getMessage()));
    }

    public void getUser(String uid,
                        UserListener listener) {

        userRef.child(uid)
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        User user = snapshot.getValue(User.class);

                        listener.onSuccess(user);

                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {

                        listener.onFailure(error.getMessage());

                    }
                });

    }

    public void updateUserName(String uid, String fullName, DatabaseListener listener) {

        userRef.child(uid)
                .child("fullName")
                .setValue(fullName)
                .addOnSuccessListener(unused ->
                        listener.onSuccess())
                .addOnFailureListener(e ->
                        listener.onFailure(e.getMessage()));

    }

    public interface DatabaseListener {

        void onSuccess();

        void onFailure(String message);

    }

    public interface UserListener {

        void onSuccess(User user);

        void onFailure(String message);

    }

}