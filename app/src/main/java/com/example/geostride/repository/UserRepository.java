package com.example.geostride.repository;

import com.example.geostride.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class UserRepository {

    private static final String NODE_USERS = "users";

    private final DatabaseReference rootRef;
    private final FirebaseAuth auth;

    public interface OnUserLoadedListener {
        void onLoaded(User user);
        void onError(Exception e);
    }

    public interface OnSaveCompleteListener {
        void onSuccess();
        void onError(Exception e);
    }

    public UserRepository() {
        rootRef = FirebaseDatabase.getInstance().getReference();
        auth = FirebaseAuth.getInstance();
    }

    private String getCurrentUid() {
        if (auth.getCurrentUser() == null) return null;
        return auth.getCurrentUser().getUid();
    }

    private DatabaseReference userRef(String uid) {
        return rootRef.child(NODE_USERS).child(uid);
    }

    /**
     * Ambil data user (termasuk field goal) dari node /users/{uid}.
     */
    public void loadUser(OnUserLoadedListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        userRef(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user == null) {
                    user = new User();
                    user.setUid(uid);
                }
                listener.onLoaded(user);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                listener.onError(error.toException());
            }
        });
    }

    /**
     * Update target langkah harian saja.
     */
    public void updateTargetSteps(int targetSteps, OnSaveCompleteListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        userRef(uid).child("targetSteps").setValue(targetSteps)
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(listener::onError);
    }

    /**
     * Update jumlah gelas air yang sudah diminum hari ini + tanggal terakhir update
     * (dipakai untuk auto-reset counter tiap hari baru).
     */
    public void updateWaterProgress(int waterGlassesToday, String todayDateKey,
                                    OnSaveCompleteListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("waterGlassesToday", waterGlassesToday);
        updates.put("waterLastUpdatedDate", todayDateKey);

        userRef(uid).updateChildren(updates)
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(listener::onError);
    }

    /**
     * Update target gelas air per hari saja.
     */
    public void updateTargetWaterGlasses(int targetWaterGlasses, OnSaveCompleteListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        userRef(uid).child("targetWaterGlasses").setValue(targetWaterGlasses)
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(listener::onError);
    }

    /**
     * Update berat badan saat ini saja.
     */
    public void updateWeight(double weightKg, OnSaveCompleteListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        userRef(uid).child("weightKg").setValue(weightKg)
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(listener::onError);
    }

    /**
     * Update target berat badan (goal) saja.
     */
    public void updateTargetWeight(double targetWeightKg, OnSaveCompleteListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        userRef(uid).child("targetWeightKg").setValue(targetWeightKg)
                .addOnSuccessListener(unused -> listener.onSuccess())
                .addOnFailureListener(listener::onError);
    }
}