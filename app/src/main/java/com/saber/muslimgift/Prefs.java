package com.saber.muslimgift;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static final String NAME = "muslim_gift_prefs";
    private final SharedPreferences sp;

    public Prefs(Context ctx) {
        sp = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public boolean contains(String k) {
        try { return sp.contains(k); } catch (Exception e) { return false; }
    }

    public void putString(String k, String v) { sp.edit().putString(k, v).apply(); }
    public void putInt(String k, int v) { sp.edit().putInt(k, v).apply(); }
    public void putBoolean(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); }
    public void putLong(String k, long v) { sp.edit().putLong(k, v).apply(); }
    public void putFloat(String k, float v) { sp.edit().putFloat(k, v).apply(); }
    public float getFloat(String k, float def) {
        try { return sp.getFloat(k, def); }
        catch (Exception e) {
            Object v = raw(k);
            if (v instanceof Number) return ((Number) v).floatValue();
            if (v != null) { try { return Float.parseFloat(String.valueOf(v).trim()); } catch (Exception ignored) {} }
            return def;
        }
    }
    public java.util.Map<String, ?> getAll() { try { return sp.getAll(); } catch (Exception e) { return new java.util.HashMap<String,Object>(); } }

    public String getString(String k, String def) {
        try { return sp.getString(k, def); }
        catch (Exception e) {
            Object v = raw(k);
            return v == null ? def : String.valueOf(v);
        }
    }

    public int getInt(String k, int def) {
        try { return sp.getInt(k, def); }
        catch (Exception e) {
            Object v = raw(k);
            if (v instanceof Number) return ((Number) v).intValue();
            if (v != null) { try { return Integer.parseInt(String.valueOf(v).trim()); } catch (Exception ignored) {} }
            return def;
        }
    }

    public boolean getBoolean(String k, boolean def) {
        try { return sp.getBoolean(k, def); }
        catch (Exception e) {
            Object v = raw(k);
            if (v instanceof Boolean) return (Boolean) v;
            if (v != null) return Boolean.parseBoolean(String.valueOf(v).trim());
            return def;
        }
    }

    public long getLong(String k, long def) {
        try { return sp.getLong(k, def); }
        catch (Exception e) {
            Object v = raw(k);
            if (v instanceof Number) return ((Number) v).longValue();
            if (v != null) {
                String s = String.valueOf(v).trim();
                try { return Long.parseLong(s); } catch (Exception ignored) {}
                try { return (long) Double.parseDouble(s); } catch (Exception ignored) {}
            }
            return def;
        }
    }

    private Object raw(String k) {
        try { return sp.getAll().get(k); } catch (Exception e) { return null; }
    }

    public void putDouble(String k, double v) { sp.edit().putLong(k, Double.doubleToRawLongBits(v)).apply(); }
    public double getDouble(String k, double def) {
        if (!contains(k)) return def;
        try { return Double.longBitsToDouble(getLong(k, Double.doubleToLongBits(def))); }
        catch (Exception e) { return def; }
    }
}
