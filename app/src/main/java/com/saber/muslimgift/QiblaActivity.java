package com.saber.muslimgift;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import android.app.Activity;

public class QiblaActivity extends Activity implements SensorEventListener {
    private ImageView imgArrow;
    private TextView tvDegree, tvHeading;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor magnetometer;
    private final float[] gravity = new float[3];
    private final float[] geomagnetic = new float[3];
    private boolean hasGravity;
    private boolean hasGeomagnetic;
    private double qiblaBearing = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qibla);
        imgArrow = findViewById(R.id.imgArrow);
        tvDegree = findViewById(R.id.tvQiblaDegree);
        tvHeading = findViewById(R.id.tvHeading);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        }
        computeQibla();
    }

    private void computeQibla() {
        Prefs prefs = new Prefs(this);
        double lat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(21.4225)));
        double lon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(39.8262)));
        if (!prefs.getBoolean("location_resolved", false) && !prefs.getBoolean("override_location", false)) {
            AutoLocationUpdater.updateAsync(this, true, this::recreate);
        }
        // try fresh location
        try {
            LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (lm != null && (android.os.Build.VERSION.SDK_INT < 23 || checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)) {
                Location loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (loc == null) loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                if (loc != null) { lat = loc.getLatitude(); lon = loc.getLongitude(); }
            }
        } catch (Exception ignored) {}
        qiblaBearing = bearingToKaaba(lat, lon);
        tvDegree.setText(String.format("زاوية القبلة من الشمال: %.1f°", qiblaBearing));
    }

    private double bearingToKaaba(double lat, double lon) {
        double kaabaLat = Math.toRadians(21.422487);
        double kaabaLon = Math.toRadians(39.826206);
        double latR = Math.toRadians(lat);
        double lonR = Math.toRadians(lon);
        double dLon = kaabaLon - lonR;
        double y = Math.sin(dLon);
        double x = Math.cos(latR) * Math.tan(kaabaLat) - Math.sin(latR) * Math.cos(dLon);
        double brng = Math.toDegrees(Math.atan2(y, x));
        return (brng + 360) % 360;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (accelerometer != null) sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        if (magnetometer != null) sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, gravity, 0, event.values.length);
            hasGravity = true;
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, geomagnetic, 0, event.values.length);
            hasGeomagnetic = true;
        }
        if (hasGravity && hasGeomagnetic) {
            float[] R = new float[9];
            float[] I = new float[9];
            if (SensorManager.getRotationMatrix(R, I, gravity, geomagnetic)) {
                float[] orientation = new float[3];
                SensorManager.getOrientation(R, orientation);
                float azimuth = (float) Math.toDegrees(orientation[0]);
                azimuth = (azimuth + 360) % 360;
                float rotation = (float) (qiblaBearing - azimuth);
                imgArrow.setRotation(rotation);
                tvHeading.setText(String.format("اتجاه الجهاز: %.0f°", azimuth));
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }
}
