package org.dromara.kinline.util;

import com.nlf.calendar.LunarYear;
import com.nlf.calendar.Solar;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 打包时 surefire 按环境 @Tag 过滤测试，这里同时标 dev 和 prod */
@Tag("dev")
@Tag("prod")
class LunarBirthdayUtilsTest {

    @Test
    void normalDayMatchesLunarLibrary() {
        // 2026 年农历八月十五（中秋）是公历 9 月 25 日
        assertEquals(LocalDate.of(2026, 9, 25), LunarBirthdayUtils.solarBirthdayOf(2026, 8, 15));
    }

    @Test
    void missingThirtiethFallsBackToLastDayOfMonth() {
        // 找一个腊月只有 29 天的年份，腊月三十应提前到廿九
        int year = findYearWithShortTwelfthMonth();
        LocalDate expected = toLocal(com.nlf.calendar.Lunar.fromYmd(year, 12, 29).getSolar());
        assertEquals(expected, LunarBirthdayUtils.solarBirthdayOf(year, 12, 30));
    }

    @Test
    void leapMonthBirthUsesNormalMonth() {
        // 闰月出生的人只按正常月份过：结果与正常月份同一天一致
        LocalDate normal = LunarBirthdayUtils.solarBirthdayOf(2025, 6, 10);
        assertEquals(toLocal(com.nlf.calendar.Lunar.fromYmd(2025, 6, 10).getSolar()), normal);
    }

    @Test
    void nextBirthdayIsNeverBeforeFromDate() {
        LocalDate from = LocalDate.of(2026, 12, 5);
        LocalDate next = LunarBirthdayUtils.nextSolarBirthday(from, 11, 8);
        assertFalse(next.isBefore(from));
        assertTrue(next.isBefore(from.plusDays(400)));
    }

    private static int findYearWithShortTwelfthMonth() {
        for (int y = 2020; y < 2060; y++) {
            if (LunarYear.fromYear(y).getMonth(12).getDayCount() == 29) {
                return y;
            }
        }
        throw new IllegalStateException("未找到腊月 29 天的年份");
    }

    private static LocalDate toLocal(Solar s) {
        return LocalDate.of(s.getYear(), s.getMonth(), s.getDay());
    }
}
