package jp.ac.meijou.android.meijo_mobliea_progress.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

import jp.ac.meijou.android.meijo_mobliea_progress.R;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressCategory;

/** カテゴリ一覧の表示担当。表示に必要な文字列は呼び出し側で組み立てる。 */
class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

    static class Row {
        ProgressCategory category;
        String subtitle;
        String summary;
        int ratePercent;
    }

    interface Listener {
        void onCategoryClick(ProgressCategory category);
    }

    private final List<Row> rows = new ArrayList<>();
    private final Listener listener;

    CategoryAdapter(Listener listener) {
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
                .inflate(R.layout.item_category, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Row row = rows.get(position);
        holder.title.setText(row.category.title);
        holder.kind.setText(UiFormat.kindLabel(row.category));
        holder.subtitle.setText(row.subtitle);
        holder.summary.setText(row.summary);
        holder.progress.setProgress(row.ratePercent);
        holder.itemView.setOnClickListener(v -> listener.onCategoryClick(row.category));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView kind;
        final TextView subtitle;
        final TextView summary;
        final LinearProgressIndicator progress;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.categoryTitle);
            kind = itemView.findViewById(R.id.categoryKind);
            subtitle = itemView.findViewById(R.id.categorySubtitle);
            summary = itemView.findViewById(R.id.categorySummary);
            progress = itemView.findViewById(R.id.categoryProgress);
        }
    }
}
