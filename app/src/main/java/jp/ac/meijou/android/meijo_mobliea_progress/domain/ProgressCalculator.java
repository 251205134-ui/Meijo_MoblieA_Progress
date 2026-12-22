package jp.ac.meijou.android.meijo_mobliea_progress.domain;

import java.util.List;

import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressItem;

/** 進捗率の計算。 */
public final class ProgressCalculator {

    private ProgressCalculator() {
    }

    /** GOALカテゴリの完了率（0.0〜1.0）。アイテムがなければ0。 */
    public static double goalCompletionRate(List<ProgressItem> items) {
        if (items.isEmpty()) {
            return 0.0;
        }
        int completed = 0;
        for (ProgressItem item : items) {
            if (item.isCompleted()) {
                completed++;
            }
        }
        return (double) completed / items.size();
    }

    /** 数値型アイテムの進捗率（0.0〜1.0に丸める）。 */
    public static double numericRate(double currentValue, Double targetValue) {
        if (targetValue == null || targetValue <= 0) {
            return 0.0;
        }
        double rate = currentValue / targetValue;
        if (rate < 0.0) {
            return 0.0;
        }
        return Math.min(rate, 1.0);
    }
}
