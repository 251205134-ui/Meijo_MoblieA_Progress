package jp.ac.meijou.android.meijo_mobliea_progress.ui;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import jp.ac.meijou.android.meijo_mobliea_progress.data.ProgressRepository;
import jp.ac.meijou.android.meijo_mobliea_progress.domain.HabitSchedule;
import jp.ac.meijou.android.meijo_mobliea_progress.domain.ProgressCalculator;
import jp.ac.meijou.android.meijo_mobliea_progress.domain.StreakCalculator;
import jp.ac.meijou.android.meijo_mobliea_progress.model.MeasureType;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressCategory;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressItem;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ScheduleType;

/** 画面表示用の文字列・進捗率の組み立て。 */
final class UiFormat {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.JAPAN);

    private UiFormat() {
    }

    static String kindLabel(ProgressCategory category) {
        return category.isHabit() ? "継続" : "目標";
    }

    static String categorySubtitle(ProgressCategory category) {
        StringBuilder sb = new StringBuilder();
        if (category.isHabit()) {
            sb.append(HabitSchedule.describe(category));
        } else if (category.measureType == MeasureType.NUMERIC) {
            sb.append("数値型");
            if (!category.unit.isEmpty()) {
                sb.append("（").append(category.unit).append("）");
            }
        } else {
            sb.append("完了型");
        }
        if (category.deadlineMillis != null) {
            sb.append(" ・ 期限 ").append(formatDate(category.deadlineMillis));
        }
        if (!category.memo.isEmpty()) {
            sb.append(" ・ ").append(category.memo);
        }
        return sb.toString();
    }

    /** カテゴリの進捗率（0.0〜1.0）。 */
    static double categoryRate(ProgressRepository repository, ProgressCategory category,
                               List<ProgressItem> items) {
        if (items.isEmpty()) {
            return 0.0;
        }
        if (category.isGoal()) {
            if (category.measureType == MeasureType.NUMERIC) {
                double sum = 0.0;
                for (ProgressItem item : items) {
                    sum += ProgressCalculator.numericRate(
                            repository.getNumericCurrentValue(item.id), item.targetValue);
                }
                return sum / items.size();
            }
            return ProgressCalculator.goalCompletionRate(items);
        }
        LocalDate today = LocalDate.now();
        int done = 0;
        for (ProgressItem item : items) {
            if (repository.isHabitDoneOn(item.id, today)) {
                done++;
            }
        }
        return (double) done / items.size();
    }

    static String categorySummary(ProgressRepository repository, ProgressCategory category,
                                  List<ProgressItem> items) {
        if (items.isEmpty()) {
            return "アイテムがありません";
        }
        if (category.isGoal()) {
            int completed = 0;
            for (ProgressItem item : items) {
                if (item.isCompleted()) {
                    completed++;
                }
            }
            return completed + " / " + items.size() + " 完了";
        }
        LocalDate today = LocalDate.now();
        int done = 0;
        for (ProgressItem item : items) {
            if (repository.isHabitDoneOn(item.id, today)) {
                done++;
            }
        }
        return "今日 " + done + " / " + items.size() + " 達成";
    }

    /** HABITアイテムの補足文（連続記録など）。 */
    static String habitItemSubtitle(ProgressRepository repository, ProgressCategory category,
                                    ProgressItem item) {
        LocalDate today = LocalDate.now();
        java.util.Set<LocalDate> doneDates = repository.getHabitDoneDates(item.id);
        int streak = StreakCalculator.currentStreak(category, doneDates, today);
        StringBuilder sb = new StringBuilder();
        if (category.scheduleType == ScheduleType.WEEKLY_COUNT) {
            int thisWeek = StreakCalculator.countInWeek(doneDates, today);
            sb.append("今週 ").append(thisWeek).append(" / ")
                    .append(category.targetPerWeek).append(" 回");
            sb.append(" ・ ");
            sb.append(streak).append("週連続達成");
        } else {
            sb.append(streak).append("回連続");
        }
        sb.append(itemMeta(item));
        return sb.toString();
    }

    /** アイテムの期限・メモの補足（なければ空文字）。 */
    static String itemMeta(ProgressItem item) {
        StringBuilder sb = new StringBuilder();
        if (item.deadlineMillis != null) {
            sb.append(" ・ 期限 ").append(formatDate(item.deadlineMillis));
        }
        if (item.memo != null && !item.memo.isEmpty()) {
            sb.append(" ・ ").append(item.memo);
        }
        return sb.toString();
    }

    /** 数値型GOALアイテムの補足文。 */
    static String numericItemSubtitle(ProgressRepository repository, ProgressCategory category,
                                      ProgressItem item) {
        double current = repository.getNumericCurrentValue(item.id);
        String target = item.targetValue == null ? "-" : formatNumber(item.targetValue);
        String text = formatNumber(current) + " / " + target + category.unit;
        if (item.isCompleted()) {
            text += " ・ 完了";
        }
        return text + itemMeta(item);
    }

    static String formatDate(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
                .toLocalDate().format(DATE_FORMAT);
    }

    static String formatNumber(double value) {
        if (value == Math.floor(value)) {
            return String.format(Locale.JAPAN, "%,d", (long) value);
        }
        return String.format(Locale.JAPAN, "%,.1f", value);
    }
}
