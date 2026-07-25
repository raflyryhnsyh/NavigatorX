package com.example.geostride.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.geostride.models.RouteRecord;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Repository untuk operasi baca/tulis histori rekam jejak (route) ke Firebase Realtime Database.
 * Struktur: users/{uid}/route_sessions/{sessionId}
 */
public class RouteRepository {

    private static final String NODE_USERS = "users";
    private static final String NODE_SESSIONS = "route_sessions";

    private final DatabaseReference databaseRef;
    private final FirebaseAuth firebaseAuth;

    public interface OnRecordSavedListener {
        void onSaved(String sessionId);
        void onError(Exception e);
    }

    public interface OnRecordUpdatedListener {
        void onUpdated();
        void onError(Exception e);
    }

    public interface OnHistoryLoadedListener {
        void onLoaded(List<RouteRecord> records);
        void onError(Exception e);
    }

    public RouteRepository() {
        databaseRef = FirebaseDatabase.getInstance().getReference();
        firebaseAuth = FirebaseAuth.getInstance();
    }

    @Nullable
    private String getCurrentUid() {
        if (firebaseAuth.getCurrentUser() == null) {
            return null;
        }
        return firebaseAuth.getCurrentUser().getUid();
    }

    private DatabaseReference getSessionsRef(String uid) {
        return databaseRef
                .child(NODE_USERS)
                .child(uid)
                .child(NODE_SESSIONS);
    }

    /**
     * Simpan sesi rekam jejak yang sudah selesai (dipanggil sekali saat user menekan "Selesai",
     * karena versi ini foreground-only sehingga tidak perlu status ONGOING/resume).
     */
    public void saveSession(RouteRecord record, OnRecordSavedListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        record.setStatus("FINISHED");

        DatabaseReference newSessionRef = getSessionsRef(uid).push();
        String sessionId = newSessionRef.getKey();

        newSessionRef.setValue(record.toMap())
                .addOnSuccessListener(unused -> listener.onSaved(sessionId))
                .addOnFailureListener(listener::onError);
    }

    /**
     * Ambil daftar histori rute sekali (bukan realtime), diurutkan dari yang terbaru.
     */
    public void loadHistory(OnHistoryLoadedListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        getSessionsRef(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<RouteRecord> records = new ArrayList<>();

                for (DataSnapshot child : snapshot.getChildren()) {
                    RouteRecord record = child.getValue(RouteRecord.class);
                    if (record != null) {
                        record.setId(child.getKey());
                        records.add(record);
                    }
                }

                Collections.sort(records, new Comparator<RouteRecord>() {
                    @Override
                    public int compare(RouteRecord a, RouteRecord b) {
                        return Long.compare(b.getStartTimeMillis(), a.getStartTimeMillis());
                    }
                });

                listener.onLoaded(records);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(error.toException());
            }
        });
    }

    /**
     * Hapus satu sesi rute (opsional, kalau nanti mau ada fitur delete di history).
     */
    public void deleteSession(String sessionId, OnRecordUpdatedListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        getSessionsRef(uid).child(sessionId).removeValue()
                .addOnSuccessListener(unused -> listener.onUpdated())
                .addOnFailureListener(listener::onError);
    }
}