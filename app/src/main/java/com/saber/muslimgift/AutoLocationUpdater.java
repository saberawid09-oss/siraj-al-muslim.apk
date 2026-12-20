package com.saber.muslimgift;

import android.content.Context;
import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class AutoLocationUpdater {
    public static final String ACTION_UPDATED = "com.saber.muslimgift.AUTO_LOCATION_UPDATED";

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final long MIN_INTERVAL_MS = 5 * 60 * 1000L;
    private static final double MOVE_THRESHOLD_DEG = 0.01;

    private AutoLocationUpdater() {}

    public static void updateAsync(final Context ctx, final boolean force, final Runnable callback) {
        final Context app = ctx.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                update(app, force, true);
            } catch (Exception ignored) {
            } finally {
                if (callback != null) MAIN.post(callback);
            }
        });
    }

    public static synchronized boolean update(Context ctx, boolean force, boolean reschedule) {
        Prefs p = new Prefs(ctx);
        if (!p.getBoolean("auto_location_enabled", true) && !force) return false;
        if (!force && !p.getBoolean("auto_location_travel_enabled", true)) return false;
        long last = p.getLong("auto_location_last_update", 0L);
        long now = System.currentTimeMillis();
        if (!force && now - last < MIN_INTERVAL_MS) return false;

        boolean online = isOnline(ctx);
        Result r = null;
        // 1) GPS + GPRS/NETWORK device location (works without internet)
        r = fromDeviceLocation(ctx);
        // 2) Internet IP providers (used when device location is unavailable)
        if (r == null && online) {
            r = fetchFromIpWhoIs();
            if (r == null) r = fetchFromIpApiCo();
            if (r == null) r = fetchFromIpApiCom();
            if (r == null) r = fetchFromIpInfo();
            if (r == null) r = fetchFromGeoPlugin();
        }
        // 3) Last trusted location or map pick (works completely offline)
        if (r == null) r = fromCached(ctx);
        if (r == null) {
            p.putString("auto_location_status", "تعذر تحديد الموقع. فعّل GPS أو الإنترنت، أو اختر الموقع من الخريطة.");
            try { ctx.sendBroadcast(new Intent(ACTION_UPDATED)); } catch (Exception ignored) {}
            return false;
        }

        // Reverse geocode for detailed address
        fillAddress(ctx, r);

        int tzMinutes = r.tzMinutes;
        int method = methodFor(r.countryCode, r.country);
        boolean locationChanged = moved(p, r.lat, r.lon);
        boolean methodChanged = !p.getBoolean("override_calc_method", false)
                && p.getInt("calc_method", PrayerCalc.METHOD_UMM_AL_QURA) != method;
        boolean timezoneChanged = tzMinutes != -999
                && !p.getBoolean("override_timezone", false)
                && p.getInt("timezone_offset_minutes", -999) != tzMinutes;

        p.putLong("auto_location_last_update", now);
        p.putLong("auto_location_lat", Double.doubleToLongBits(r.lat));
        p.putLong("auto_location_lon", Double.doubleToLongBits(r.lon));
        p.putString("auto_location_name", safe(r.displayName));
        p.putString("auto_location_city", safe(r.city));
        p.putString("auto_location_country", safe(r.country));
        p.putString("auto_location_country_code", safe(r.countryCode));
        p.putString("auto_location_detail", safe(r.detail));
        p.putLong("offline_location_lat", Double.doubleToLongBits(r.lat));
        p.putLong("offline_location_lon", Double.doubleToLongBits(r.lon));
        p.putString("offline_location_name", safe(r.displayName).isEmpty() ? safe(r.detail) : safe(r.displayName));
        p.putString("offline_location_detail", safe(r.detail).isEmpty() ? safe(r.displayName) : safe(r.detail));
        p.putInt("offline_location_timezone", tzMinutes);
        p.putLong("offline_location_saved_at", now);

        int nearestIdx = CityIndex.nearest(r.lat, r.lon);
        String nearestName = (nearestIdx >= 0 && nearestIdx < CityIndex.NAMES.length) ? CityIndex.NAMES[nearestIdx] : safe(r.displayName);
        if (!p.getBoolean("override_location", false)) {
            p.putInt("city_index", nearestIdx);
            p.putLong("lat", Double.doubleToLongBits(r.lat));
            p.putLong("lon", Double.doubleToLongBits(r.lon));
            String detail = safe(r.detail).isEmpty() ? nearestName : safe(r.detail);
            p.putString("city_name", nearestName);
            p.putString("location_detail", detail);
            p.putString("location_mode", "internet_auto");
            p.putBoolean("location_resolved", true);
        } else if (p.getInt("city_index", -1) < 0) {
            p.putInt("city_index", nearestIdx);
        }
        p.putString("auto_location_name", safe(r.displayName));
        p.putString("auto_location_detail", safe(r.detail).isEmpty() ? nearestName : safe(r.detail));
        p.putBoolean("auto_location_resolved", true);
        if (!p.getBoolean("override_calc_method", false)) p.putInt("calc_method", method);
        if (tzMinutes != -999 && !p.getBoolean("override_timezone", false)) {
            p.putInt("timezone_offset_minutes", tzMinutes);
            p.putBoolean("summer_time_enabled", false);
        }

        String tzLabel = tzMinutes == -999 ? "توقيت الجهاز" : formatTz(tzMinutes);
        String status = safe(r.displayName) + " • " + PrayerCalc.methodName(method) + " • " + tzLabel;
        p.putString("auto_location_status", status);

        if (reschedule && (force || locationChanged || methodChanged || timezoneChanged || !p.getBoolean("override_location", false))) {
            PrayerScheduler.scheduleAll(ctx);
            TakbeerScheduler.scheduleNext(ctx);
        }
        ctx.sendBroadcast(new Intent(ACTION_UPDATED).setPackage(ctx.getPackageName()));
        return true;
    }

    private static String formatTz(int minutes) {
        double h = minutes / 60.0;
        if (h == (long) h) return ((long) h) + " ساعة";
        return h + " ساعة";
    }

    private static class Result {
        double lat;
        double lon;
        String city = "";
        String country = "";
        String countryCode = "";
        String displayName = "";
        String detail = "";
        String source = "";
        int tzMinutes = -999;
    }

    private static Result fromDeviceLocation(Context ctx) {
        try {
            LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
            if (lm == null) return null;
            if (Build.VERSION.SDK_INT >= 23) {
                if (ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED
                        && ctx.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    return null;
                }
            }
            String[] providers = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER};
            Location best = null;
            String bestSource = "";
            for (String provider : providers) {
                try {
                    Location l = lm.getLastKnownLocation(provider);
                    if (better(l, best)) {
                        best = l;
                        bestSource = providerSource(provider);
                    }
                } catch (Exception ignored) {}
            }
            Location fresh = requestFreshLocation(ctx, lm, providers, 5000L);
            if (better(fresh, best)) {
                best = fresh;
                bestSource = fresh == null ? bestSource : "GPS/شبكة مباشر";
            }
            if (best == null) return null;
            Result r = new Result();
            r.lat = best.getLatitude();
            r.lon = best.getLongitude();
            r.displayName = "موقع الجهاز";
            r.detail = "";
            r.source = bestSource;
            r.tzMinutes = currentTzMinutes();
            return r;
        } catch (Exception e) {
            return null;
        }
    }

    private static String providerSource(String provider) {
        if (LocationManager.GPS_PROVIDER.equals(provider)) return "GPS";
        if (LocationManager.NETWORK_PROVIDER.equals(provider)) return "شبكة الجوال/واي فاي (GPRS)";
        return "مستشعر الجهاز";
    }

    private static boolean better(Location candidate, Location current) {
        if (candidate == null) return false;
        if (current == null) return true;
        if (candidate.hasAccuracy() && !current.hasAccuracy()) return true;
        if (!candidate.hasAccuracy() && current.hasAccuracy()) return false;
        if (candidate.hasAccuracy() && current.hasAccuracy()
                && candidate.getAccuracy() < current.getAccuracy() - 5f) return true;
        return candidate.getTime() > current.getTime() + 60 * 1000L;
    }

    private static Location requestFreshLocation(Context ctx, LocationManager lm, String[] providers, long timeoutMs) {
        final CountDownLatch latch = new CountDownLatch(1);
        final Location[] holder = new Location[1];
        final List<LocationListener> listeners = new ArrayList<>();
        LocationListener listener = new LocationListener() {
            @Override public void onLocationChanged(Location location) {
                if (better(location, holder[0])) holder[0] = location;
                latch.countDown();
            }
            @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
            @Override public void onProviderEnabled(String provider) {}
            @Override public void onProviderDisabled(String provider) { latch.countDown(); }
        };
        try {
            for (String provider : providers) {
                if (!lm.isProviderEnabled(provider)) continue;
                try {
                    lm.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper());
                    listeners.add(listener);
                } catch (Exception ignored) {}
            }
            if (listeners.isEmpty()) return null;
            try { latch.await(timeoutMs, TimeUnit.MILLISECONDS); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        } catch (Exception ignored) {
        } finally {
            for (int i = 0; i < listeners.size(); i++) {
                try { lm.removeUpdates(listeners.get(i)); } catch (Exception ignored) {}
            }
        }
        return holder[0];
    }

    private static int currentTzMinutes() {
        try {
            return java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60000;
        } catch (Exception e) {
            return -999;
        }
    }

    private static void fillAddress(Context ctx, Result r) {
        boolean online = isOnline(ctx);
        if (online) {
            try {
                if (Geocoder.isPresent()) {
                    Geocoder g = new Geocoder(ctx, new Locale("ar"));
                    List<Address> list = g.getFromLocation(r.lat, r.lon, 1);
                    if (list != null && !list.isEmpty()) applyAddress(r, list.get(0));
                }
            } catch (Exception ignored) {}
            if (r.detail == null || r.detail.trim().isEmpty() || "موقع الجهاز".equals(r.displayName)) {
                try { fillFromNominatim(r); } catch (Exception ignored) {}
            }
        }
        // Offline reverse lookup from the bundled place catalog
        if (r.city == null || r.city.trim().isEmpty() || r.country == null || r.country.trim().isEmpty()) {
            LocationTree.Place place = LocationTree.nearest(r.lat, r.lon, 2.5);
            if (place != null) {
                if (safe(r.country).isEmpty()) r.country = place.country;
                if (safe(r.city).isEmpty()) r.city = place.name;
                if (safe(r.countryCode).isEmpty()) r.countryCode = countryCode(place.country);
                if (safe(r.detail).isEmpty()) r.detail = place.displayName();
                if (safe(r.displayName).isEmpty() || "موقع الجهاز".equals(r.displayName)) r.displayName = place.displayName();
            }
        }
        if (r.displayName == null || r.displayName.trim().isEmpty() || "موقع الجهاز".equals(r.displayName)) {
            String dn = joinNonEmpty(" - ", r.city, r.country);
            if (!dn.isEmpty()) r.displayName = dn;
        }
        if (r.detail == null || r.detail.trim().isEmpty()) {
            r.detail = joinNonEmpty(" - ", r.city, r.country);
        }
        if ((r.detail == null || r.detail.trim().isEmpty()) && r.displayName != null) r.detail = r.displayName;
    }

    private static String countryCode(String name) {
        String n = safe(name);
        if (n.isEmpty()) return "";
        if (n.contains("اليمن")) return "YE";
        if (n.contains("السعودية")) return "SA";
        if (n.contains("مصر")) return "EG";
        if (n.contains("الإمارات")) return "AE";
        if (n.contains("الكويت")) return "KW";
        if (n.contains("قطر")) return "QA";
        if (n.contains("البحرين")) return "BH";
        if (n.contains("عُمان") || n.contains("عمان")) return "OM";
        if (n.contains("الأردن")) return "JO";
        if (n.contains("فلسطين")) return "PS";
        if (n.contains("لبنان")) return "LB";
        if (n.contains("سوريا")) return "SY";
        if (n.contains("العراق")) return "IQ";
        if (n.contains("المغرب")) return "MA";
        if (n.contains("الجزائر")) return "DZ";
        if (n.contains("تونس")) return "TN";
        if (n.contains("ليبيا")) return "LY";
        if (n.contains("السودان")) return "SD";
        if (n.contains("باكستان")) return "PK";
        if (n.contains("الهند")) return "IN";
        if (n.contains("أمريكا")) return "US";
        if (n.contains("كندا")) return "CA";
        if (n.contains("بريطانيا")) return "GB";
        if (n.contains("فرنسا")) return "FR";
        if (n.contains("تركيا")) return "TR";
        if (n.contains("إيران")) return "IR";
        if (n.contains("إندونيسيا")) return "ID";
        if (n.contains("ماليزيا")) return "MY";
        return "";
    }

    private static void applyAddress(Result r, Address a) {
        String country = safe(a.getCountryName());
        String admin = safe(a.getAdminArea());
        String subAdmin = safe(a.getSubAdminArea());
        String locality = safe(a.getLocality());
        String subLocality = safe(a.getSubLocality());
        String feature = safe(a.getFeatureName());
        String countryCode = safe(a.getCountryCode());

        if (r.country.isEmpty()) r.country = country;
        if (r.countryCode.isEmpty()) r.countryCode = countryCode;
        if (r.city.isEmpty()) r.city = !locality.isEmpty() ? locality : (!subAdmin.isEmpty() ? subAdmin : admin);

        String detail = "";
        boolean yemen = "YE".equalsIgnoreCase(countryCode) || "اليمن".equals(country);
        String adminLabel = yemen ? "محافظة " : "منطقة/ولاية ";
        String subLabel = yemen ? "مديرية " : "مقاطعة/مدينة ";
        if (!admin.isEmpty()) detail = appendDetail(detail, adminLabel + cleanAdmin(admin));
        if (!subAdmin.isEmpty() && !subAdmin.equals(admin)) detail = appendDetail(detail, subLabel + cleanAdmin(subAdmin));
        if (!locality.isEmpty() && !locality.equals(subAdmin) && !locality.equals(admin)) detail = appendDetail(detail, "مدينة " + locality);
        if (!subLocality.isEmpty() && !subLocality.equals(locality)) detail = appendDetail(detail, "حي/قرية " + subLocality);
        if (detail.isEmpty() && !feature.isEmpty() && !isNumberLike(feature)) detail = "موقع " + feature;
        if (!country.isEmpty() && !detail.contains(country)) detail = appendDetail(detail, country);
        r.detail = detail;

        String display = joinNonEmpty(" - ", !locality.isEmpty() ? locality : subAdmin, admin, country);
        if (display.isEmpty()) display = joinNonEmpty(" - ", r.city, r.country);
        if (!display.isEmpty()) r.displayName = display;
    }

    private static String cleanAdmin(String s) {
        if (s == null) return "";
        String t = s.trim();
        t = t.replace("Governorate", "").replace("District", "").replace("محافظة", "").replace("مديرية", "").trim();
        return t.isEmpty() ? s.trim() : t;
    }

    private static boolean isNumberLike(String s) {
        if (s == null) return true;
        String t = s.trim();
        if (t.isEmpty()) return true;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (!(Character.isDigit(c) || c == '.' || c == '-' || c == '+' || c == ' ')) return false;
        }
        return true;
    }

    private static void fillFromNominatim(Result r) throws Exception {
        String url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=" + r.lat + "&lon=" + r.lon + "&accept-language=ar";
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);
        conn.setRequestProperty("User-Agent", "SirajAlMuslim/1.11 (Android)");
        conn.setRequestProperty("Accept-Language", "ar");
        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        conn.disconnect();
        JSONObject o = new JSONObject(sb.toString());
        JSONObject a = o.optJSONObject("address");
        if (a == null) return;
        String country = safe(a.optString("country", ""));
        String state = safe(a.optString("state", a.optString("province", a.optString("state_district", ""))));
        String county = safe(a.optString("county", a.optString("district", a.optString("municipality", ""))));
        String city = safe(a.optString("city", a.optString("town", a.optString("village", a.optString("hamlet", "")))));
        String suburb = safe(a.optString("suburb", a.optString("neighbourhood", a.optString("quarter", ""))));
        if (r.country.isEmpty()) r.country = country;
        if (r.city.isEmpty()) r.city = !city.isEmpty() ? city : county;
        if (r.countryCode.isEmpty()) r.countryCode = safe(a.optString("country_code", ""));
        String detail = "";
        boolean yemen = "YE".equalsIgnoreCase(r.countryCode) || "اليمن".equals(country);
        String adminLabel = yemen ? "محافظة " : "منطقة/ولاية ";
        String subLabel = yemen ? "مديرية " : "مقاطعة/مدينة ";
        if (!state.isEmpty()) detail = appendDetail(detail, adminLabel + cleanAdmin(state));
        if (!county.isEmpty() && !county.equals(state)) detail = appendDetail(detail, subLabel + cleanAdmin(county));
        if (!city.isEmpty() && !city.equals(county)) detail = appendDetail(detail, "مدينة " + city);
        if (!suburb.isEmpty() && !suburb.equals(city)) detail = appendDetail(detail, "حي/قرية " + suburb);
        if (!country.isEmpty()) detail = appendDetail(detail, country);
        if (!detail.isEmpty()) r.detail = detail;
        String display = joinNonEmpty(" - ", !city.isEmpty() ? city : county, state, country);
        if (!display.isEmpty()) r.displayName = display;
    }

    private static String appendDetail(String base, String part) {
        if (part == null || part.trim().isEmpty()) return base;
        if (base == null || base.trim().isEmpty()) return part.trim();
        if (base.contains(part.trim())) return base;
        return base + " - " + part.trim();
    }

    private static String joinNonEmpty(String sep, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p == null) continue;
            String t = p.trim();
            if (t.isEmpty()) continue;
            if (sb.length() > 0) sb.append(sep);
            sb.append(t);
        }
        return sb.toString();
    }

    private static Result fetchFromIpWhoIs() {
        try {
            JSONObject o = fetchJson("https://ipwho.is/?fields=success,message,country,country_code,city,latitude,longitude,timezone");
            if (o == null || !o.optBoolean("success", false)) return null;
            Result r = new Result();
            r.lat = o.getDouble("latitude");
            r.lon = o.getDouble("longitude");
            r.city = o.optString("city", "");
            r.country = o.optString("country", "");
            r.countryCode = o.optString("country_code", "");
            JSONObject tz = o.optJSONObject("timezone");
            if (tz != null) r.tzMinutes = tz.optInt("offset", -999) / 60;
            r.displayName = joinNonEmpty(" - ", r.city, r.country);
            if (r.displayName.isEmpty()) r.displayName = "موقع إنترنت";
            r.source = "الإنترنت (IP)";
            return r;
        } catch (Exception e) {
            return null;
        }
    }

    private static Result fetchFromIpApiCo() {
        try {
            JSONObject o = fetchJson("https://ipapi.co/json/");
            if (o == null || o.has("error")) return null;
            double lat = o.optDouble("latitude", Double.NaN);
            double lon = o.optDouble("longitude", Double.NaN);
            if (Double.isNaN(lat) || Double.isNaN(lon)) return null;
            Result r = new Result();
            r.lat = lat; r.lon = lon;
            r.city = o.optString("city", "");
            r.country = o.optString("country_name", "");
            r.countryCode = o.optString("country_code", "");
            String utc = o.optString("utc_offset", "");
            r.tzMinutes = parseUtcOffsetMinutes(utc);
            r.displayName = joinNonEmpty(" - ", r.city, r.country);
            return r;
        } catch (Exception e) { return null; }
    }

    private static Result fetchFromIpApiCom() {
        try {
            JSONObject o = fetchJson("http://ip-api.com/json/?fields=status,country,countryCode,city,lat,lon,timezone");
            if (o == null || !"success".equalsIgnoreCase(o.optString("status"))) return null;
            Result r = new Result();
            r.lat = o.getDouble("lat");
            r.lon = o.getDouble("lon");
            r.city = o.optString("city", "");
            r.country = o.optString("country", "");
            r.countryCode = o.optString("countryCode", "");
            r.tzMinutes = tzFromZoneId(o.optString("timezone", ""));
            r.displayName = joinNonEmpty(" - ", r.city, r.country);
            return r;
        } catch (Exception e) { return null; }
    }

    private static Result fetchFromIpInfo() {
        try {
            JSONObject o = fetchJson("https://ipinfo.io/json");
            if (o == null) return null;
            String loc = o.optString("loc", "");
            if (loc == null || !loc.contains(",")) return null;
            String[] p = loc.split(",");
            Result r = new Result();
            r.lat = Double.parseDouble(p[0].trim());
            r.lon = Double.parseDouble(p[1].trim());
            r.city = o.optString("city", "");
            r.country = o.optString("region", "");
            r.countryCode = o.optString("country", "");
            r.tzMinutes = tzFromZoneId(o.optString("timezone", ""));
            r.displayName = joinNonEmpty(" - ", r.city, o.optString("country", ""));
            return r;
        } catch (Exception e) { return null; }
    }

    private static Result fetchFromGeoPlugin() {
        try {
            JSONObject o = fetchJson("http://www.geoplugin.net/json.gp");
            if (o == null) return null;
            double lat = o.optDouble("geoplugin_latitude", Double.NaN);
            double lon = o.optDouble("geoplugin_longitude", Double.NaN);
            if (Double.isNaN(lat) || Double.isNaN(lon) || (lat == 0 && lon == 0)) return null;
            Result r = new Result();
            r.lat = lat; r.lon = lon;
            r.city = o.optString("geoplugin_city", "");
            r.country = o.optString("geoplugin_countryName", "");
            r.countryCode = o.optString("geoplugin_countryCode", "");
            r.tzMinutes = -999;
            r.displayName = joinNonEmpty(" - ", r.city, r.country);
            return r;
        } catch (Exception e) { return null; }
    }

    private static int parseUtcOffsetMinutes(String utc) {
        try {
            if (utc == null) return -999;
            String t = utc.trim();
            if (t.isEmpty()) return -999;
            String sign = "+";
            if (t.startsWith("+") || t.startsWith("-")) { sign = t.substring(0,1); t = t.substring(1); }
            if (t.length() == 4) {
                int h = Integer.parseInt(t.substring(0,2));
                int m = Integer.parseInt(t.substring(2,4));
                int total = h * 60 + m;
                return "-".equals(sign) ? -total : total;
            }
        } catch (Exception ignored) {}
        return -999;
    }

    private static int tzFromZoneId(String zoneId) {
        try {
            if (zoneId == null || zoneId.trim().isEmpty()) return -999;
            java.util.TimeZone tz = java.util.TimeZone.getTimeZone(zoneId);
            return tz.getOffset(System.currentTimeMillis()) / 60000;
        } catch (Exception e) { return -999; }
    }

    private static JSONObject fetchJson(String spec) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(spec).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("User-Agent", "SirajAlMuslim/1.11 (Android)");
            conn.setRequestProperty("Accept", "application/json");
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return new JSONObject(sb.toString());
        } catch (Exception e) {
            return null;
        } finally {
            try { if (conn != null) conn.disconnect(); } catch (Exception ignored) {}
        }
    }

    private static Result fromCached(Context ctx) {
        try {
            Prefs p = new Prefs(ctx);
            double lat = p.getDouble("offline_location_lat", Double.NaN);
            double lon = p.getDouble("offline_location_lon", Double.NaN);
            String source = "آخر موقع معروف";
            if (Double.isNaN(lat) || Double.isNaN(lon)) {
                lat = p.getDouble("auto_location_lat", Double.NaN);
                lon = p.getDouble("auto_location_lon", Double.NaN);
                source = "آخر موقع محدد تلقائياً";
            }
            boolean manual = p.getBoolean("override_location", false);
            if (Double.isNaN(lat) || Double.isNaN(lon) || manual) {
                lat = p.getDouble("lat", Double.NaN);
                lon = p.getDouble("lon", Double.NaN);
                source = "الموقع المحدد";
            }
            if (Double.isNaN(lat) || Double.isNaN(lon) || (lat == 0 && lon == 0)) return null;
            Result r = new Result();
            r.lat = lat;
            r.lon = lon;
            r.displayName = firstNonEmpty(p.getString("offline_location_name", ""),
                    p.getString("auto_location_name", ""), p.getString("location_detail", ""), p.getString("city_name", ""));
            r.detail = firstNonEmpty(p.getString("offline_location_detail", ""),
                    p.getString("auto_location_detail", ""), p.getString("location_detail", ""), p.getString("city_name", ""));
            r.city = p.getString("auto_location_city", "");
            r.country = p.getString("auto_location_country", "");
            r.countryCode = p.getString("auto_location_country_code", "");
            r.tzMinutes = p.getInt("offline_location_timezone", -999);
            if (r.tzMinutes == -999) {
                int saved = p.getInt("timezone_offset_minutes", -999);
                r.tzMinutes = saved == -999 ? currentTzMinutes() : saved;
            }
            r.source = source;
            return r;
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean isOnline(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        } catch (Exception e) {
            return true;
        }
    }

    private static boolean moved(Prefs p, double lat, double lon) {
        double oldLat = p.getDouble("auto_location_lat", Double.NaN);
        double oldLon = p.getDouble("auto_location_lon", Double.NaN);
        if (Double.isNaN(oldLat) || Double.isNaN(oldLon)) return true;
        return Math.abs(oldLat - lat) > MOVE_THRESHOLD_DEG || Math.abs(oldLon - lon) > MOVE_THRESHOLD_DEG;
    }

    private static int methodFor(String countryCode, String country) {
        String cc = countryCode == null ? "" : countryCode.toUpperCase(java.util.Locale.US);
        String name = country == null ? "" : country;
        String lower = name.toLowerCase(java.util.Locale.US);
        if (cc.equals("YE") || name.contains("اليمن") || lower.contains("yemen")) {
            return PrayerCalc.METHOD_MWL;
        }
        if (cc.equals("SA") || cc.equals("AE") || cc.equals("KW") || cc.equals("QA")
                || cc.equals("BH") || cc.equals("OM")
                || name.contains("السعودية") || name.contains("الإمارات")
                || lower.contains("saudi") || lower.contains("emirates")
                || lower.contains("kuwait") || lower.contains("qatar") || lower.contains("bahrain")
                || lower.contains("oman")) {
            return PrayerCalc.METHOD_UMM_AL_QURA;
        }
        if (cc.equals("EG") || cc.equals("SD") || name.contains("مصر") || name.contains("السودان")
                || lower.contains("egypt") || lower.contains("sudan")) {
            return PrayerCalc.METHOD_EGYPT;
        }
        if (cc.equals("PK") || name.contains("باكستان") || lower.contains("pakistan")) {
            return PrayerCalc.METHOD_KARACHI;
        }
        if (cc.equals("US") || cc.equals("CA") || name.contains("أمريكا") || name.contains("كندا")
                || lower.contains("united states") || lower.contains("canada")) {
            return PrayerCalc.METHOD_ISNA;
        }
        return PrayerCalc.METHOD_MWL;
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }
    private static String normalize(String s) { return safe(s); }
    private static String firstNonEmpty(String... vals) {
        if (vals == null) return "";
        for (String v : vals) { if (v != null && !v.trim().isEmpty()) return v.trim(); }
        return "";
    }

    public static void applyManualLocationAsync(final Context context, final double lat, final double lon, final String hintName, final Runnable onDone) {
        final Context app = context.getApplicationContext();
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                Prefs prefs = new Prefs(app);
                Result r = new Result();
                r.lat = lat; r.lon = lon;
                r.displayName = safe(hintName);
                r.city = ""; r.country = ""; r.countryCode = "";
                r.detail = ""; r.tzMinutes = currentTzMinutes();
                fillAddress(app, r);
                if ((r.displayName == null || r.displayName.trim().isEmpty()) && hintName != null) r.displayName = hintName.trim();
                if (r.detail == null || r.detail.trim().isEmpty()) r.detail = r.displayName;
                String detail = (r.detail != null && !r.detail.trim().isEmpty()) ? r.detail : String.format(java.util.Locale.US, "%.5f, %.5f", lat, lon);
                prefs.putBoolean("override_location", true);
                prefs.putString("location_mode", "manual");
                prefs.putLong("lat", Double.doubleToLongBits(lat));
                prefs.putLong("lon", Double.doubleToLongBits(lon));
                prefs.putString("location_detail", detail);
                int idx = CityIndex.nearest(lat, lon);
                prefs.putInt("city_index", idx);
                if (idx >= 0 && idx < CityIndex.NAMES.length) prefs.putString("city_name", CityIndex.NAMES[idx]);
                else prefs.putString("city_name", detail);
                if (!prefs.getBoolean("override_calc_method", false)) {
                    int method = methodFor(r.countryCode, r.country);
                    prefs.putInt("calc_method", method);
                }
                prefs.putString("auto_location_name", safe(r.displayName));
                prefs.putString("auto_location_city", safe(r.city));
                prefs.putString("auto_location_country", safe(r.country));
                prefs.putString("auto_location_country_code", safe(r.countryCode));
                prefs.putString("auto_location_detail", detail);
                prefs.putLong("auto_location_last_update", System.currentTimeMillis());
                prefs.putLong("offline_location_lat", Double.doubleToLongBits(lat));
                prefs.putLong("offline_location_lon", Double.doubleToLongBits(lon));
                prefs.putString("offline_location_name", safe(r.displayName).isEmpty() ? detail : safe(r.displayName));
                prefs.putString("offline_location_detail", detail);
                prefs.putInt("offline_location_timezone", r.tzMinutes);
                prefs.putLong("offline_location_saved_at", System.currentTimeMillis());
                prefs.putInt("city_index", CityIndex.nearest(lat, lon));
                prefs.putBoolean("location_resolved", true);
                prefs.putBoolean("auto_location_resolved", true);
                prefs.putString("auto_location_status", "تم تحديد الموقع يدوياً من الخريطة: " + detail);
                if (!prefs.getBoolean("override_timezone", false)) {
                    if (r.tzMinutes != -999) {
                        prefs.putInt("timezone_offset_minutes", r.tzMinutes);
                        prefs.putBoolean("summer_time_enabled", false);
                    } else {
                        prefs.putInt("timezone_offset_minutes", currentTzMinutes());
                    }
                }
                if (!prefs.getBoolean("override_calc_method", false)) {
                    prefs.putInt("calc_method", methodFor(r.countryCode, r.country));
                }
                PrayerScheduler.scheduleAll(app);
                try { app.sendBroadcast(new Intent(ACTION_UPDATED)); } catch (Exception ignored) {}
                if (onDone != null) new Handler(Looper.getMainLooper()).post(onDone);
            }
        });
    }
}
