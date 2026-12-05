package org.dromara.kinline.util;

import com.nlf.calendar.Lunar;
import com.nlf.calendar.LunarMonth;
import com.nlf.calendar.LunarYear;
import com.nlf.calendar.Solar;

import java.time.LocalDate;

/**
 * 农历生日换算。
 * <p>
 * 规则（客户已确认，按通俗习惯）：
 * <ul>
 *     <li>闰月出生的，按对应的正常月份过（如闰四月出生按四月过）；</li>
 *     <li>当年该月没有这一天（如腊月三十），提前到该月最后一天。</li>
 * </ul>
 */
public final class LunarBirthdayUtils {

    private LunarBirthdayUtils() {
    }

    /**
     * 计算某个农历生日在指定农历年对应的公历日期。
     *
     * @param lunarYear  要过生日的农历年
     * @param lunarMonth 出生农历月（1–12，闰月也传正常月份数字）
     * @param lunarDay   出生农历日（1–30）
     * @return 当年生日的公历日期
     */
    public static LocalDate solarBirthdayOf(int lunarYear, int lunarMonth, int lunarDay) {
        if (lunarMonth < 1 || lunarMonth > 12) {
            throw new IllegalArgumentException("农历月份必须在 1–12 之间: " + lunarMonth);
        }
        if (lunarDay < 1 || lunarDay > 30) {
            throw new IllegalArgumentException("农历日必须在 1–30 之间: " + lunarDay);
        }
        // 正常月份（正数）一定存在；lunar-java 中负数表示闰月，这里始终用正常月份
        LunarMonth month = LunarYear.fromYear(lunarYear).getMonth(lunarMonth);
        int day = Math.min(lunarDay, month.getDayCount());
        Solar solar = Lunar.fromYmd(lunarYear, lunarMonth, day).getSolar();
        return LocalDate.of(solar.getYear(), solar.getMonth(), solar.getDay());
    }

    /**
     * 从某个公历日期起（含当天），找到下一次农历生日的公历日期。
     */
    public static LocalDate nextSolarBirthday(LocalDate from, int lunarMonth, int lunarDay) {
        int lunarYear = Solar.fromYmd(from.getYear(), from.getMonthValue(), from.getDayOfMonth())
            .getLunar().getYear();
        // 公历一年最多跨两个农历年，往后看两年足够
        for (int y = lunarYear - 1; y <= lunarYear + 1; y++) {
            LocalDate d = solarBirthdayOf(y, lunarMonth, lunarDay);
            if (!d.isBefore(from)) {
                return d;
            }
        }
        return solarBirthdayOf(lunarYear + 2, lunarMonth, lunarDay);
    }
}
