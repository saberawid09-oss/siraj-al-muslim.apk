package com.saber.muslimgift;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class MapPickerActivity extends Activity {
    private WebView webView;
    private TextView tvInfo;
    private double selLat;
    private double selLon;
    private String selName = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map_picker);

        webView = findViewById(R.id.webMap);
        tvInfo = findViewById(R.id.tvMapInfo);
        Button btnConfirm = findViewById(R.id.btnConfirmLocation);
        Button btnMyLocation = findViewById(R.id.btnMyLocation);
        Button btnClose = findViewById(R.id.btnCloseMap);

        Prefs prefs = new Prefs(this);
        selLat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(21.4225)));
        selLon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(39.8262)));
        updateInfo();

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);
        ws.setLoadWithOverviewMode(true);
        ws.setUseWideViewPort(true);
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new MapBridge(), "AndroidMap");
        webView.loadDataWithBaseURL("https://tile.openstreetmap.org/", buildHtml(selLat, selLon), "text/html", "utf-8", null);

        btnConfirm.setOnClickListener(v -> confirmSelection());
        btnMyLocation.setOnClickListener(v -> {
            Toast.makeText(this, "جارٍ تحديد موقعك الحالي...", Toast.LENGTH_SHORT).show();
            AutoLocationUpdater.updateAsync(this, true, () -> {
                Prefs p = new Prefs(this);
                selLat = Double.longBitsToDouble(p.getLong("lat", Double.doubleToLongBits(selLat)));
                selLon = Double.longBitsToDouble(p.getLong("lon", Double.doubleToLongBits(selLon)));
                selName = p.getString("location_detail", "");
                updateInfo();
                String js = String.format(Locale.US, "javascript:setPoint(%f,%f,true);", selLat, selLon);
                if (android.os.Build.VERSION.SDK_INT >= 19) webView.evaluateJavascript(js, null); else webView.loadUrl(js);
                Toast.makeText(this, "تم تحديث الموقع الحالي", Toast.LENGTH_SHORT).show();
            });
        });
        btnClose.setOnClickListener(v -> finish());
    }

    private void confirmSelection() {
        final double lat = selLat;
        final double lon = selLon;
        final String name = selName;
        Toast.makeText(this, "جارٍ حفظ الموقع المحدد...", Toast.LENGTH_SHORT).show();
        AutoLocationUpdater.applyManualLocationAsync(this, lat, lon, name, () -> {
            Prefs p = new Prefs(this);
            String detail = p.getString("location_detail", String.format(Locale.US, "%.5f, %.5f", lat, lon));
            Toast.makeText(MapPickerActivity.this, "تم حفظ الموقع: " + detail, Toast.LENGTH_LONG).show();
            setResult(RESULT_OK);
            finish();
        });
    }

    private void updateInfo() {
        String text = String.format(Locale.US, "الموقع المحدد: %.5f ، %.5f", selLat, selLon);
        if (selName != null && !selName.trim().isEmpty()) text = "الموقع المحدد: " + selName + "\n" + text;
        tvInfo.setText(text);
        tvInfo.setContentDescription(text);
    }

    private class MapBridge {
        @JavascriptInterface
        public void onPick(final double lat, final double lon, final String name) {
            runOnUiThread(() -> {
                selLat = lat;
                selLon = lon;
                selName = name == null ? "" : name;
                updateInfo();
            });
        }
    }

    private String buildHtml(double lat, double lon) {
        return "<!doctype html><html lang='ar' dir='rtl'><head><meta name='viewport' content='width=device-width,initial-scale=1.0,maximum-scale=5.0'/>"
                + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>"
                + "<style>html,body,#map{height:100%;margin:0;padding:0;font-family:sans-serif;background:#f3f3f3;}"
                + ".panel{position:absolute;z-index:1000;top:10px;left:10px;right:10px;display:flex;gap:6px;}"
                + ".panel input{flex:1;padding:12px;border-radius:10px;border:1px solid #bbb;font-size:16px;}"
                + ".panel button{padding:12px 14px;border-radius:10px;border:0;background:#0f6b4f;color:#fff;font-size:15px;font-weight:bold;}"
                + ".hint{position:absolute;z-index:1000;bottom:10px;left:10px;right:10px;background:rgba(255,255,255,.95);padding:10px;border-radius:10px;font-size:14px;color:#123;}"
                + "</style></head><body>"
                + "<div class='panel'><input id='q' placeholder='ابحث عن مدينة/منطقة (مثال: صنعاء، تعز، مكة)' aria-label='بحث عن مكان'/><button onclick='search()'>بحث</button></div>"
                + "<div id='map'></div>"
                + "<div class='hint'>اضغط على الخريطة أو حرّك المؤشر لتحديد موقعك بدقة، ثم اضغط \"اعتماد هذا الموقع\" داخل التطبيق.</div>"
                + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
                + "<script>"
                + "var map=L.map('map',{zoomControl:true}).setView([" + lat + "," + lon + "],13);"
                + "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'© OpenStreetMap'}).addTo(map);"
                + "var marker=L.marker([" + lat + "," + lon + "],{draggable:true}).addTo(map);"
                + "function report(lat,lon,name){if(window.AndroidMap)AndroidMap.onPick(lat,lon,name||'');}"
                + "function setPoint(lat,lon,pan){marker.setLatLng([lat,lon]); if(pan) map.setView([lat,lon],15); report(lat,lon,''); reverse(lat,lon);} "
                + "marker.on('dragend',function(e){var p=e.target.getLatLng(); report(p.lat,p.lng,''); reverse(p.lat,p.lng);});"
                + "map.on('click',function(e){setPoint(e.latlng.lat,e.latlng.lng,false);});"
                + "function reverse(lat,lon){fetch('https://nominatim.openstreetmap.org/reverse?format=jsonv2&accept-language=ar&lat='+lat+'&lon='+lon,{headers:{'Accept':'application/json'}})"
                + ".then(r=>r.json()).then(j=>{var n=(j&&j.display_name)?j.display_name:''; report(lat,lon,n);}).catch(()=>{});}"
                + "function search(){var q=document.getElementById('q').value.trim(); if(!q) return;"
                + "fetch('https://nominatim.openstreetmap.org/search?format=jsonv2&accept-language=ar&limit=1&q='+encodeURIComponent(q),{headers:{'Accept':'application/json'}})"
                + ".then(r=>r.json()).then(arr=>{if(arr&&arr.length>0){var it=arr[0]; var lat=parseFloat(it.lat),lon=parseFloat(it.lon); setPoint(lat,lon,true); report(lat,lon,it.display_name||q);} else {alert('لم يتم العثور على المكان');}})"
                + ".catch(()=>alert('تعذر البحث الآن، تحقق من الإنترنت'));}"
                + "report(" + lat + "," + lon + ",''); reverse(" + lat + "," + lon + ");"
                + "</script></body></html>";
    }
}
