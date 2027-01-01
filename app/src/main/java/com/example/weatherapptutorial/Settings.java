package com.example.weatherapptutorial;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** The chosen city, the saved cities, the unit, and the last forecast for when there is no network. */
final class Settings {
    private static final Set<String> FAHRENHEIT = Set.of("US", "LR", "BS", "BZ", "KY", "PW");

    private final SharedPreferences store;

    Settings(Context context) {
        store = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    /** The saved cities. The one on the screen is the first. */
    List<City> cities() {
        List<City> cities = new ArrayList<>();
        try {
            JSONArray saved = new JSONArray(store.getString("cities", "[]"));
            for (int i = 0; i < saved.length(); i++) {
                cities.add(City.fromJson(saved.getJSONObject(i)));
            }
        } catch (JSONException e) {
            cities.clear();
        }
        return cities;
    }

    City city() {
        List<City> cities = cities();
        return cities.isEmpty() ? null : cities.get(0);
    }

    void choose(City city) {
        List<City> cities = cities();
        cities.removeIf(c -> c.name().equals(city.name()) && c.region().equals(city.region()));
        cities.add(0, city);
        save(cities);
    }

    void remove(City city) {
        List<City> cities = cities();
        cities.remove(city);
        save(cities);
    }

    private void save(List<City> cities) {
        JSONArray all = new JSONArray();
        try {
            for (City city : cities) all.put(city.toJson());
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        store.edit().putString("cities", all.toString()).apply();
    }

    boolean fahrenheit() {
        return store.getBoolean("fahrenheit", FAHRENHEIT.contains(Locale.getDefault().getCountry()));
    }

    void setFahrenheit(boolean on) {
        store.edit().putBoolean("fahrenheit", on).apply();
    }

    /** "12°", in the unit that the user chose. */
    String degrees(double celsius) {
        double value = fahrenheit() ? celsius * 9 / 5 + 32 : celsius;
        return String.format(Locale.getDefault(), "%d°", Math.round(value));
    }

    void keepForecast(City city, String json) {
        store.edit().putString("forecast", json).putString("forecast_of", key(city)).apply();
    }

    String lastForecast(City city) {
        return key(city).equals(store.getString("forecast_of", "")) ? store.getString("forecast", null) : null;
    }

    /** The last trip that somebody packed for, or null. */
    Trip trip() {
        String saved = store.getString("trip", null);
        try {
            return saved == null ? null : Trip.fromJson(new JSONObject(saved));
        } catch (JSONException e) {
            return null;
        }
    }

    void keepTrip(Trip trip) {
        try {
            store.edit().putString("trip", trip.toJson().toString()).apply();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    void keepTripForecast(Trip trip, String json) {
        store.edit().putString("trip_forecast", json).putString("trip_forecast_of", key(trip)).apply();
    }

    String lastTripForecast(Trip trip) {
        return key(trip).equals(store.getString("trip_forecast_of", ""))
                ? store.getString("trip_forecast", null) : null;
    }

    private static String key(Trip trip) {
        return key(trip.city()) + "," + trip.from() + "," + trip.to();
    }

    private static String key(City city) {
        return city.latitude() + "," + city.longitude();
    }
}
