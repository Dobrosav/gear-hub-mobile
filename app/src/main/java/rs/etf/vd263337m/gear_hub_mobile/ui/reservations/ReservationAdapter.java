package rs.etf.vd263337m.gear_hub_mobile.ui.reservations;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.model.Rental;

public class ReservationAdapter extends RecyclerView.Adapter<ReservationAdapter.ViewHolder> {

    public static class ReservationItem {
        public final Rental rental;
        public final String equipmentName;
        public final String dateSlotText;
        public final String windowHintText;
        public final boolean pickupReady;

        public ReservationItem(Rental rental, String equipmentName, String dateSlotText,
                               String windowHintText, boolean pickupReady) {
            this.rental = rental;
            this.equipmentName = equipmentName;
            this.dateSlotText = dateSlotText;
            this.windowHintText = windowHintText;
            this.pickupReady = pickupReady;
        }
    }

    public interface OnPickupClickListener {
        void onConfirmPickupClick(ReservationItem item);
    }

    private final List<ReservationItem> items = new ArrayList<>();
    private final OnPickupClickListener listener;

    public ReservationAdapter(OnPickupClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<ReservationItem> newItems) {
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
                .inflate(R.layout.item_reservation_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ReservationItem item = items.get(position);
        holder.tvName.setText(item.equipmentName);
        holder.tvDateSlot.setText(item.dateSlotText);
        holder.tvWindowHint.setText(item.windowHintText);

        if (item.pickupReady) {
            holder.tvStatus.setText("SPREMNO ZA PREUZIMANJE");
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_green));
            holder.btnPickup.setEnabled(true);
            holder.btnPickup.setBackgroundResource(R.drawable.bg_btn_primary);
            holder.btnPickup.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.white));
            holder.btnPickup.setText("POTVRDI PREUZIMANJE OPREME");
            holder.btnPickup.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onConfirmPickupClick(item);
                }
            });
        } else {
            holder.tvStatus.setText("ZAKAZANO");
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_amber));
            holder.btnPickup.setEnabled(false);
            holder.btnPickup.setBackgroundResource(R.drawable.bg_btn_disabled);
            holder.btnPickup.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.btn_disabled_text));
            holder.btnPickup.setText("POTVRDI PREUZIMANJE (ONEMOGUĆENO)");
            holder.btnPickup.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvStatus;
        final TextView tvDateSlot;
        final TextView tvWindowHint;
        final AppCompatButton btnPickup;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvResEquipmentName);
            tvStatus = itemView.findViewById(R.id.tvResStatusBadge);
            tvDateSlot = itemView.findViewById(R.id.tvResDateSlot);
            tvWindowHint = itemView.findViewById(R.id.tvResWindowHint);
            btnPickup = itemView.findViewById(R.id.btnConfirmPickup);
        }
    }
}
