package jp.ac.meijou.android.meijo_mobliea_progress.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

import jp.ac.meijou.android.meijo_mobliea_progress.R;
import jp.ac.meijou.android.meijo_mobliea_progress.data.ProgressRepository;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressCategory;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressItem;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressKind;

/** カテゴリ一覧画面。 */
public class CategoryListFragment extends Fragment {

    private ProgressRepository repository;
    private CategoryAdapter adapter;
    private TextView emptyText;
    private ProgressKind filter;
    private boolean showArchived;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_category_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new ProgressRepository(requireContext());
        emptyText = view.findViewById(R.id.emptyText);

        RecyclerView list = view.findViewById(R.id.categoryList);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new CategoryAdapter(category -> {
            Intent intent = new Intent(requireContext(), CategoryDetailActivity.class);
            intent.putExtra(CategoryDetailActivity.EXTRA_CATEGORY_ID, category.id);
            startActivity(intent);
        });
        list.setAdapter(adapter);

        ChipGroup chips = view.findViewById(R.id.filterChips);
        chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            showArchived = checkedIds.contains(R.id.filterArchived);
            if (checkedIds.contains(R.id.filterHabit)) {
                filter = ProgressKind.HABIT;
            } else if (checkedIds.contains(R.id.filterGoal)) {
                filter = ProgressKind.GOAL;
            } else {
                filter = null;
            }
            refresh();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        List<CategoryAdapter.Row> rows = new ArrayList<>();
        for (ProgressCategory category : repository.getCategories(showArchived)) {
            if (showArchived && category.archivedAtMillis == null) {
                continue;
            }
            if (filter != null && category.kind != filter) {
                continue;
            }
            List<ProgressItem> items = repository.getItems(category.id);
            CategoryAdapter.Row row = new CategoryAdapter.Row();
            row.category = category;
            row.subtitle = UiFormat.categorySubtitle(category);
            row.summary = UiFormat.categorySummary(repository, category, items);
            row.ratePercent = (int) Math.round(
                    UiFormat.categoryRate(repository, category, items) * 100);
            rows.add(row);
        }
        adapter.setRows(rows);
        emptyText.setText(showArchived
                ? "アーカイブ済みのカテゴリはありません。"
                : "カテゴリがありません。右下の＋から追加できます。");
        emptyText.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
