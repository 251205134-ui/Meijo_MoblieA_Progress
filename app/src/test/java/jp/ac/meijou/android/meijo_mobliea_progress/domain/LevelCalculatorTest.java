package jp.ac.meijou.android.meijo_mobliea_progress.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LevelCalculatorTest {

    @Test
    public void levelStartsAtOne() {
        assertEquals(1, LevelCalculator.levelForExp(0));
        assertEquals(1, LevelCalculator.levelForExp(99));
    }

    @Test
    public void levelUpThresholds() {
        // Lv2は100、Lv3は100+150=250、Lv4は250+200=450。
        assertEquals(2, LevelCalculator.levelForExp(100));
        assertEquals(2, LevelCalculator.levelForExp(249));
        assertEquals(3, LevelCalculator.levelForExp(250));
        assertEquals(4, LevelCalculator.levelForExp(450));
    }

    @Test
    public void expToNextLevel() {
        assertEquals(100, LevelCalculator.expToNextLevel(0));
        assertEquals(50, LevelCalculator.expToNextLevel(50));
        assertEquals(150, LevelCalculator.expToNextLevel(100));
    }

    @Test
    public void progressInLevel() {
        assertEquals(0.0, LevelCalculator.progressInLevel(0), 0.001);
        assertEquals(0.5, LevelCalculator.progressInLevel(50), 0.001);
        assertEquals(0.0, LevelCalculator.progressInLevel(100), 0.001);
    }
}
