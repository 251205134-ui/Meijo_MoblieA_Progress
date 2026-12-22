package jp.ac.meijou.android.meijo_mobliea_progress.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;

import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressCategory;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ScheduleType;

/** HABITカテゴリのスケジュール判定。 */
public final class HabitSchedule {

    private HabitSchedule() {
    }

    /** 曜日ビットマスクのビット位置。月曜=0, ..., 日曜=6。 */
    public static int weekdayBit(DayOfWeek dayOfWeek) {
        return 1 << (dayOfWeek.getValue() - 1);
    }

    /**
     * その日が「やる日」かどうか。
     * WEEKLY_COUNT は曜日を問わないので、毎日が候補になる
     * （今週の目標回数に達しているかは呼び出し側で判定する）。
     */
    public static boolean isScheduledOn(ProgressCategory category, LocalDate date) {
        if (category.scheduleType == null) {
            return false;
        }
        switch (category.scheduleType) {
            case DAILY:
            case WEEKLY_COUNT:
                return true;
            case WEEKDAYS:
                return (category.weekdays & weekdayBit(date.getDayOfWeek())) != 0;
            default:
                return false;
        }
    }

    /** その日を含む週の月曜日。 */
    public static LocalDate mondayOf(LocalDate date) {
        return date.minusDays(date.getDayOfWeek().getValue() - 1L);
    }

    /** スケジュールの説明文（例：「毎日」「月・水・金」「週に3回」）。 */
    public static String describe(ProgressCategory category) {
        if (category.scheduleType == null) {
            return "";
        }
        switch (category.scheduleType) {
            case DAILY:
                return "毎日";
            case WEEKLY_COUNT:
                return "週に" + category.targetPerWeek + "回";
            case WEEKDAYS: {
                String[] names = {"月", "火", "水", "木", "金", "土", "日"};
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 7; i++) {
                    if ((category.weekdays & (1 << i)) != 0) {
                        if (sb.length() > 0) {
                            sb.append("・");
                        }
                        sb.append(names[i]);
                    }
                }
                return sb.length() == 0 ? "曜日未設定" : sb.toString();
            }
            default:
                return "";
        }
    }
}
