package jp.ac.meijou.android.meijo_mobliea_progress.model;

/** GOALカテゴリの測り方。 */
public enum MeasureType {
    /** 完了型：アイテムが未完了／完了の2状態。 */
    COMPLETION,
    /** 数値型：アイテムごとに現在値／目標値を持つ。 */
    NUMERIC
}
