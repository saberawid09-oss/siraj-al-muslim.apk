package com.saber.muslimgift;

import android.app.AlertDialog;
import android.content.Context;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.Toast;

import java.util.ArrayList;

public final class SoundPickerDialog {
    private SoundPickerDialog() {}

    public interface Callback { void onPicked(String name, String url); }

    private static final int PLAY = Menu.FIRST;
    private static final int STOP = Menu.FIRST + 1;
    private static final int PAUSE_RESUME = Menu.FIRST + 2;
    private static final int SET = Menu.FIRST + 3;
    private static final int DOWNLOAD = Menu.FIRST + 4;
    private static final int DELETE = Menu.FIRST + 5;

    public static void show(Context ctx, String title, String category, Callback cb) {
        show(ctx, title, SoundCatalog.getNames(category), SoundCatalog.getUrls(category), cb);
    }

    public static void show(Context ctx, String title, String[] names, String[] urls, Callback cb) {
        if (names == null || urls == null || names.length == 0) {
            Toast.makeText(ctx, "لا توجد أصوات", Toast.LENGTH_SHORT).show();
            return;
        }
        ArrayList<String> n = new ArrayList<>();
        ArrayList<String> u = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            if (i < urls.length && SoundDownloads.isLocal(urls[i])) {
                n.add(names[i]);
                u.add(urls[i]);
            }
        }
        for (int i = 0; i < names.length; i++) {
            if (i < urls.length && !SoundDownloads.isLocal(urls[i])) {
                n.add(names[i]);
                u.add(urls[i]);
            }
        }
        final String[] nn = n.toArray(new String[0]);
        final String[] uu = u.toArray(new String[0]);
        final ListView lv = new ListView(ctx);
        lv.setScrollbarFadingEnabled(false);
        lv.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_list_item_1, nn));
        final AlertDialog[] holder = new AlertDialog[1];
        lv.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= uu.length) return;
            showMenu(ctx, view, nn[position], uu[position], cb, holder[0]);
        });
        holder[0] = new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(lv)
                .setNegativeButton("إغلاق", null)
                .create();
        holder[0].show();
    }

    private static void showMenu(Context ctx, android.view.View anchor, String name, String url,
                                 Callback cb, AlertDialog dialog) {
        PopupMenu menu = new PopupMenu(ctx, anchor);
        Menu m = menu.getMenu();
        m.add(0, PLAY, 0, "تشغيل");
        m.add(0, STOP, 1, "إيقاف");
        if (AdhanPlayer.isPlaying()) m.add(0, PAUSE_RESUME, 2, "إيقاف مؤقت");
        else if (AdhanPlayer.isPaused()) m.add(0, PAUSE_RESUME, 2, "استئناف");
        m.add(0, SET, 3, "تعيين");
        boolean local = SoundDownloads.isLocal(url);
        boolean downloaded = !local && SoundDownloads.has(ctx, url);
        if (!local) m.add(0, downloaded ? DELETE : DOWNLOAD, 4, downloaded ? "حذف" : "تنزيل");
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == PLAY) play(ctx, name, url);
            else if (id == STOP) {
                AdhanPlayer.stop();
                Toast.makeText(ctx, "تم إيقاف الصوت", Toast.LENGTH_SHORT).show();
            } else if (id == PAUSE_RESUME) {
                if (AdhanPlayer.isPlaying()) {
                    AdhanPlayer.pause();
                    Toast.makeText(ctx, "تم إيقاف الصوت مؤقتاً", Toast.LENGTH_SHORT).show();
                } else {
                    AdhanPlayer.resume();
                    Toast.makeText(ctx, "تمت استعادة الصوت", Toast.LENGTH_SHORT).show();
                }
            } else if (id == SET) {
                if (cb != null) cb.onPicked(name, url);
                if (dialog != null && dialog.isShowing()) dialog.dismiss();
            } else if (id == DOWNLOAD) {
                long result = SoundDownloads.download(ctx, url, name, SoundDownloads.categoryFor(url));
                SoundDownloads.showDownloadResult(ctx, result, name);
            } else if (id == DELETE) {
                boolean removed = SoundDownloads.delete(ctx, url);
                Toast.makeText(ctx, removed ? "تم حذف التنزيل" : "تعذر حذف التنزيل", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
        menu.show();
    }

    private static void play(Context ctx, String name, String url) {
        if (url != null && url.startsWith("tts:")) {
            String phrase = TtsUtil.phraseFor(url);
            if (phrase == null || phrase.isEmpty()) {
                Toast.makeText(ctx, "لا يوجد نص لهذا الصوت", Toast.LENGTH_SHORT).show();
                return;
            }
            TtsUtil.speak(ctx, phrase);
            Toast.makeText(ctx, "التشغيل: " + name, Toast.LENGTH_SHORT).show();
            return;
        }
        String target = url;
        if (!SoundDownloads.isLocal(url)) {
            String local = SoundDownloads.localUri(ctx, url);
            if (local != null && !local.isEmpty()) target = local;
        }
        AdhanPlayer.play(ctx, target, name, "اضغط للإيقاف", "preview", null);
        Toast.makeText(ctx, "التشغيل: " + name, Toast.LENGTH_SHORT).show();
    }
}
