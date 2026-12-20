package com.saber.muslimgift;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public class MuezzinActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        startActivity(new Intent(this, SoundLibraryActivity.class));
        finish();
    }
}
