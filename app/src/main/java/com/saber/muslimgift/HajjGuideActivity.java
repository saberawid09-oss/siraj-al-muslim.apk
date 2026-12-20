package com.saber.muslimgift;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

public class HajjGuideActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
        ((TextView) findViewById(R.id.tvTitle)).setText("دليل الحاج والمعتمر");
        TextView sub = findViewById(R.id.tvSubtitle);
        sub.setVisibility(TextView.VISIBLE);
        sub.setText("دليل مفصّل وشامل - اضغط على الموضوع لقراءته");
        ListView lv = findViewById(R.id.listView);
        lv.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, HajjGuideData.TITLES));
        lv.setOnItemClickListener((p, v, pos, id) -> {
            TextView body = new TextView(this);
            body.setText(HajjGuideData.BODIES[pos]);
            body.setTextSize(17f);
            body.setTextIsSelectable(true);
            body.setPadding(24, 16, 24, 16);
            body.setContentDescription(HajjGuideData.TITLES[pos] + ". " + HajjGuideData.BODIES[pos]);
            new android.app.AlertDialog.Builder(this)
                    .setTitle(HajjGuideData.TITLES[pos])
                    .setView(body)
                    .setPositiveButton("إغلاق", null)
                    .show();
        });
        lv.setContentDescription("قائمة مواضيع دليل الحاج والمعتمر، " + HajjGuideData.TITLES.length + " موضوعاً");
    }
}
