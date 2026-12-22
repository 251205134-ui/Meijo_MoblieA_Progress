package jp.ac.meijou.android.meijo_mobliea_progress.domain;

import java.time.LocalDate;
import java.util.Set;

import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressCategory;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ScheduleType;

/**
 * 連続記録（ストリーク）の計算。
 * 今日まだやっていなくても、昨日まで続いていれば途切れた扱いにしない。
 */
public final class StreakCalculator {

    /** 無限に遡らないための上限（約10年）。 */
    private static final int MAX_LOOKBACK_DAYS = 3650;

    private StreakCalculator() {
    }

    /**
     * 現在の連続記録。
     * DAILY / WEEKDAYS は「連続した、やる日」の回数、
     * WEEKLY_COUNT は「目標回数を達成した週」の連続数。
     *
     * @param doneDates そのアイテムを記録した日付の集合
     */
    public static int currentStreak(ProgressCategory category, Set<LocalDate> doneDates, LocalDate today) {
        if (category.scheduleType == ScheduleType.WEEKLY_COUNT) {
            return weeklyStreak(category.targetPerWeek, doneDates, today);
        }
        return dailyStreak(category, doneDates, today);
    }

    private static int dailyStreak(ProgressCategory category, Set<LocalDate> doneDates, LocalDate today) {
        int streak = 0;
        LocalDate date = today;
        for (int i = 0; i < MAX_LOOKBACK_DAYS; i++) {
            if (HabitSchedule.isScheduledOn(category, date)) {
                if (doneDates.contains(date)) {
                    streak++;
                } else if (!date.equals(today)) {
                    // 今日はまだ猶予があるので、途切れとして数えない。
                    break;
                }
            }
            date = date.minusDays(1);
        }
        return streak;
    }

    private static int weeklyStreak(int targetPerWeek, Set<LocalDate> doneDates, LocalDate today) {
        if (targetPerWeek <= 0) {
            return 0;
        }
        int streak = 0;
        LocalDate weekStart = HabitSchedule.mondayOf(today);
        for (int i = 0; i < MAX_LOOKBACK_DAYS / 7; i++) {
            int count = 0;
            for (int d = 0; d < 7; d++) {
                if (doneDates.contains(weekStart.plusDays(d))) {
                    count++;
                }
            }
            if (count >= targetPerWeek) {
                streak++;
            } else if (i > 0) {
                // 今週（i==0）はまだ猶予がある。
                break;
            }
            weekStart = weekStart.minusWeeks(1);
        }
        return streak;
    }

    /** その週に記録した回数。 */
    public static int countInWeek(Set<LocalDate> doneDates, LocalDate anyDateInWeek) {
        LocalDate monday = HabitSchedule.mondayOf(anyDateInWeek);
        int count = 0;
        for (int d = 0; d < 7; d++) {
            if (doneDates.contains(monday.plusDays(d))) {
                count++;
            }
        }
        return count;
    }
}
