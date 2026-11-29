package rs.etf.vd263337m.gear_hub_mobile.ui.catalog;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.model.Equipment;
import rs.etf.vd263337m.gear_hub_mobile.util.AssetImageLoader;
import rs.etf.vd263337m.gear_hub_mobile.util.FormatUtils;

public class EquipmentAdapter extends RecyclerView.Adapter<EquipmentAdapter.ViewHolder> {

    public interface OnEquipmentClickListener {
        void onEquipmentClick(Equipment equipment);
    }

    private final List<Equipment> items = new ArrayList<>();
    private final OnEquipmentClickListener listener;

    public EquipmentAdapter(OnEquipmentClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<Equipment> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_equipment_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Equipment eq = items.get(position);
        holder.tvName.setText(eq.name);
        holder.tvMeta.setText(eq.type + " • " + FormatUtils.formatCurrency(eq.hourlyRate) + " / sat");
        AssetImageLoader.loadInto(holder.itemView.getContext(), eq.photoUrl, holder.ivThumb);

        boolean isMaintenance = "MAINTENANCE".equals(eq.status);
        boolean isDisabled = "DISABLED".equals(eq.status);
        boolean isRented = "RENTED".equals(eq.status);

        if (isMaintenance || isDisabled) {
            holder.tvStatus.setText(isMaintenance ? "NA ODRŽAVANJU" : "ISKLJUČENO");
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_amber));
            holder.tvHint.setText("Privremeno nedostupno za rezervaciju");
            holder.tvOpenLink.setVisibility(View.GONE);
            holder.itemView.setOnClickListener(null);
            holder.itemView.setClickable(false);
        } else {
            holder.tvStatus.setText("DOSTUPNO");
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_green));
            holder.tvHint.setText(isRented ? "Slobodni termini sutra" : "Slobodni termini danas");
            holder.tvOpenLink.setVisibility(View.VISIBLE);
            holder.tvOpenLink.setPaintFlags(holder.tvOpenLink.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);

            View.OnClickListener openClick = v -> {
                if (listener != null) {
                    listener.onEquipmentClick(eq);
                }
            };
            holder.itemView.setOnClickListener(openClick);
            holder.tvOpenLink.setOnClickListener(openClick);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvStatus;
        final ImageView ivThumb;
        final TextView tvMeta;
        final TextView tvHint;
        final TextView tvOpenLink;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvEquipmentName);
            tvStatus = itemView.findViewById(R.id.tvEquipmentStatus);
            ivThumb = itemView.findViewById(R.id.ivEquipmentThumb);
            tvMeta = itemView.findViewById(R.id.tvEquipmentMeta);
            tvHint = itemView.findViewById(R.id.tvEquipmentAvailabilityHint);
            tvOpenLink = itemView.findViewById(R.id.tvOpenDetailsLink);
        }
    }
}
