package com.example.geostride.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.geostride.R;
import com.example.geostride.models.TrackerRecord;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TrackerAdapter extends RecyclerView.Adapter<TrackerAdapter.TrackerViewHolder> {

    private List<TrackerRecord> records = new ArrayList<>();

    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());

    /**
     * Set daftar record yang ditampilkan. Pemotongan (collapsed/expanded)
     * dilakukan di Fragment sebelum memanggil method ini.
     */
    public void setRecords(List<TrackerRecord> newRecords) {
        this.records = newRecords != null ? newRecords : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TrackerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_tracker_history, parent, false);
        return new TrackerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TrackerViewHolder holder, int position) {
        TrackerRecord record = records.get(position);

        holder.txtHistoryDate.setText(
                DATE_FORMAT.format(record.getStartTimeMillis())
        );

        holder.txtHistorySteps.setText(
                record.getStepCount() + " langkah"
        );

        boolean isFinished = "FINISHED".equals(record.getStatus());

        holder.txtHistoryStatus.setText(isFinished ? "SELESAI" : "BERLANGSUNG");
        holder.txtHistoryStatus.setTextColor(
                isFinished
                        ? holder.itemView.getResources().getColor(R.color.primary)
                        : android.graphics.Color.parseColor("#FF9800")
        );

        if (isFinished) {
            long durationMinutes = record.getDurationMillis() / 1000 / 60;
            holder.txtHistoryDuration.setText("Durasi: " + durationMinutes + " menit");
            holder.txtHistoryDuration.setVisibility(View.VISIBLE);
        } else {
            holder.txtHistoryDuration.setVisibility(View.GONE);
        }

        holder.txtHistoryStartAddress.setText(
                "Mulai: " + safe(record.getStartAddress())
        );

        if (isFinished) {
            holder.txtHistoryEndAddress.setText(
                    "Selesai: " + safe(record.getEndAddress())
            );
            holder.txtHistoryEndAddress.setVisibility(View.VISIBLE);
        } else {
            holder.txtHistoryEndAddress.setVisibility(View.GONE);
        }
    }

    private String safe(String value) {
        return value == null || value.isEmpty() ? "-" : value;
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    static class TrackerViewHolder extends RecyclerView.ViewHolder {

        TextView txtHistoryDate;
        TextView txtHistoryStatus;
        TextView txtHistorySteps;
        TextView txtHistoryDuration;
        TextView txtHistoryStartAddress;
        TextView txtHistoryEndAddress;

        TrackerViewHolder(@NonNull View itemView) {
            super(itemView);
            txtHistoryDate = itemView.findViewById(R.id.txtHistoryDate);
            txtHistoryStatus = itemView.findViewById(R.id.txtHistoryStatus);
            txtHistorySteps = itemView.findViewById(R.id.txtHistorySteps);
            txtHistoryDuration = itemView.findViewById(R.id.txtHistoryDuration);
            txtHistoryStartAddress = itemView.findViewById(R.id.txtHistoryStartAddress);
            txtHistoryEndAddress = itemView.findViewById(R.id.txtHistoryEndAddress);
        }
    }
}