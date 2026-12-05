package ir.karban.app;

import java.util.Calendar;

/** Lightweight Persian (Jalali) date conversion for the date range used by the app. */
public final class JalaliCalendar {
    private JalaliCalendar() { }

    public static int[] fromGregorian(int gy, int gm, int gd) {
        int[] gdm = {0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334};
        int gy2 = (gm > 2) ? gy + 1 : gy;
        long days = 355666L + 365L * gy
                + (gy2 + 3L) / 4L
                - (gy2 + 99L) / 100L
                + (gy2 + 399L) / 400L
                + gdm[gm - 1] + gd;
        int jy = (int) (-1595L + 33L * (days / 12053L));
        days %= 12053L;
        jy += (int) (4L * (days / 1461L));
        days %= 1461L;
        if (days > 365L) {
            jy += (int) ((days - 1L) / 365L);
            days = (days - 1L) % 365L;
        }
        int jm;
        int jd;
        if (days < 186L) {
            jm = 1 + (int) (days / 31L);
            jd = 1 + (int) (days % 31L);
        } else {
            jm = 7 + (int) ((days - 186L) / 30L);
            jd = 1 + (int) ((days - 186L) % 30L);
        }
        return new int[]{jy, jm, jd};
    }

    public static int[] toGregorian(int jy, int jm, int jd) {
        int y = jy + 1595;
        long days = -355668L + 365L * y + (y / 33L) * 8L + ((y % 33L) + 3L) / 4L + jd;
        if (jm < 7) days += (long) (jm - 1) * 31L;
        else days += (long) (jm - 7) * 30L + 186L;

        long gy = 400L * (days / 146097L);
        days %= 146097L;
        if (days > 36524L) {
            gy += 100L * ((--days) / 36524L);
            days %= 36524L;
            if (days >= 365L) days++;
        }
        gy += 4L * (days / 1461L);
        days %= 1461L;
        if (days > 365L) {
            gy += (days - 1L) / 365L;
            days = (days - 1L) % 365L;
        }
        int gd = (int) days + 1;
        boolean leap = (gy % 4L == 0L && gy % 100L != 0L) || gy % 400L == 0L;
        int[] sal = {0, 31, leap ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
        int gm = 1;
        while (gm <= 12 && gd > sal[gm]) {
            gd -= sal[gm];
            gm++;
        }
        return new int[]{(int) gy, gm, gd};
    }

    public static boolean isLeapYear(int jy) {
        int[] a = toGregorian(jy, 1, 1);
        int[] b = toGregorian(jy + 1, 1, 1);
        Calendar ca = Calendar.getInstance();
        ca.clear();
        ca.set(a[0], a[1] - 1, a[2]);
        Calendar cb = Calendar.getInstance();
        cb.clear();
        cb.set(b[0], b[1] - 1, b[2]);
        long diff = (cb.getTimeInMillis() - ca.getTimeInMillis()) / 86400000L;
        return diff == 366L;
    }

    public static int monthLength(int jy, int jm) {
        if (jm >= 1 && jm <= 6) return 31;
        if (jm >= 7 && jm <= 11) return 30;
        return isLeapYear(jy) ? 30 : 29;
    }
}
