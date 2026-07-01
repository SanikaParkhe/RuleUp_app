package com.sanika.ruleup.ui.dashboard;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.sanika.ruleup.R;
import com.sanika.ruleup.ui.map.ReportItem;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RecentReportAdapter extends RecyclerView.Adapter<RecentReportAdapter.RecentReportViewHolder> {

    private final List<ReportItem> items = new ArrayList<>();
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());

    public void submitList(List<ReportItem> reports) {
        items.clear();
        if (reports != null) {
            items.addAll(reports);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RecentReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recent_report, parent, false);
        return new RecentReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecentReportViewHolder holder, int position) {
        ReportItem item = items.get(position);
        holder.tvType.setText(item.getType() != null ? item.getType() : "Unknown");

        String subtitle = item.getDescription() != null && !item.getDescription().trim().isEmpty()
                ? item.getDescription()
                : (item.getAddress() != null ? item.getAddress() : "No details");
        holder.tvSubtitle.setText(subtitle);

        holder.tvTimestamp.setText(dateFormat.format(new Date(item.getTimestamp())));
        holder.viewTypeDot.setBackground(createDotDrawable(getTypeColor(item.getType())));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private int getTypeColor(String type) {
        if ("Garbage".equals(type)) return Color.parseColor("#EF4444");
        if ("Pothole".equals(type)) return Color.parseColor("#F59E0B");
        if ("Traffic".equals(type)) return Color.parseColor("#F97316");
        if ("Noise".equals(type)) return Color.parseColor("#8B5CF6");
        return Color.parseColor("#9CA3AF");
    }

    private GradientDrawable createDotDrawable(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        return drawable;
    }

    static class RecentReportViewHolder extends RecyclerView.ViewHolder {
        final View viewTypeDot;
        final TextView tvType;
        final TextView tvSubtitle;
        final TextView tvTimestamp;

        RecentReportViewHolder(@NonNull View itemView) {
            super(itemView);
            viewTypeDot = itemView.findViewById(R.id.viewTypeDot);
            tvType = itemView.findViewById(R.id.tvType);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
        }
    }
}
