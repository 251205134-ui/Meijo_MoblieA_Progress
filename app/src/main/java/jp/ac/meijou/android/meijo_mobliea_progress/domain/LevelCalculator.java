package jp.ac.meijou.android.meijo_mobliea_progress.domain;

/**
 * 累計経験値からレベルを計算する。
 * レベルLからL+1に必要な経験値は 100 + 50*(L-1) で、少しずつ増える。
 */
public final class LevelCalculator {

    private LevelCalculator() {
    }

    /** そのレベルに到達するために必要な累計経験値。 */
    public static int expForLevelStart(int level) {
        if (level <= 1) {
            return 0;
        }
        int n = level - 1;
        return 100 * n + 25 * n * (n - 1);
    }

    /** 累計経験値から現在のレベルを求める。 */
    public static int levelForExp(int totalExp) {
        int level = 1;
        while (expForLevelStart(level + 1) <= totalExp) {
            level++;
        }
        return level;
    }

    /** 次のレベルまでにあと何経験値必要か。 */
    public static int expToNextLevel(int totalExp) {
        int level = levelForExp(totalExp);
        return expForLevelStart(level + 1) - totalExp;
    }

    /** 現在のレベル内での進み具合（0.0〜1.0）。経験値バー表示用。 */
    public static double progressInLevel(int totalExp) {
        int level = levelForExp(totalExp);
        int start = expForLevelStart(level);
        int next = expForLevelStart(level + 1);
        if (next <= start) {
            return 0.0;
        }
        return (double) (totalExp - start) / (next - start);
    }
}
