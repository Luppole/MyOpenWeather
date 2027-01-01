package com.example.weatherapptutorial;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** The weather of one place. Temperatures are in °C, wind is in km/h, times are local there. */
record Forecast(Now now, List<Hour> hours, List<Day> days) {

    record Now(LocalDateTime time, double temperature, double feelsLike, int humidity,
               double wind, boolean isDay, Condition condition) {
    }

    record Hour(LocalDateTime time, double temperature, double feelsLike, int rainChance,
                double wind, double uv, boolean isDay, Condition condition) {
    }

    record Day(LocalDate date, double low, double high, int rainChance, double uv,
               LocalDateTime sunrise, LocalDateTime sunset, Condition condition) {
    }

    /** What to ask for, so that {@link #parse} finds everything that it reads. */
    static final String FIELDS = "&timezone=auto&forecast_days=7"
            + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,is_day,"
            + "weather_code,wind_speed_10m"
            + "&hourly=temperature_2m,apparent_temperature,precipitation_probability,"
            + "wind_speed_10m,uv_index,is_day,weather_code"
            + "&daily=temperature_2m_min,temperature_2m_max,precipitation_probability_max,"
            + "uv_index_max,sunrise,sunset,weather_code";

    static Forecast parse(String json) throws JSONException {
        JSONObject all = new JSONObject(json);
        JSONObject c = all.getJSONObject("current");
        Now now = new Now(
                LocalDateTime.parse(c.getString("time")),
                c.getDouble("temperature_2m"),
                c.getDouble("apparent_temperature"),
                c.getInt("relative_humidity_2m"),
                c.getDouble("wind_speed_10m"),
                c.getInt("is_day") == 1,
                Condition.of(c.getInt("weather_code")));

        JSONObject h = all.getJSONObject("hourly");
        List<Hour> hours = new ArrayList<>();
        JSONArray times = h.getJSONArray("time");
        for (int i = 0; i < times.length(); i++) {
            hours.add(new Hour(
                    LocalDateTime.parse(times.getString(i)),
                    h.getJSONArray("temperature_2m").getDouble(i),
                    h.getJSONArray("apparent_temperature").getDouble(i),
                    h.getJSONArray("precipitation_probability").optInt(i),
                    h.getJSONArray("wind_speed_10m").getDouble(i),
                    h.getJSONArray("uv_index").optDouble(i, 0),
                    h.getJSONArray("is_day").getInt(i) == 1,
                    Condition.of(h.getJSONArray("weather_code").getInt(i))));
        }

        JSONObject d = all.getJSONObject("daily");
        List<Day> days = new ArrayList<>();
        JSONArray dates = d.getJSONArray("time");
        for (int i = 0; i < dates.length(); i++) {
            days.add(new Day(
                    LocalDate.parse(dates.getString(i)),
                    d.getJSONArray("temperature_2m_min").getDouble(i),
                    d.getJSONArray("temperature_2m_max").getDouble(i),
                    d.getJSONArray("precipitation_probability_max").optInt(i),
                    d.getJSONArray("uv_index_max").optDouble(i, 0),
                    LocalDateTime.parse(d.getJSONArray("sunrise").getString(i)),
                    LocalDateTime.parse(d.getJSONArray("sunset").getString(i)),
                    Condition.of(d.getJSONArray("weather_code").getInt(i))));
        }
        return new Forecast(now, hours, days);
    }

    /** The hour that is going on and the ones after it. */
    List<Hour> nextHours(int count) {
        List<Hour> next = new ArrayList<>();
        for (Hour hour : hours) {
            if (hour.time().plusHours(1).isAfter(now.time()) && next.size() < count) next.add(hour);
        }
        return next;
    }
}
