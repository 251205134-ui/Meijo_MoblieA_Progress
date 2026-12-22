package jp.ac.meijou.android.meijo_mobliea_progress.model;

/**
 * 進捗カテゴリ（例：「旅行」「日課」）。
 * 共通項目に加えて、種類に応じたルール項目を持つ。
 * HABITのときは scheduleType / weekdays / targetPerWeek を使い、
 * GOALのときは measureType / unit を使う。
 * DBでは共通部分と固有部分を別テーブルに分けて保存する（DESIGN.md参照）。
 */
public class ProgressCategory {
    public long id;
    public ProgressKind kind;
    public String title = "";
    public String memo = "";
    /** カードの色（ARGB）。 */
    public int color;
    /** 期限（epochミリ秒）。nullなら期限なし。 */
    public Long deadlineMillis;
    public long createdAtMillis;
    /** アーカイブ日時。nullなら現役。 */
    public Long archivedAtMillis;
    public int sortOrder;

    // HABIT固有
    public ScheduleType scheduleType;
    /** 曜日ビットマスク。月曜=1<<0, 火曜=1<<1, ..., 日曜=1<<6。 */
    public int weekdays;
    public int targetPerWeek;

    // GOAL固有
    public MeasureType measureType;
    public String unit = "";

    public boolean isHabit() {
        return kind == ProgressKind.HABIT;
    }

    public boolean isGoal() {
        return kind == ProgressKind.GOAL;
    }
}
