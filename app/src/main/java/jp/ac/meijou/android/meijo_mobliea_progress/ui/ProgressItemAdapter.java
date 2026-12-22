package jp.ac.meijou.android.meijo_mobliea_progress.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

import jp.ac.meijou.android.meijo_mobliea_progress.R;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressItem;

/** アイテム一覧の表示担当。 */
class ProgressItemAdapter extends RecyclerView.Adapter<ProgressItemAdapter.ViewHolder> {

    static class Row {
        ProgressItem item;
        String subtitle = "";
        String actionText = "";
        boolean actionEnabled = true;
        boolean showProgress;
        int ratePercent;
    }

    interface Listener {
        void onActionClick(ProgressItem item);

        void onItemLongClick(ProgressItem item);
    }

    private final List<Row> rows = new ArrayList<>();
    private final Listener listener;

    ProgressItemAdapter(Listener listener) {
        this.listener = listener;
    }

    void setRows(List<Row> newRows) {
        rows.clear();
        rows.addAll(newRows);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_progress_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Row row = rows.get(position);
        holder.title.setText(row.item.title);
        holder.subtitle.setText(row.subtitle);
        holder.actionButton.setText(row.actionText);
        holder.actionButton.setEnabled(row.actionEnabled);
        holder.actionButton.setOnClickListener(v -> listener.onActionClick(row.item));
        holder.progress.setVisibility(row.showProgress ? View.VISIBLE : View.GONE);
        holder.progress.setProgress(row.ratePercent);
        holder.itemView.setOnLongClickListener(v -> {
            listener.onItemLongClick(row.item);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final MaterialButton actionButton;
        final LinearProgressIndicator progress;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.itemTitle);
            subtitle = itemView.findViewById(R.id.itemSubtitle);
            actionButton = itemView.findViewById(R.id.itemActionButton);
            progress = itemView.findViewById(R.id.itemProgress);
        }
    }
}
