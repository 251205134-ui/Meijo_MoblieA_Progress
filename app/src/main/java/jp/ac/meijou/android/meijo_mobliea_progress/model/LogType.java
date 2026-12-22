package jp.ac.meijou.android.meijo_mobliea_progress.model;

/** 記録ログの種類。 */
public enum LogType {
    /** HABITアイテムを1回やった。 */
    HABIT_DONE,
    /** 数値型GOALアイテムに量を加算した。 */
    VALUE_ADDED,
    /** GOALアイテムが完了した。 */
    ITEM_COMPLETED,
    /** カテゴリの全アイテムが完了した（ボーナス）。 */
    CATEGORY_COMPLETED
}
