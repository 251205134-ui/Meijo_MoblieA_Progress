package jp.ac.meijou.android.meijo_mobliea_progress.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressCategory;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressKind;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ScheduleType;

public class StreakCalculatorTest {

    private ProgressCategory habit(ScheduleType type) {
        ProgressCategory category = new ProgressCategory();
        category.kind = ProgressKind.HABIT;
        category.scheduleType = type;
        return category;
    }

    private Set<LocalDate> dates(LocalDate... dates) {
        Set<LocalDate> set = new HashSet<>();
        for (LocalDate date : dates) {
            set.add(date);
        }
        return set;
    }

    @Test
    public void dailyStreakCountsConsecutiveDays() {
        LocalDate today = LocalDate.of(2026, 12, 22);
        Set<LocalDate> done = dates(today, today.minusDays(1), today.minusDays(2));
        assertEquals(3, StreakCalculator.currentStreak(habit(ScheduleType.DAILY), done, today));
    }

    @Test
    public void dailyStreakHasGraceForToday() {
        LocalDate today = LocalDate.of(2026, 12, 22);
        // 今日はまだやっていないが、昨日・一昨日はやった。
        Set<LocalDate> done = dates(today.minusDays(1), today.minusDays(2));
        assertEquals(2, StreakCalculator.currentStreak(habit(ScheduleType.DAILY), done, today));
    }

    @Test
    public void dailyStreakBreaksOnMissedDay() {
        LocalDate today = LocalDate.of(2026, 12, 22);
        Set<LocalDate> done = dates(today, today.minusDays(2), today.minusDays(3));
        assertEquals(1, StreakCalculator.currentStreak(habit(ScheduleType.DAILY), done, today));
    }

    @Test
    public void weekdayStreakSkipsNonScheduledDays() {
        // 2026-12-22 は火曜日。月・水・金だけやる設定。
        LocalDate today = LocalDate.of(2026, 12, 22);
        ProgressCategory category = habit(ScheduleType.WEEKDAYS);
        category.weekdays = (1 << 0) | (1 << 2) | (1 << 4);
        // 月曜(21日)、金曜(18日)、水曜(16日)にやった。火曜の今日は対象外。
        Set<LocalDate> done = dates(
                LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 18),
                LocalDate.of(2026, 12, 16));
        assertEquals(3, StreakCalculator.currentStreak(category, done, today));
    }

    @Test
    public void weeklyStreakCountsAchievedWeeks() {
        // 2026-12-22 は火曜日。今週は月曜に1回、先週は2回やった。目標は週2回。
        LocalDate today = LocalDate.of(2026, 12, 22);
        ProgressCategory category = habit(ScheduleType.WEEKLY_COUNT);
        category.targetPerWeek = 2;
        Set<LocalDate> done = dates(
                LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 14),
                LocalDate.of(2026, 12, 16));
        // 今週はまだ未達成だが猶予があり、先週の達成で1週連続。
        assertEquals(1, StreakCalculator.currentStreak(category, done, today));
    }
}
