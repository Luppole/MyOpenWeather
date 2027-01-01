package com.example.weatherapptutorial;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Where somebody goes and when, what is in the suitcase, and what they added to the list. */
record Trip(City city, LocalDate from, LocalDate to, Set<String> packed, List<String> extras) {
    /** The service knows two weeks of weather for every place. */
    static final int DAYS_AHEAD = 14;

    /** A trip that starts tomorrow. */
    static Trip fresh(City city, LocalDate today, List<String> extras) {
        return new Trip(city, today.plusDays(1), today.plusDays(4), Set.of(), extras);
    }

    Trip to(City other) {
        return new Trip(other, from, to, packed, extras);
    }

    Trip on(LocalDate first, LocalDate last) {
        return new Trip(city, first, last, packed, extras);
    }

    Trip with(String key, boolean isPacked) {
        Set<String> changed = new LinkedHashSet<>(packed);
        if (isPacked) changed.add(key);
        else changed.remove(key);
        return new Trip(city, from, to, changed, extras);
    }

    Trip unpacked() {
        return new Trip(city, from, to, Set.of(), extras);
    }

    Trip add(String extra) {
        if (extras.contains(extra)) return this;
        List<String> changed = new ArrayList<>(extras);
        changed.add(extra);
        return new Trip(city, from, to, packed, changed);
    }

    Trip remove(String extra) {
        List<String> changed = new ArrayList<>(extras);
        changed.remove(extra);
        return new Trip(city, from, to, packed, changed).with(key(extra), false);
    }

    /** Own things can have the same name as the others, so their keys look different. */
    static String key(String extra) {
        return "+" + extra;
    }

    /** Whether both need the same forecast. */
    boolean sameWeather(Trip other) {
        return city.equals(other.city) && from.equals(other.from) && to.equals(other.to);
    }

    JSONObject toJson() throws JSONException {
        return new JSONObject().put("city", city.toJson()).put("from", from.toString())
                .put("to", to.toString()).put("packed", new JSONArray(packed))
                .put("extras", new JSONArray(extras));
    }

    static Trip fromJson(JSONObject json) throws JSONException {
        return new Trip(City.fromJson(json.getJSONObject("city")), LocalDate.parse(json.getString("from")),
                LocalDate.parse(json.getString("to")), new LinkedHashSet<>(texts(json.getJSONArray("packed"))),
                texts(json.getJSONArray("extras")));
    }

    private static List<String> texts(JSONArray from) throws JSONException {
        List<String> texts = new ArrayList<>();
        for (int i = 0; i < from.length(); i++) texts.add(from.getString(i));
        return texts;
    }
}
