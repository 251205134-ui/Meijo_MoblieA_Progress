package jp.ac.meijou.android.meijo_mobliea_progress.model;

/**
 * カテゴリの中身（例：「京都」「ランニング」）。
 * targetValue / completedAt はGOALアイテム固有で、DBでは goal_items テーブルに分けて保存する。
 */
public class ProgressItem {
    public long id;
    public long progressId;
    public String title = "";
    public String memo = "";
    /** 期限（epochミリ秒）。nullなら期限なし。 */
    public Long deadlineMillis;
    public long createdAtMillis;
    /** アーカイブ日時。nullなら現役。 */
    public Long archivedAtMillis;
    public int sortOrder;

    // GOAL固有
    /** 数値型の目標値。完了型ではnull。 */
    public Double targetValue;
    /** 完了日時。nullなら未完了。 */
    public Long completedAtMillis;

    public boolean isCompleted() {
        return completedAtMillis != null;
    }
}
