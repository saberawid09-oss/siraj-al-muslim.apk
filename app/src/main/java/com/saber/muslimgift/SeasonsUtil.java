package com.saber.muslimgift;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class SeasonsUtil {

    public static class SeasonTarget {
        public String name;
        public String remainingText;
        public String gregDateStr;
        public String note;
        public long days;
        public int targetHy, targetHm, targetHd;
    }

    public static String buildMainCountdown(Prefs prefs) {
        int offset = prefs.getInt("hijri_offset_days", 0);
        int[] todayH = HijriUtils.getHijriToday(offset);
        int hy = todayH[0], hm = todayH[1], hd = todayH[2];
        SeasonTarget next = nextSeason(hy, hm, hd);
        StringBuilder sb = new StringBuilder();
        sb.append("متبقي على ").append(next.name).append("\n");
        sb.append(next.remainingText);
        if (next.note != null && !next.note.isEmpty()) sb.append("\n").append(next.note);
        return sb.toString();
    }

    public static String buildMainCountdownSpoken(Prefs prefs) {
        int offset = prefs.getInt("hijri_offset_days", 0);
        int[] todayH = HijriUtils.getHijriToday(offset);
        SeasonTarget next = nextSeason(todayH[0], todayH[1], todayH[2]);
        return spokenTarget(next);
    }

    public static String buildSeasonsTextSpoken(Prefs prefs) {
        int offset = prefs.getInt("hijri_offset_days", 0);
        int[] todayH = HijriUtils.getHijriToday(offset);
        int hy = todayH[0], hm = todayH[1], hd = todayH[2];
        StringBuilder sb = new StringBuilder();
        sb.append(spokenTarget(nextSeason(hy, hm, hd)));
        SeasonTarget[] list = {
                targetFor(hy, hm, hd, 9, 1, "شهر رمضان المبارك"),
                targetFor(hy, hm, hd, 10, 1, "عيد الفطر المبارك"),
                targetFor(hy, hm, hd, 12, 1, "عشر ذي الحجة"),
                targetFor(hy, hm, hd, 12, 9, "يوم عرفة"),
                targetFor(hy, hm, hd, 12, 10, "عيد الأضحى المبارك"),
                targetFor(hy, hm, hd, 1, 1, "بداية العام الهجري"),
                targetFor(hy, hm, hd, 1, 9, "تاسوعاء"),
                targetFor(hy, hm, hd, 1, 10, "عاشوراء")
        };
        for (SeasonTarget t : list) sb.append(". ").append(spokenTarget(t));
        return sb.toString();
    }

    private static String spokenTarget(SeasonTarget t) {
        String s = "متبقي على " + t.name + " ";
        if (t.days <= 0) s += "اليوم بإذن الله";
        else s += t.remainingText;
        if (t.note != null && !t.note.isEmpty()) s += ". " + t.note;
        return s;
    }

    public static String buildSeasonsText(Prefs prefs) {
        int offset = prefs.getInt("hijri_offset_days", 0);
        int[] todayH = HijriUtils.getHijriToday(offset);
        int hy = todayH[0], hm = todayH[1], hd = todayH[2];
        SeasonTarget next = nextSeason(hy, hm, hd);
        StringBuilder sb = new StringBuilder();
        sb.append("متبقي على ").append(next.name).append("\n");
        sb.append(next.remainingText);
        if (next.note != null && !next.note.isEmpty()) sb.append("\n").append(next.note);
        sb.append("\n\n");
        sb.append(formatTarget(targetFor(hy, hm, hd, 9, 1, "شهر رمضان المبارك"))).append("\n\n");
        sb.append(formatTarget(targetFor(hy, hm, hd, 10, 1, "عيد الفطر المبارك"))).append("\n\n");
        sb.append(formatTarget(targetFor(hy, hm, hd, 12, 1, "عشر ذي الحجة"))).append("\n\n");
        sb.append(formatTarget(targetFor(hy, hm, hd, 12, 9, "يوم عرفة"))).append("\n\n");
        sb.append(formatTarget(targetFor(hy, hm, hd, 12, 10, "عيد الأضحى المبارك"))).append("\n\n");
        sb.append(formatTarget(targetFor(hy, hm, hd, 1, 1, "بداية العام الهجري"))).append("\n\n");
        sb.append(formatTarget(targetFor(hy, hm, hd, 1, 9, "تاسوعاء"))).append("\n\n");
        sb.append(formatTarget(targetFor(hy, hm, hd, 1, 10, "عاشوراء")));
        return sb.toString();
    }

    private static String formatTarget(SeasonTarget t) {
        String out = "• متبقي على " + t.name + "\n  " + t.remainingText;
        if (t.note != null && !t.note.isEmpty()) out += "\n  " + t.note;
        return out;
    }

    private static SeasonTarget nextSeason(int hy, int hm, int hd) {
        SeasonTarget[] candidates = new SeasonTarget[] {
                targetFor(hy, hm, hd, 1, 1, "بداية العام الهجري"),
                targetFor(hy, hm, hd, 1, 9, "تاسوعاء"),
                targetFor(hy, hm, hd, 1, 10, "عاشوراء"),
                targetFor(hy, hm, hd, 9, 1, "شهر رمضان المبارك"),
                targetFor(hy, hm, hd, 10, 1, "عيد الفطر المبارك"),
                targetFor(hy, hm, hd, 12, 1, "عشر ذي الحجة"),
                targetFor(hy, hm, hd, 12, 9, "يوم عرفة"),
                targetFor(hy, hm, hd, 12, 10, "عيد الأضحى المبارك")
        };
        SeasonTarget best = candidates[0];
        long bestDiff = diffDays(hy, hm, hd, best.targetHy, best.targetHm, best.targetHd);
        for (int i = 1; i < candidates.length; i++) {
            long d = diffDays(hy, hm, hd, candidates[i].targetHy, candidates[i].targetHm, candidates[i].targetHd);
            if (d < bestDiff) { bestDiff = d; best = candidates[i]; }
        }
        // set note
        String n = best.name;
        if (bestDiff == 0) {
            if (n.contains("رمضان")) best.note = "بلغنا الله صيامه وقيامه";
            else if (n.contains("الفطر") || n.contains("الأضحى")) best.note = "تقبل الله منا ومنكم صالح الأعمال";
            else if (n.contains("عرفة")) best.note = "تقبل الله منا ومنكم";
            else best.note = "تقبل الله منا ومنكم صالح الأعمال";
        } else {
            if (n.contains("رمضان")) best.note = "بلغنا الله صيامه وقيامه";
            else if (n.contains("الفطر")) best.note = "تقبل الله منا ومنكم صالح الأعمال";
            else if (n.contains("الأضحى")) best.note = "تقبل الله منا ومنكم صالح الأعمال";
            else if (n.contains("عرفة")) best.note = "بلغنا الله يوم عرفة";
            else best.note = "";
        }
        best.days = bestDiff;
        best.remainingText = formatRemaining(bestDiff);
        return best;
    }

    private static long diffDays(int curHy, int curHm, int curHd, int th, int tm, int td) {
        long todayDays = HijriUtils.dayNumberFromHijri(curHy, curHm, curHd);
        long targetDays = HijriUtils.dayNumberFromHijri(th, tm, td);
        long diff = targetDays - todayDays;
        return diff < 0 ? 0 : diff;
    }

    public static SeasonTarget targetFor(int curHy, int curHm, int curHd, int targetHm, int targetHd, String name) {
        int targetHy = curHy;
        if (curHm > targetHm || (curHm == targetHm && curHd > targetHd)) {
            targetHy = curHy + 1;
        }
        SeasonTarget t = new SeasonTarget();
        t.name = name;
        long todayDays = HijriUtils.dayNumberFromHijri(curHy, curHm, curHd);
        long targetDays = HijriUtils.dayNumberFromHijri(targetHy, targetHm, targetHd);
        long diff = targetDays - todayDays;
        if (diff < 0) {
            targetHy = curHy + 1;
            targetDays = HijriUtils.dayNumberFromHijri(targetHy, targetHm, targetHd);
            diff = targetDays - todayDays;
        }
        t.targetHy = targetHy; t.targetHm = targetHm; t.targetHd = targetHd;
        t.days = diff;
        t.remainingText = formatRemaining(diff);
        int[] g = HijriUtils.gregorianFromHijri(targetHy, targetHm, targetHd);
        Calendar c = Calendar.getInstance();
        c.set(g[0], g[1] - 1, g[2]);
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE d MMMM yyyy م", new Locale("ar"));
        t.gregDateStr = sdf.format(c.getTime());
        if (diff == 0) {
            t.remainingText = "اليوم بإذن الله";
            if (name.contains("رمضان")) t.note = "بلغنا الله وإياكم صيامه وقيامه.";
            else t.note = "تقبل الله منا ومنكم.";
        } else {
            if (name.contains("رمضان")) t.note = "نسأل الله أن يبلغنا رمضان.";
            else if (name.contains("الأضحى")) t.note = "نسأل الله أن يبلغنا عيد الأضحى.";
            else if (name.contains("الفطر")) t.note = "نسأل الله أن يبلغنا عيد الفطر.";
            else t.note = "نسأل الله القبول.";
        }
        return t;
    }

    private static String formatRemaining(long days) {
        if (days <= 0) return "اليوم بإذن الله";
        long months = days / 30;
        long remDays = days % 30;
        if (months > 0) {
            String m = (months == 1) ? "شهر" : (months + " شهر");
            if (remDays > 0) return m + " و " + remDays + " من الأيام " + days + " يوم";
            return m + " (" + days + " يوم)";
        }
        return days + " يوم";
    }
}
