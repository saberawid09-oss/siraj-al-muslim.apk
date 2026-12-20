package com.saber.muslimgift;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class QuranReciters {
    public static final int TYPE_VERSE = 0;
    public static final int TYPE_SURAH_CDN = 1;
    public static final int TYPE_SURAH_MP3QURAN = 2;
    public static final int TYPE_SURAH_ARCHIVE = 3;

    public static final class Reciter {
        public final String id;
        public final String name;
        public final int type;
        public final String value;

        Reciter(String id, String name, int type, String value) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.value = value;
        }

        public boolean isSurahOnly() {
            return type != TYPE_VERSE;
        }

        public String audioForSurah(int surah) {
            if (type == TYPE_VERSE) return null;
            if (type == TYPE_SURAH_CDN) {
                return "https://cdn.islamic.network/quran/audio-surah/128/" + value + "/" + surah + ".mp3";
            }
            if (type == TYPE_SURAH_ARCHIVE) {
                return value + pad3(surah) + "-.mp3";
            }
            return value + pad3(surah) + ".mp3";
        }

        public String audioForAyah(int global, int surah) {
            if (type == TYPE_VERSE) {
                return "https://cdn.islamic.network/quran/audio/128/" + value + "/" + global + ".mp3";
            }
            return audioForSurah(surah);
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static final List<Reciter> ALL = build();

    public static List<Reciter> all() {
        return ALL;
    }

    public static Reciter find(String id) {
        if (id == null) return ALL.get(0);
        for (Reciter r : ALL) {
            if (r.id.equals(id)) return r;
        }
        return ALL.get(0);
    }

    public static int indexOf(String id) {
        for (int i = 0; i < ALL.size(); i++) {
            if (ALL.get(i).id.equals(id)) return i;
        }
        return 0;
    }

    private static List<Reciter> build() {
        List<Reciter> list = new ArrayList<>();
        addVerse(list, "ar.alafasy", "المشاري العفاسي");
        addVerse(list, "ar.mahermuaiqly", "ماهر المعيقلي");
        addVerse(list, "ar.abdulbasitmurattal", "عبد الباسط - مرتل");
        addVerse(list, "ar.minshawi", "محمد صديق المنشاوي");
        addVerse(list, "ar.minshawimujawwad", "المنشاوي - مجود");
        addVerse(list, "ar.husary", "محمود خليل الحصري");
        addVerse(list, "ar.husarymujawwad", "الحصري - مجود");
        addVerse(list, "ar.saoodshuraym", "سعود الشريم");
        addVerse(list, "ar.abdurrahmaansudais", "عبد الرحمن السديس");
        addVerse(list, "ar.hanirifai", "هاني الرفاعي");
        addVerse(list, "ar.ahmedajamy", "أحمد العجمي");
        addVerse(list, "ar.ibrahimakhbar", "إبراهيم الأخضر");
        addVerse(list, "ar.abdullahbasfar", "عبد الله بصفر");
        addVerse(list, "ar.muhammadayyoub", "محمد أيوب");
        addVerse(list, "ar.muhammadjibreel", "محمد جبريل");
        addVerse(list, "ar.abdulsamad", "عبد الصمد");
        addVerse(list, "ar.shaatree", "الشاطري");
        addVerse(list, "ar.hudhaify", "علي بن عبدالرحمن الحذيفي");
        add(list, "ar.alhusaynialazazichildren", "الحسيني العزازي مع الأطفال", TYPE_SURAH_CDN, "ar.alhusaynialazazichildren");
        add(list, "archive_minshawi_kids", "المنشاوي مع ترديد الأطفال", TYPE_SURAH_ARCHIVE,
                "https://archive.org/download/alminshawi--teacher-repeat-kids-high-quality-128kb/");
        addMp3(list, "حفص - الحصري مرتل", "https://cdn.mp3quran.net/audio/mahmoud-husary/r1/");
        addMp3(list, "حفص - الحصري مجود", "https://cdn.mp3quran.net/audio/mahmoud-husary/r2/");
        addMp3(list, "ورش - الحصري", "https://cdn.mp3quran.net/audio/mahmoud-husary/r3/");
        addMp3(list, "الدوري عن أبي عمرو - الحصري", "https://cdn.mp3quran.net/audio/mahmoud-husary/r4/");
        addMp3(list, "قالون - الحصري", "https://cdn.mp3quran.net/audio/mahmoud-husary/r5/");
        addMp3(list, "حفص - الحصري معلّم", "https://cdn.mp3quran.net/audio/mahmoud-husary/r6/");
        addMp3(list, "ورش - محمد عبدالكريم", "https://cdn.mp3quran.net/audio/muhammad-abdulkareem/r2/");
        addMp3(list, "حفص - محمد عبدالكريم", "https://cdn.mp3quran.net/audio/muhammad-abdulkareem/r1/");
        addMp3(list, "الدوري عن الكسائي - محمد عبدالحكيم", "https://cdn.mp3quran.net/audio/muhammad-abdullah/r2/");
        addMp3(list, "البزي وقنبل - محمد عبدالحكيم", "https://cdn.mp3quran.net/audio/muhammad-abdullah/r1/");
        addMp3(list, "الدوري عن أبي عمرو - مفتاح السلطني", "https://cdn.mp3quran.net/audio/muftah-saltani/r1/");
        addMp3(list, "الدوري عن الكسائي - مفتاح السلطني", "https://cdn.mp3quran.net/audio/muftah-saltani/r2/");
        addMp3(list, "حفص - مفتاح السلطني", "https://cdn.mp3quran.net/audio/muftah-saltani/r3/");
        addMp3(list, "ابن ذكوان - مفتاح السلطني", "https://cdn.mp3quran.net/audio/muftah-saltani/r5/");
        addMp3(list, "ورش - محمد سايد", "https://cdn.mp3quran.net/audio/muhammad-saayed/r1/");
        addMp3(list, "الدوري عن أبي عمرو - نورين صديق", "https://cdn.mp3quran.net/audio/noreen-siddiq/r1/");
        addMp3(list, "ورش - القارئ ياسين", "https://cdn.mp3quran.net/audio/yassen-jazairi/r1/");
        addMp3(list, "ورش - العيون الكوشي", "https://cdn.mp3quran.net/audio/laayoun-kouchi/r1/");
        addMp3(list, "ورش - إبراهيم الدوسري", "https://cdn.mp3quran.net/audio/ibrahim-dosari/r1/");
        addMp3(list, "حفص - إبراهيم الدوسري", "https://cdn.mp3quran.net/audio/ibrahim-dosari/r2/");
        addMp3(list, "قالون - أحمد الطرابلسي", "https://cdn.mp3quran.net/audio/ahmad-tarabulsi/r1/");
        addMp3(list, "حفص - أحمد الطرابلسي", "https://cdn.mp3quran.net/audio/ahmad-tarabulsi/r2/");
        addMp3(list, "ورش - عبد المجيب بنكيران", "https://cdn.mp3quran.net/audio/abdelmoujib-benkirane/r1/");
        addMp3(list, "محمد الفقيه", "https://cdn.mp3quran.net/audio/muhammad-faqih/r1/");
        addMp3(list, "فارس عباد", "https://cdn.mp3quran.net/audio/fares-abbad/r1/");
        addMp3(list, "عبد الولي الأركاني", "https://cdn.mp3quran.net/audio/abdulwali-arkani/r1/");
        addMp3(list, "إدريس أبكر", "https://cdn.mp3quran.net/audio/idrees-abkar/r1/");
        addMp3(list, "علي جابر", "https://cdn.mp3quran.net/audio/ali-jaber/r1/");
        addMp3(list, "علي عبدالرحمن الحذيفي - حفص", "https://cdn.mp3quran.net/audio/ali-hudhaifi/r1/");
        addMp3(list, "علي عبدالرحمن الحذيفي - قالون", "https://cdn.mp3quran.net/audio/ali-hudhaifi/r2/");
        addMp3(list, "علي عبدالرحمن الحذيفي - شعبة", "https://cdn.mp3quran.net/audio/ali-hudhaifi/r3/");
        return list;
    }

    private static void addVerse(List<Reciter> list, String id, String name) {
        add(list, id, name, TYPE_VERSE, id);
    }

    private static void addMp3(List<Reciter> list, String name, String base) {
        add(list, idForBase(base), name, TYPE_SURAH_MP3QURAN, base);
    }

    private static void add(List<Reciter> list, String id, String name, int type, String value) {
        list.add(new Reciter(id, name, type, value));
    }

    private static String idForBase(String base) {
        String s = base.replace("https://cdn.mp3quran.net/audio/", "");
        s = s.replace("/", "_");
        s = s.replaceAll("[^A-Za-z0-9_.-]", "_");
        while (s.endsWith("_")) s = s.substring(0, s.length() - 1);
        return "mp3_" + s;
    }

    private static String pad3(int n) {
        return String.format(Locale.US, "%03d", n);
    }
}
