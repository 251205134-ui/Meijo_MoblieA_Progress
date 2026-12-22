package jp.ac.meijou.android.meijo_mobliea_progress.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;

import jp.ac.meijou.android.meijo_mobliea_progress.R;
import jp.ac.meijou.android.meijo_mobliea_progress.data.ProgressRepository;
import jp.ac.meijou.android.meijo_mobliea_progress.model.MeasureType;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressCategory;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressKind;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ScheduleType;

/** カテゴリの追加・編集画面。種類を選ぶと入力項目が切り替わる。 */
public class CategoryEditActivity extends AppCompatActivity {

    public static final String EXTRA_CATEGORY_ID = "category_id";

    private ProgressRepository repository;
    private ProgressCategory editing;
    private Long deadlineMillis;

    private TextInputEditText titleInput;
    private TextInputEditText memoInput;
    private TextInputEditText weeklyCountInput;
    private TextInputEditText unitInput;
    private RadioGroup kindGroup;
    private RadioGroup scheduleGroup;
    private RadioGroup measureGroup;
    private View habitSection;
    private View goalSection;
    private View weekdayRow;
    private View weeklyCountLayout;
    private View unitLayout;
    private MaterialButton deadlineButton;
    private final CheckBox[] weekdayChecks = new CheckBox[7];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_category_edit);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        repository = new ProgressRepository(this);
        titleInput = findViewById(R.id.titleInput);
        memoInput = findViewById(R.id.memoInput);
        weeklyCountInput = findViewById(R.id.weeklyCountInput);
        unitInput = findViewById(R.id.unitInput);
        kindGroup = findViewById(R.id.kindGroup);
        scheduleGroup = findViewById(R.id.scheduleGroup);
        measureGroup = findViewById(R.id.measureGroup);
        habitSection = findViewById(R.id.habitSection);
        goalSection = findViewById(R.id.goalSection);
        weekdayRow = findViewById(R.id.weekdayRow);
        weeklyCountLayout = findViewById(R.id.weeklyCountLayout);
        unitLayout = findViewById(R.id.unitLayout);
        deadlineButton = findViewById(R.id.deadlineButton);
        int[] weekdayIds = {R.id.weekday0, R.id.weekday1, R.id.weekday2, R.id.weekday3,
                R.id.weekday4, R.id.weekday5, R.id.weekday6};
        for (int i = 0; i < 7; i++) {
            weekdayChecks[i] = findViewById(weekdayIds[i]);
        }

        kindGroup.setOnCheckedChangeListener((group, checkedId) -> updateSectionVisibility());
        scheduleGroup.setOnCheckedChangeListener((group, checkedId) -> updateSectionVisibility());
        measureGroup.setOnCheckedChangeListener((group, checkedId) -> updateSectionVisibility());

        deadlineButton.setOnClickListener(v -> showDeadlinePicker());
        findViewById(R.id.clearDeadlineButton).setOnClickListener(v -> {
            deadlineMillis = null;
            updateDeadlineButton();
        });
        findViewById(R.id.saveButton).setOnClickListener(v -> save());

        long categoryId = getIntent().getLongExtra(EXTRA_CATEGORY_ID, -1);
        if (categoryId >= 0) {
            editing = repository.getCategory(categoryId);
            if (editing != null) {
                fillFromCategory(editing);
            }
        }
        updateSectionVisibility();
        updateDeadlineButton();
    }

    private void fillFromCategory(ProgressCategory category) {
        TextView editTitle = findViewById(R.id.editTitle);
        editTitle.setText("カテゴリを編集");
        titleInput.setText(category.title);
        memoInput.setText(category.memo);
        deadlineMillis = category.deadlineMillis;

        // 種類は作成後に変更できない。
        kindGroup.check(category.isHabit() ? R.id.kindHabit : R.id.kindGoal);
        findViewById(R.id.kindHabit).setEnabled(false);
        findViewById(R.id.kindGoal).setEnabled(false);

        if (category.isHabit() && category.scheduleType != null) {
            switch (category.scheduleType) {
                case WEEKDAYS:
                    scheduleGroup.check(R.id.scheduleWeekdays);
                    break;
                case WEEKLY_COUNT:
                    scheduleGroup.check(R.id.scheduleWeekly);
                    break;
                default:
                    scheduleGroup.check(R.id.scheduleDaily);
                    break;
            }
            for (int i = 0; i < 7; i++) {
                weekdayChecks[i].setChecked((category.weekdays & (1 << i)) != 0);
            }
            if (category.targetPerWeek > 0) {
                weeklyCountInput.setText(String.valueOf(category.targetPerWeek));
            }
        } else if (category.isGoal() && category.measureType != null) {
            measureGroup.check(category.measureType == MeasureType.NUMERIC
                    ? R.id.measureNumeric : R.id.measureCompletion);
            unitInput.setText(category.unit);
        }
    }

    private void updateSectionVisibility() {
        boolean habit = kindGroup.getCheckedRadioButtonId() == R.id.kindHabit;
        habitSection.setVisibility(habit ? View.VISIBLE : View.GONE);
        goalSection.setVisibility(habit ? View.GONE : View.VISIBLE);

        int scheduleId = scheduleGroup.getCheckedRadioButtonId();
        weekdayRow.setVisibility(scheduleId == R.id.scheduleWeekdays
                ? View.VISIBLE : View.GONE);
        weeklyCountLayout.setVisibility(scheduleId == R.id.scheduleWeekly
                ? View.VISIBLE : View.GONE);

        unitLayout.setVisibility(measureGroup.getCheckedRadioButtonId() == R.id.measureNumeric
                ? View.VISIBLE : View.GONE);
    }

    private void showDeadlinePicker() {
        Calendar calendar = Calendar.getInstance();
        if (deadlineMillis != null) {
            calendar.setTimeInMillis(deadlineMillis);
        }
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            LocalDate date = LocalDate.of(year, month + 1, dayOfMonth);
            deadlineMillis = date.atStartOfDay(ZoneId.systemDefault())
                    .toInstant().toEpochMilli();
            updateDeadlineButton();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDeadlineButton() {
        deadlineButton.setText(deadlineMillis == null
                ? "期限を設定（任意）"
                : "期限：" + UiFormat.formatDate(deadlineMillis));
    }

    private void save() {
        String title = textOf(titleInput);
        if (title.isEmpty()) {
            Toast.makeText(this, "カテゴリ名を入力してください", Toast.LENGTH_SHORT).show();
            return;
        }

        ProgressCategory category = editing != null ? editing : new ProgressCategory();
        category.title = title;
        category.memo = textOf(memoInput);
        category.deadlineMillis = deadlineMillis;

        if (editing == null) {
            category.kind = kindGroup.getCheckedRadioButtonId() == R.id.kindHabit
                    ? ProgressKind.HABIT : ProgressKind.GOAL;
        }

        if (category.isHabit()) {
            int scheduleId = scheduleGroup.getCheckedRadioButtonId();
            if (scheduleId == R.id.scheduleWeekdays) {
                category.scheduleType = ScheduleType.WEEKDAYS;
                int weekdays = 0;
                for (int i = 0; i < 7; i++) {
                    if (weekdayChecks[i].isChecked()) {
                        weekdays |= (1 << i);
                    }
                }
                if (weekdays == 0) {
                    Toast.makeText(this, "曜日を1つ以上選んでください",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                category.weekdays = weekdays;
            } else if (scheduleId == R.id.scheduleWeekly) {
                category.scheduleType = ScheduleType.WEEKLY_COUNT;
                try {
                    category.targetPerWeek = Integer.parseInt(textOf(weeklyCountInput));
                    if (category.targetPerWeek < 1 || category.targetPerWeek > 7) {
                        throw new NumberFormatException();
                    }
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "週の回数は1〜7で入力してください",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
            } else {
                category.scheduleType = ScheduleType.DAILY;
            }
        } else {
            category.measureType = measureGroup.getCheckedRadioButtonId() == R.id.measureNumeric
                    ? MeasureType.NUMERIC : MeasureType.COMPLETION;
            category.unit = textOf(unitInput);
        }

        if (editing == null) {
            repository.insertCategory(category);
        } else {
            repository.updateCategory(category);
        }
        finish();
    }

    private String textOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
