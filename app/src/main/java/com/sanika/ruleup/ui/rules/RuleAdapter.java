package com.sanika.ruleup.ui.rules;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.sanika.ruleup.R;
import com.sanika.ruleup.model.Rule;

import java.util.List;

public class RuleAdapter extends RecyclerView.Adapter<RuleAdapter.RuleViewHolder> {

    Context context;
    List<Rule> ruleList;
    OnRuleClickListener listener;
    SharedPreferences prefs;

    public interface OnRuleClickListener {
        void onRuleClick(Rule rule);
    }

    public RuleAdapter(Context context, List<Rule> ruleList, OnRuleClickListener listener) {
        this.context = context;
        this.ruleList = ruleList;
        this.listener = listener;
        prefs = context.getSharedPreferences("RulePrefs", Context.MODE_PRIVATE);
    }

    @Override
    public RuleViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_rule, parent, false);
        return new RuleViewHolder(view);
    }

    @Override
    public void onBindViewHolder(RuleViewHolder holder, int position) {
        Rule rule = ruleList.get(position);
        holder.txtTitle.setText(rule.title);
        holder.txtDesc.setText(rule.description);

        boolean followed = prefs.getBoolean(rule.title, false);

        if (followed) {
            holder.indicator.setBackgroundColor(0xFF0D9488); // green
        } else {
            holder.indicator.setBackgroundColor(0xFFCBD5E1); // gray
        }

        holder.itemView.setOnClickListener(v -> listener.onRuleClick(rule));
    }

    @Override
    public int getItemCount() {
        return ruleList.size();
    }

    static class RuleViewHolder extends RecyclerView.ViewHolder {
        TextView txtTitle, txtDesc;
        View indicator;

        public RuleViewHolder(View itemView) {
            super(itemView);
            txtTitle = itemView.findViewById(R.id.txtRuleTitle);
            txtDesc = itemView.findViewById(R.id.txtRuleDesc);
            indicator = itemView.findViewById(R.id.indicator);
        }
    }
}
