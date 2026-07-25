package com.example.geostride.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.geostride.R;
import com.example.geostride.models.DailyForecastSummary;

import java.util.List;
import java.util.Locale;

public class DailyForecastAdapter extends RecyclerView.Adapter<DailyForecastAdapter.VH> {

    private final List<DailyForecastSummary> items;

    public DailyForecastAdapter(List<DailyForecastSummary> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_daily_forecast, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        DailyForecastSummary item = items.get(position);

        holder.txtDailyLabel.setText(item.dayLabel);
        holder.txtDailyDesc.setText(item.description);
        holder.txtDailyMinMax.setText(String.format(Locale.getDefault(),
                "%.0f° / %.0f°", item.minTemp, item.maxTemp));

        if (item.iconUrl != null && !item.iconUrl.isEmpty()) {
            Glide.with(holder.imgDailyIcon.getContext())
                    .load(item.iconUrl)
                    .into(holder.imgDailyIcon);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView txtDailyLabel, txtDailyDesc, txtDailyMinMax;
        ImageView imgDailyIcon;

        VH(@NonNull View itemView) {
            super(itemView);
            txtDailyLabel = itemView.findViewById(R.id.txtDailyLabel);
            txtDailyDesc = itemView.findViewById(R.id.txtDailyDesc);
            txtDailyMinMax = itemView.findViewById(R.id.txtDailyMinMax);
            imgDailyIcon = itemView.findViewById(R.id.imgDailyIcon);
        }
    }
}