package jp.ac.meijou.android.meijo_mobliea_progress.domain;

/** 経験値のルール。数値バランスは仮置きで、触ってから調整する。 */
public final class ExpRules {
    /** HABITアイテムを1回やったとき。 */
    public static final int HABIT_DONE = 10;
    /** GOALアイテムを完了したとき。 */
    public static final int ITEM_COMPLETED = 50;
    /** カテゴリの全アイテムを完了したときのボーナス。 */
    public static final int CATEGORY_COMPLETED = 100;
    /** 数値型で目標の100%分進んだときに相当する経験値。 */
    public static final int NUMERIC_FULL = 100;

    private ExpRules() {
    }

    /**
     * 数値型GOALで amount だけ進んだときの経験値。
     * 目標に対する割合で決め、最低1は入る。
     */
    public static int forNumericProgress(double amount, double targetValue) {
        if (amount <= 0 || targetValue <= 0) {
            return 0;
        }
        int exp = (int) Math.round(NUMERIC_FULL * amount / targetValue);
        return Math.max(1, exp);
    }
}
