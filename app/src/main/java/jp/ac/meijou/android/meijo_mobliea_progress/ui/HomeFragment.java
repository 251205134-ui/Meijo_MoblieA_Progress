package jp.ac.meijou.android.meijo_mobliea_progress.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import jp.ac.meijou.android.meijo_mobliea_progress.R;
import jp.ac.meijou.android.meijo_mobliea_progress.data.ProgressRepository;
import jp.ac.meijou.android.meijo_mobliea_progress.domain.HabitSchedule;
import jp.ac.meijou.android.meijo_mobliea_progress.domain.LevelCalculator;
import jp.ac.meijou.android.meijo_mobliea_progress.domain.StreakCalculator;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressCategory;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressItem;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ScheduleType;

/** ホーム画面。レベル表示と、今日やる継続アイテムの一覧。 */
public class HomeFragment extends Fragment {

    private ProgressRepository repository;
    private LinearLayout todayContainer;
    private LinearLayout deadlineContainer;
    private TextView todayEmptyText;
    private TextView deadlineEmptyText;
    private TextView levelText;
    private TextView expText;
    private LinearProgressIndicator expProgress;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new ProgressRepository(requireContext());
        todayContainer = view.findViewById(R.id.todayContainer);
        deadlineContainer = view.findViewById(R.id.deadlineContainer);
        todayEmptyText = view.findViewById(R.id.todayEmptyText);
        deadlineEmptyText = view.findViewById(R.id.deadlineEmptyText);
        levelText = view.findViewById(R.id.levelText);
        expText = view.findViewById(R.id.expText);
        expProgress = view.findViewById(R.id.expProgress);
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        int totalExp = repository.getTotalExp();
        levelText.setText("レベル " + LevelCalculator.levelForExp(totalExp));
        expProgress.setProgress((int) Math.round(LevelCalculator.progressInLevel(totalExp) * 100));
        expText.setText("累計 " + totalExp + " EXP ・ 次のレベルまであと "
                + LevelCalculator.expToNextLevel(totalExp) + " EXP");

        LocalDate today = LocalDate.now();
        todayContainer.removeAllViews();
        deadlineContainer.removeAllViews();

        List<ProgressCategory> categories = repository.getCategories(false);
        int todayCount = 0;
        List<String> deadlineLines = new ArrayList<>();

        for (ProgressCategory category : categories) {
            List<ProgressItem> items = repository.getItems(category.id);
            if (category.isHabit() && HabitSchedule.isScheduledOn(category, today)) {
                for (ProgressItem item : items) {
                    if (category.scheduleType == ScheduleType.WEEKLY_COUNT) {
                        int thisWeek = StreakCalculator.countInWeek(
                                repository.getHabitDoneDates(item.id), today);
                        boolean doneToday = repository.isHabitDoneOn(item.id, today);
                        if (thisWeek >= category.targetPerWeek && !doneToday) {
                            continue;
                        }
                    }
                    todayContainer.addView(buildTodayRow(category, item, today));
                    todayCount++;
                }
            }
            if (category.isGoal()) {
                if (category.deadlineMillis != null) {
                    deadlineLines.add(UiFormat.formatDate(category.deadlineMillis)
                            + "　" + category.title);
                }
                for (ProgressItem item : items) {
                    if (item.deadlineMillis != null && !item.isCompleted()) {
                        deadlineLines.add(UiFormat.formatDate(item.deadlineMillis)
                                + "　" + category.title + " / " + item.title);
                    }
                }
            }
        }

        todayEmptyText.setVisibility(todayCount == 0 ? View.VISIBLE : View.GONE);

        deadlineLines.sort(Comparator.naturalOrder());
        for (String line : deadlineLines) {
            TextView textView = new TextView(requireContext());
            textView.setText(line);
            textView.setPadding(0, 8, 0, 8);
            deadlineContainer.addView(textView);
        }
        deadlineEmptyText.setVisibility(deadlineLines.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private View buildTodayRow(ProgressCategory category, ProgressItem item, LocalDate today) {
        View row = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_progress_item, todayContainer, false);
        TextView title = row.findViewById(R.id.itemTitle);
        TextView subtitle = row.findViewById(R.id.itemSubtitle);
        MaterialButton button = row.findViewById(R.id.itemActionButton);

        title.setText(item.title);
        subtitle.setText(category.title + " ・ "
                + UiFormat.habitItemSubtitle(repository, category, item));
        boolean doneToday = repository.isHabitDoneOn(item.id, today);
        button.setText(doneToday ? "取り消す" : "やった");
        button.setOnClickListener(v -> {
            if (repository.isHabitDoneOn(item.id, today)) {
                repository.undoHabitDone(item.id, today);
            } else {
                int exp = repository.recordHabitDone(item, today);
                if (exp > 0) {
                    Toast.makeText(requireContext(), "+" + exp + " EXP",
                            Toast.LENGTH_SHORT).show();
                }
            }
            refresh();
        });
        row.setOnClickListener(v -> openCategory(category.id));
        return row;
    }

    private void openCategory(long categoryId) {
        Intent intent = new Intent(requireContext(), CategoryDetailActivity.class);
        intent.putExtra(CategoryDetailActivity.EXTRA_CATEGORY_ID, categoryId);
        startActivity(intent);
    }
}
