package jp.ac.meijou.android.meijo_mobliea_progress.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ExpRulesTest {

    @Test
    public void numericProgressIsProportional() {
        assertEquals(10, ExpRules.forNumericProgress(10000, 100000));
        assertEquals(100, ExpRules.forNumericProgress(100000, 100000));
    }

    @Test
    public void numericProgressHasMinimumOne() {
        assertEquals(1, ExpRules.forNumericProgress(1, 100000));
    }

    @Test
    public void numericProgressRejectsNonPositive() {
        assertEquals(0, ExpRules.forNumericProgress(0, 100000));
        assertEquals(0, ExpRules.forNumericProgress(100, 0));
    }
}
