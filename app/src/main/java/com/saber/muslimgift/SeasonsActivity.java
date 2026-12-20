package com.saber.muslimgift;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class SeasonsActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_seasons);
        TextView tv = findViewById(R.id.tvSeasonsContent);
        Prefs prefs = new Prefs(this);
        tv.setText(SeasonsUtil.buildSeasonsText(prefs));
        tv.setContentDescription(SeasonsUtil.buildSeasonsTextSpoken(prefs));
    }
}
