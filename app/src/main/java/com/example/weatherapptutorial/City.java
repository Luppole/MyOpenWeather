package com.example.weatherapptutorial;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

record City(String name, String region, double latitude, double longitude) {

    /** The results of a search for a name. */
    static List<City> parseSearch(String json) throws JSONException {
        List<City> found = new ArrayList<>();
        JSONArray results = new JSONObject(json).optJSONArray("results");
        for (int i = 0; results != null && i < results.length(); i++) {
            JSONObject r = results.getJSONObject(i);
            String area = r.optString("admin1"), country = r.optString("country");
            String region = area.isEmpty() || area.equals(country) ? country
                    : country.isEmpty() ? area : area + ", " + country;
            found.add(new City(r.getString("name"), region,
                    r.getDouble("latitude"), r.getDouble("longitude")));
        }
        return found;
    }

    JSONObject toJson() throws JSONException {
        return new JSONObject().put("name", name).put("region", region)
                .put("latitude", latitude).put("longitude", longitude);
    }

    static City fromJson(JSONObject json) throws JSONException {
        return new City(json.getString("name"), json.getString("region"),
                json.getDouble("latitude"), json.getDouble("longitude"));
    }
}
