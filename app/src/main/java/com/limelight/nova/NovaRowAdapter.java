package com.limelight.nova;

import android.database.DataSetObserver;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.limelight.AppView;
import com.limelight.R;
import com.limelight.grid.AppGridAdapter;

/**
 * NOVA: verbindet den bestehenden AppGridAdapter (Box-Art-Laden, Sortierung,
 * versteckte Apps) mit der horizontalen RecyclerView-Leiste.
 */
public class NovaRowAdapter extends RecyclerView.Adapter<NovaRowAdapter.Holder> {
    public interface Listener {
        void onAppClicked(View view, int position);
        void onAppFocused(View view, int position);
    }

    private final AppGridAdapter base;
    private final Listener listener;
    private final int accent;

    public NovaRowAdapter(AppGridAdapter base, int accent, Listener listener) {
        this.base = base;
        this.accent = accent;
        this.listener = listener;
        setHasStableIds(true);

        base.registerDataSetObserver(new DataSetObserver() {
            @Override
            public void onChanged() {
                notifyDataSetChanged();
            }

            @Override
            public void onInvalidated() {
                notifyDataSetChanged();
            }
        });
    }

    @Override
    public int getItemCount() {
        return base.getCount();
    }

    @Override
    public long getItemId(int position) {
        return ((AppView.AppObject) base.getItem(position)).app.getAppId();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.nova_app_tile, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        AppView.AppObject app = (AppView.AppObject) base.getItem(position);
        base.populateView(holder.itemView, holder.image, holder.mask, null, holder.text, holder.overlay, app);
        NovaTheme.applyFocus(holder.itemView, holder.itemView.hasFocus(), accent);

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onAppClicked(v, pos);
            }
        });
        holder.itemView.setOnFocusChangeListener((v, hasFocus) -> {
            NovaTheme.applyFocus(v, hasFocus, accent);
            int pos = holder.getBindingAdapterPosition();
            if (hasFocus && pos != RecyclerView.NO_POSITION) {
                listener.onAppFocused(v, pos);
            }
        });
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView image;
        final RelativeLayout mask;
        final ImageView overlay;
        final TextView text;

        Holder(View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.grid_image);
            mask = itemView.findViewById(R.id.grid_mask);
            overlay = itemView.findViewById(R.id.grid_overlay);
            text = itemView.findViewById(R.id.grid_text);
        }
    }
}
