package jp.ac.meijou.android.meijo_mobliea_progress.model;

/** HABITカテゴリのスケジュール方式。 */
public enum ScheduleType {
    /** 毎日。 */
    DAILY,
    /** 曜日指定（weekdaysのビットマスクで指定）。 */
    WEEKDAYS,
    /** 週に◯回（曜日は問わない）。 */
    WEEKLY_COUNT
}
