package com.example.geostride.fragments;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.example.geostride.R;
import com.example.geostride.adapter.TrackerAdapter;
import com.example.geostride.models.TrackerRecord;
import com.example.geostride.repository.TrackerRepository;

import java.util.List;

/**
 * Fragment terpisah yang menampilkan SELURUH histori tracking user,
 * dibuka dari tombol "Lihat Semua" di TrackerFragment.
 */
public class TrackerHistoryFragment extends Fragment {

    private RecyclerView recyclerFullHistory;
    private TextView txtHistoryEmptyFull;
    private ImageButton btnBackHistory;

    private TrackerRepository trackerRepository;
    private TrackerAdapter trackerAdapter;

    public TrackerHistoryFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_tracker_history, container, false);

        recyclerFullHistory = view.findViewById(R.id.recyclerFullHistory);
        txtHistoryEmptyFull = view.findViewById(R.id.txtHistoryEmptyFull);
        btnBackHistory = view.findViewById(R.id.btnBackHistory);

        trackerRepository = new TrackerRepository();

        trackerAdapter = new TrackerAdapter();
        recyclerFullHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerFullHistory.setAdapter(trackerAdapter);

        btnBackHistory.setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        loadFullHistory();

        return view;
    }

    private void loadFullHistory() {

        trackerRepository.loadHistory(new TrackerRepository.OnHistoryLoadedListener() {
            @Override
            public void onLoaded(List<TrackerRecord> records) {

                if (!isAdded()) return;

                trackerAdapter.setRecords(records);

                txtHistoryEmptyFull.setVisibility(
                        records.isEmpty() ? View.VISIBLE : View.GONE
                );
            }

            @Override
            public void onError(Exception e) {

                if (!isAdded()) return;

                Toast.makeText(requireContext(),
                        "Gagal memuat histori: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
}