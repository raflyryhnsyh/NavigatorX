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
import com.example.geostride.api.ForecastResponse;
import com.example.geostride.api.WeatherResponse;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HourlyForecastAdapter extends RecyclerView.Adapter<HourlyForecastAdapter.VH> {

    private final List<ForecastResponse.ForecastItem> items;
    private final SimpleDateFormat hourFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

    public HourlyForecastAdapter(List<ForecastResponse.ForecastItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_hourly_forecast, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        ForecastResponse.ForecastItem item = items.get(position);

        holder.txtHourTime.setText(hourFormat.format(new Date(item.getDt() * 1000L)));

        if (item.getMain() != null) {
            holder.txtHourTemp.setText(Math.round(item.getMain().getTemperature()) + "°");
        }

        if (item.getWeather() != null && !item.getWeather().isEmpty()) {
            WeatherResponse.Weather w = item.getWeather().get(0);
            Glide.with(holder.imgHourIcon.getContext())
                    .load(w.getIconUrl())
                    .into(holder.imgHourIcon);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView txtHourTime, txtHourTemp;
        ImageView imgHourIcon;

        VH(@NonNull View itemView) {
            super(itemView);
            txtHourTime = itemView.findViewById(R.id.txtHourTime);
            txtHourTemp = itemView.findViewById(R.id.txtHourTemp);
            imgHourIcon = itemView.findViewById(R.id.imgHourIcon);
        }
    }
}