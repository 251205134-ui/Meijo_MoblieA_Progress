package jp.ac.meijou.android.meijo_mobliea_progress.model;

/**
 * 記録ログ1件。
 * 連続記録・累計経験値・数値型の現在値は、保存せずこのログから計算する。
 */
public class ActivityLog {
    public long id;
    public long progressId;
    /** 対象アイテム。カテゴリ単位の記録（全達成ボーナスなど）ではnull。 */
    public Long itemId;
    public LogType type;
    /** 数値型の加算量など。関係ない記録ではnull。 */
    public Double amount;
    /** この記録で得た経験値。記録した時点の値を保存する。 */
    public int expGained;
    public long occurredAtMillis;
    public String note = "";
}
