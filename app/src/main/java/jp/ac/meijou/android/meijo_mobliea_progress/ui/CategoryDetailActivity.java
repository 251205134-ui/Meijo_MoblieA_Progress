package jp.ac.meijou.android.meijo_mobliea_progress.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.ArrayList;
import java.util.List;

import jp.ac.meijou.android.meijo_mobliea_progress.R;
import jp.ac.meijou.android.meijo_mobliea_progress.data.ProgressRepository;
import jp.ac.meijou.android.meijo_mobliea_progress.domain.HabitSchedule;
import jp.ac.meijou.android.meijo_mobliea_progress.domain.ProgressCalculator;
import jp.ac.meijou.android.meijo_mobliea_progress.domain.StreakCalculator;
import jp.ac.meijou.android.meijo_mobliea_progress.model.MeasureType;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressCategory;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressItem;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ScheduleType;

/** カテゴリ詳細画面。アイテム一覧と記録・完了操作。 */
public class CategoryDetailActivity extends AppCompatActivity {

    public static final String EXTRA_CATEGORY_ID = "category_id";

    private ProgressRepository repository;
    private long categoryId;
    private ProgressCategory category;
    private ProgressItemAdapter adapter;
    private TextView emptyText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_category_detail);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left + 48, systemBars.top + 48,
                    systemBars.right + 48, systemBars.bottom + 48);
            return insets;
        });

        repository = new ProgressRepository(this);
        categoryId = getIntent().getLongExtra(EXTRA_CATEGORY_ID, -1);
        emptyText = findViewById(R.id.emptyText);

        RecyclerView list = findViewById(R.id.itemList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProgressItemAdapter(new ProgressItemAdapter.Listener() {
            @Override
            public void onActionClick(ProgressItem item) {
                onItemAction(item);
            }

            @Override
            public void onItemLongClick(ProgressItem item) {
                showItemMenu(item);
            }
        });
        list.setAdapter(adapter);

        findViewById(R.id.addItemButton).setOnClickListener(v -> showAddItemDialog());
        findViewById(R.id.editCategoryButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, CategoryEditActivity.class);
            intent.putExtra(CategoryEditActivity.EXTRA_CATEGORY_ID, categoryId);
            startActivity(intent);
        });
        findViewById(R.id.archiveCategoryButton).setOnClickListener(v -> {
            if (category != null && category.archivedAtMillis != null) {
                repository.archiveCategory(categoryId, false);
                Toast.makeText(this, "アーカイブから戻しました", Toast.LENGTH_SHORT).show();
                refresh();
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle("アーカイブしますか？")
                    .setMessage("一覧から隠れます。記録は消えません。"
                            + "カテゴリ一覧の「アーカイブ」からいつでも戻せます。")
                    .setPositiveButton("アーカイブ", (dialog, which) -> {
                        repository.archiveCategory(categoryId, true);
                        finish();
                    })
                    .setNegativeButton("キャンセル", null)
                    .show();
        });
        findViewById(R.id.deleteCategoryButton).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("削除しますか？")
                        .setMessage("カテゴリとアイテム、記録がすべて消えます。元に戻せません。")
                        .setPositiveButton("削除", (dialog, which) -> {
                            repository.deleteCategory(categoryId);
                            finish();
                        })
                        .setNegativeButton("キャンセル", null)
                        .show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        category = repository.getCategory(categoryId);
        if (category == null) {
            finish();
            return;
        }
        List<ProgressItem> items = repository.getItems(categoryId);

        TextView title = findViewById(R.id.detailTitle);
        TextView subtitle = findViewById(R.id.detailSubtitle);
        TextView summary = findViewById(R.id.detailSummary);
        LinearProgressIndicator progress = findViewById(R.id.detailProgress);
        title.setText(category.title);
        subtitle.setText(UiFormat.kindLabel(category) + " ・ "
                + UiFormat.categorySubtitle(category));
        summary.setText(UiFormat.categorySummary(repository, category, items));
        progress.setProgress((int) Math.round(
                UiFormat.categoryRate(repository, category, items) * 100));

        MaterialButton archiveButton = findViewById(R.id.archiveCategoryButton);
        archiveButton.setText(category.archivedAtMillis != null
                ? "アーカイブから戻す" : "アーカイブ");
        if (category.archivedAtMillis != null) {
            subtitle.setText(subtitle.getText() + " ・ アーカイブ済み");
        }

        List<ProgressItemAdapter.Row> rows = new ArrayList<>();
        for (ProgressItem item : items) {
            rows.add(buildRow(item));
        }
        for (ProgressItem item : repository.getArchivedItems(categoryId)) {
            rows.add(buildRow(item));
        }
        adapter.setRows(rows);
        emptyText.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private ProgressItemAdapter.Row buildRow(ProgressItem item) {
        ProgressItemAdapter.Row row = new ProgressItemAdapter.Row();
        row.item = item;
        if (item.archivedAtMillis != null) {
            row.subtitle = "アーカイブ済み";
            row.actionText = "戻す";
            return row;
        }
        LocalDate today = LocalDate.now();
        if (category.isHabit()) {
            row.subtitle = UiFormat.habitItemSubtitle(repository, category, item);
            boolean doneToday = repository.isHabitDoneOn(item.id, today);
            if (!HabitSchedule.isScheduledOn(category, today)) {
                row.actionText = "今日はお休み";
                row.actionEnabled = false;
            } else if (doneToday) {
                row.actionText = "取り消す";
            } else if (category.scheduleType == ScheduleType.WEEKLY_COUNT
                    && StreakCalculator.countInWeek(
                            repository.getHabitDoneDates(item.id), today)
                            >= category.targetPerWeek) {
                row.actionText = "今週達成";
                row.actionEnabled = false;
            } else {
                row.actionText = "やった";
            }
        } else if (category.measureType == MeasureType.NUMERIC) {
            row.subtitle = UiFormat.numericItemSubtitle(repository, category, item);
            row.showProgress = true;
            row.ratePercent = (int) Math.round(ProgressCalculator.numericRate(
                    repository.getNumericCurrentValue(item.id), item.targetValue) * 100);
            row.actionText = item.isCompleted() ? "完了" : "追加";
            row.actionEnabled = !item.isCompleted();
        } else {
            row.subtitle = item.isCompleted()
                    ? "完了（" + UiFormat.formatDate(item.completedAtMillis) + "）"
                    : "未完了";
            row.subtitle += UiFormat.itemMeta(item);
            row.actionText = item.isCompleted() ? "取り消す" : "完了にする";
        }
        return row;
    }

    private void onItemAction(ProgressItem item) {
        if (item.archivedAtMillis != null) {
            repository.archiveItem(item.id, false);
            Toast.makeText(this, "アーカイブから戻しました", Toast.LENGTH_SHORT).show();
            refresh();
            return;
        }
        LocalDate today = LocalDate.now();
        if (category.isHabit()) {
            if (repository.isHabitDoneOn(item.id, today)) {
                repository.undoHabitDone(item.id, today);
            } else {
                int exp = repository.recordHabitDone(item, today);
                if (exp > 0) {
                    Toast.makeText(this, "+" + exp + " EXP", Toast.LENGTH_SHORT).show();
                }
            }
            refresh();
        } else if (category.measureType == MeasureType.NUMERIC) {
            showAddValueDialog(item);
        } else if (item.isCompleted()) {
            repository.uncompleteGoalItem(item);
            refresh();
        } else {
            int exp = repository.completeGoalItem(item);
            if (exp > 0) {
                Toast.makeText(this, "完了！ +" + exp + " EXP", Toast.LENGTH_SHORT).show();
            }
            refresh();
        }
    }

    private void showAddValueDialog(ProgressItem item) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("追加する量（" + category.unit + "）");
        new AlertDialog.Builder(this)
                .setTitle(item.title + " に追加")
                .setView(wrapWithPadding(input))
                .setPositiveButton("追加", (dialog, which) -> {
                    try {
                        double amount = Double.parseDouble(input.getText().toString());
                        int exp = repository.addGoalValue(item, amount);
                        if (exp > 0) {
                            Toast.makeText(this, "+" + exp + " EXP",
                                    Toast.LENGTH_SHORT).show();
                        }
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "数値を入力してください",
                                Toast.LENGTH_SHORT).show();
                    }
                    refresh();
                })
                .setNegativeButton("キャンセル", null)
                .show();
    }

    private void showAddItemDialog() {
        showItemEditDialog(null);
    }

    private void showItemMenu(ProgressItem item) {
        boolean archived = item.archivedAtMillis != null;
        boolean numeric = category.isGoal()
                && category.measureType == MeasureType.NUMERIC;
        List<String> actions = new ArrayList<>();
        actions.add("編集");
        if (numeric && !archived
                && repository.getNumericCurrentValue(item.id) > 0) {
            actions.add("直前の追加を取り消す");
        }
        actions.add(archived ? "アーカイブから戻す" : "アーカイブ");
        actions.add("削除");
        new AlertDialog.Builder(this)
                .setTitle(item.title)
                .setItems(actions.toArray(new String[0]), (dialog, which) -> {
                    String action = actions.get(which);
                    if (action.equals("編集")) {
                        showItemEditDialog(item);
                    } else if (action.equals("直前の追加を取り消す")) {
                        Double undone = repository.undoLastGoalValue(item);
                        if (undone != null) {
                            Toast.makeText(this,
                                    UiFormat.formatNumber(undone) + category.unit
                                            + " の追加を取り消しました",
                                    Toast.LENGTH_SHORT).show();
                        }
                        refresh();
                    } else if (action.equals("アーカイブから戻す")) {
                        repository.archiveItem(item.id, false);
                        refresh();
                    } else if (action.equals("アーカイブ")) {
                        repository.archiveItem(item.id, true);
                        refresh();
                    } else {
                        new AlertDialog.Builder(this)
                                .setTitle("削除しますか？")
                                .setMessage("アイテムとその記録が消えます。")
                                .setPositiveButton("削除", (d, w) -> {
                                    repository.deleteItem(item.id);
                                    refresh();
                                })
                                .setNegativeButton("キャンセル", null)
                                .show();
                    }
                })
                .show();
    }

    /** アイテムの追加・編集ダイアログ。existingがnullなら追加。 */
    private void showItemEditDialog(ProgressItem existing) {
        boolean numeric = category.isGoal()
                && category.measureType == MeasureType.NUMERIC;
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = 48;
        layout.setPadding(padding, padding / 2, padding, 0);

        EditText titleInput = new EditText(this);
        titleInput.setHint("アイテム名");
        if (existing != null) {
            titleInput.setText(existing.title);
        }
        layout.addView(titleInput);

        EditText memoInput = new EditText(this);
        memoInput.setHint("メモ（任意）");
        if (existing != null) {
            memoInput.setText(existing.memo);
        }
        layout.addView(memoInput);

        // 期限（任意）。ボタンで日付選択、長押しで解除。
        final Long[] deadline = {existing != null ? existing.deadlineMillis : null};
        MaterialButton deadlineButton = new MaterialButton(this);
        Runnable updateDeadlineText = () -> deadlineButton.setText(deadline[0] == null
                ? "期限を設定（任意）"
                : "期限：" + UiFormat.formatDate(deadline[0]) + "（長押しで解除）");
        updateDeadlineText.run();
        deadlineButton.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            if (deadline[0] != null) {
                calendar.setTimeInMillis(deadline[0]);
            }
            new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
                deadline[0] = LocalDate.of(year, month + 1, dayOfMonth)
                        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
                updateDeadlineText.run();
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)).show();
        });
        deadlineButton.setOnLongClickListener(v -> {
            deadline[0] = null;
            updateDeadlineText.run();
            return true;
        });
        layout.addView(deadlineButton);

        EditText targetInput = null;
        if (numeric) {
            targetInput = new EditText(this);
            targetInput.setHint("目標値（" + category.unit + "）");
            targetInput.setInputType(
                    InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            if (existing != null && existing.targetValue != null) {
                targetInput.setText(UiFormat.formatNumber(existing.targetValue)
                        .replace(",", ""));
            }
            layout.addView(targetInput);
        }
        final EditText finalTargetInput = targetInput;

        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "アイテムを追加" : "アイテムを編集")
                .setView(layout)
                .setPositiveButton("保存", (dialog, which) -> {
                    String title = titleInput.getText().toString().trim();
                    if (title.isEmpty()) {
                        Toast.makeText(this, "名前を入力してください",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    ProgressItem item = existing != null ? existing : new ProgressItem();
                    item.progressId = categoryId;
                    item.title = title;
                    item.memo = memoInput.getText().toString().trim();
                    item.deadlineMillis = deadline[0];
                    if (numeric) {
                        try {
                            item.targetValue = Double.parseDouble(
                                    finalTargetInput.getText().toString());
                        } catch (NumberFormatException e) {
                            Toast.makeText(this, "目標値を数値で入力してください",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }
                    if (existing == null) {
                        repository.insertItem(item, category.kind);
                    } else {
                        repository.updateItem(item, category.kind);
                    }
                    refresh();
                })
                .setNegativeButton("キャンセル", null)
                .show();
    }

    private View wrapWithPadding(View view) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 0);
        layout.addView(view);
        return layout;
    }
}
