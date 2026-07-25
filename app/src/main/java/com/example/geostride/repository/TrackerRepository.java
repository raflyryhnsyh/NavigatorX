package com.example.geostride.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.geostride.models.TrackerRecord;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Repository untuk operasi baca/tulis histori Tracker ke Firebase Realtime Database.
 * Struktur: users/{uid}/tracker_sessions/{sessionId}
 * Juga mengupdate users/{uid}/totalSteps sebagai akumulasi semua sesi yang selesai.
 */
public class TrackerRepository {

    private static final String NODE_USERS = "users";
    private static final String NODE_SESSIONS = "tracker_sessions";
    private static final String NODE_TOTAL_STEPS = "totalSteps";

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
        void onLoaded(List<TrackerRecord> records);
        void onError(Exception e);
    }

    public interface OnOngoingSessionCheckedListener {
        /**
         * record bernilai null jika tidak ada sesi ONGOING yang tertinggal.
         */
        void onChecked(@Nullable TrackerRecord record);
        void onError(Exception e);
    }

    public interface OnTotalStepsLoadedListener {
        void onLoaded(long totalSteps);
        void onError(Exception e);
    }

    public TrackerRepository() {
        databaseRef = FirebaseDatabase.getInstance().getReference();
        firebaseAuth = FirebaseAuth.getInstance();
    }

    /**
     * Ambil UID user saat ini. Null jika belum login.
     */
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
     * Membuat sesi tracking baru dengan status ONGOING saat user menekan "Mulai".
     * Mengembalikan sessionId (key) lewat listener agar bisa dipakai untuk update saat "Selesai".
     */
    public void startSession(TrackerRecord record, OnRecordSavedListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        record.setStatus("ONGOING");

        DatabaseReference newSessionRef = getSessionsRef(uid).push();
        String sessionId = newSessionRef.getKey();

        newSessionRef.setValue(record.toMap())
                .addOnSuccessListener(unused -> listener.onSaved(sessionId))
                .addOnFailureListener(listener::onError);
    }

    /**
     * Update hanya field stepCount pada sesi yang sedang ONGOING,
     * dipanggil berkala selama tracking berjalan supaya progres tidak hilang
     * kalau fragment di-destroy (misal user pindah tab) sebelum sesi selesai.
     */
    public void updateStepCount(String sessionId, int stepCount) {
        String uid = getCurrentUid();
        if (uid == null || sessionId == null) return;

        getSessionsRef(uid)
                .child(sessionId)
                .child("stepCount")
                .setValue(stepCount);
    }

    /**
     * Update sesi yang sedang berjalan menjadi FINISHED, dengan data akhir
     * (jumlah langkah final, waktu selesai, lokasi akhir), dan menambahkan
     * jumlah langkah sesi ini ke totalSteps user.
     */
    public void finishSession(String sessionId, TrackerRecord record, OnRecordUpdatedListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        record.setStatus("FINISHED");

        getSessionsRef(uid)
                .child(sessionId)
                .setValue(record.toMap())
                .addOnSuccessListener(unused -> {
                    // Setelah sesi tersimpan, akumulasikan langkah ke totalSteps user
                    incrementTotalSteps(uid, record.getStepCount(), listener);
                })
                .addOnFailureListener(listener::onError);
    }

    /**
     * Menambah field totalSteps di users/{uid} secara aman memakai transaction,
     * supaya tidak bentrok kalau ada update bersamaan.
     */
    private void incrementTotalSteps(String uid, int stepsToAdd, OnRecordUpdatedListener listener) {

        DatabaseReference totalStepsRef = databaseRef
                .child(NODE_USERS)
                .child(uid)
                .child(NODE_TOTAL_STEPS);

        totalStepsRef.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData mutableData) {
                Long currentValue = mutableData.getValue(Long.class);
                long newValue = (currentValue == null ? 0 : currentValue) + stepsToAdd;
                mutableData.setValue(newValue);
                return Transaction.success(mutableData);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot currentData) {
                if (error != null) {
                    listener.onError(error.toException());
                } else {
                    listener.onUpdated();
                }
            }
        });
    }

    /**
     * Ambil nilai totalSteps user saat ini (sekali baca, bukan realtime).
     */
    public void getTotalSteps(OnTotalStepsLoadedListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        databaseRef
                .child(NODE_USERS)
                .child(uid)
                .child(NODE_TOTAL_STEPS)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Long value = snapshot.getValue(Long.class);
                        listener.onLoaded(value == null ? 0 : value);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        listener.onError(error.toException());
                    }
                });
    }

    /**
     * Listener realtime untuk totalSteps, supaya UI otomatis update kalau nilainya
     * berubah (misalnya dari device lain yang login dengan akun sama).
     * Ingat untuk memanggil removeTotalStepsListener() saat fragment di-destroy/pause.
     */
    public ValueEventListener listenTotalSteps(OnTotalStepsLoadedListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return null;
        }

        DatabaseReference totalStepsRef = databaseRef
                .child(NODE_USERS)
                .child(uid)
                .child(NODE_TOTAL_STEPS);

        ValueEventListener valueEventListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Long value = snapshot.getValue(Long.class);
                listener.onLoaded(value == null ? 0 : value);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(error.toException());
            }
        };

        totalStepsRef.addValueEventListener(valueEventListener);

        return valueEventListener;
    }

    /**
     * Hapus listener realtime totalSteps yang didaftarkan lewat listenTotalSteps().
     */
    public void removeTotalStepsListener(ValueEventListener listener) {
        String uid = getCurrentUid();
        if (uid == null || listener == null) return;

        databaseRef
                .child(NODE_USERS)
                .child(uid)
                .child(NODE_TOTAL_STEPS)
                .removeEventListener(listener);
    }

    /**
     * Cek apakah user punya sesi tracking yang masih berstatus ONGOING
     * (misalnya karena app ditutup / pindah fragment sebelum menekan Selesai).
     * Dipanggil saat TrackerFragment dibuat, supaya sesi bisa dilanjutkan (resume)
     * alih-alih hilang atau membuat sesi ganda.
     */
    public void checkOngoingSession(OnOngoingSessionCheckedListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return;
        }

        getSessionsRef(uid)
                .orderByChild("status")
                .equalTo("ONGOING")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        TrackerRecord ongoingRecord = null;

                        for (DataSnapshot child : snapshot.getChildren()) {
                            TrackerRecord record = child.getValue(TrackerRecord.class);
                            if (record != null) {
                                record.setId(child.getKey());
                                ongoingRecord = record; // ambil salah satu (harusnya cuma ada 1)
                            }
                        }

                        listener.onChecked(ongoingRecord);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        listener.onError(error.toException());
                    }
                });
    }

    /**
     * Ambil daftar histori tracking sekali (bukan realtime), diurutkan dari yang terbaru.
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
                List<TrackerRecord> records = new ArrayList<>();

                for (DataSnapshot child : snapshot.getChildren()) {
                    TrackerRecord record = child.getValue(TrackerRecord.class);
                    if (record != null) {
                        record.setId(child.getKey());
                        records.add(record);
                    }
                }

                // Urutkan dari yang terbaru (startTimeMillis descending)
                Collections.sort(records, new Comparator<TrackerRecord>() {
                    @Override
                    public int compare(TrackerRecord a, TrackerRecord b) {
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
     * Listener realtime opsional, jika ingin histori otomatis update tanpa refresh manual.
     * Ingat untuk memanggil getSessionsRef(uid).removeEventListener(listener) saat onPause/onDestroyView.
     */
    public ValueEventListener listenHistory(OnHistoryLoadedListener listener) {
        String uid = getCurrentUid();
        if (uid == null) {
            listener.onError(new IllegalStateException("User belum login"));
            return null;
        }

        ValueEventListener valueEventListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<TrackerRecord> records = new ArrayList<>();

                for (DataSnapshot child : snapshot.getChildren()) {
                    TrackerRecord record = child.getValue(TrackerRecord.class);
                    if (record != null) {
                        record.setId(child.getKey());
                        records.add(record);
                    }
                }

                Collections.sort(records, new Comparator<TrackerRecord>() {
                    @Override
                    public int compare(TrackerRecord a, TrackerRecord b) {
                        return Long.compare(b.getStartTimeMillis(), a.getStartTimeMillis());
                    }
                });

                listener.onLoaded(records);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(error.toException());
            }
        };

        getSessionsRef(uid).addValueEventListener(valueEventListener);

        return valueEventListener;
    }

    /**
     * Hapus listener realtime yang didaftarkan lewat listenHistory().
     */
    public void removeHistoryListener(ValueEventListener listener) {
        String uid = getCurrentUid();
        if (uid == null || listener == null) return;

        getSessionsRef(uid).removeEventListener(listener);
    }
}