package com.example.weatherapptutorial;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Makes a forecast in the form that the weather service sends. */
final class Sample {
    static final LocalDate DAY = LocalDate.of(2026, 5, 4);

    private int hour = 9;
    private double night = 10, noon = 16, wind = 12, uv = 4;
    private int rainFrom = 99, rainCode = 61;
    private int code = 2;
    private LocalDate first = DAY;

    Sample from(LocalDate first) {
        this.first = first;
        return this;
    }

    Sample at(int hour) {
        this.hour = hour;
        return this;
    }

    Sample between(double night, double noon) {
        this.night = night;
        this.noon = noon;
        return this;
    }

    Sample wetFrom(int hour, int code) {
        rainFrom = hour;
        rainCode = code;
        return this;
    }

    Sample wind(double wind) {
        this.wind = wind;
        return this;
    }

    Sample uv(double uv) {
        this.uv = uv;
        return this;
    }

    Sample sky(int code) {
        this.code = code;
        return this;
    }

    private double temperature(int day, int hour) {
        return night + day + (noon - night) * Math.max(0, Math.sin((hour - 5) / 18.0 * Math.PI));
    }

    private int code(int day, int hour) {
        return (day == 0 && hour >= rainFrom) ? rainCode : new int[]{code, 61, 3, 1, 0, 2, 80}[day];
    }

    String json() {
        try {
            JSONObject current = new JSONObject()
                    .put("time", LocalDateTime.of(first, java.time.LocalTime.of(hour, 15)).toString())
                    .put("temperature_2m", temperature(0, hour))
                    .put("apparent_temperature", temperature(0, hour) - 1)
                    .put("relative_humidity_2m", 64)
                    .put("wind_speed_10m", wind)
                    .put("is_day", hour >= 6 && hour < 19 ? 1 : 0)
                    .put("weather_code", code(0, hour));
            JSONObject hourly = lists("time", "temperature_2m", "apparent_temperature",
                    "precipitation_probability", "wind_speed_10m", "uv_index", "is_day", "weather_code");
            JSONObject daily = lists("time", "temperature_2m_min", "temperature_2m_max",
                    "precipitation_probability_max", "uv_index_max", "sunrise", "sunset", "weather_code");
            for (int day = 0; day < 7; day++) {
                LocalDate date = first.plusDays(day);
                int chance = day == 0 && rainFrom < 24 ? 70 : new int[]{0, 55, 15, 0, 0, 5, 40}[day];
                for (int h = 0; h < 24; h++) {
                    add(hourly, date.atTime(h, 0).toString(), temperature(day, h),
                            temperature(day, h) - 1, day == 0 && h < rainFrom ? 5 : chance, wind,
                            Math.max(0, uv * Math.sin((h - 6) / 13.0 * Math.PI)),
                            h >= 6 && h < 19 ? 1 : 0, code(day, h));
                }
                add(daily, date.toString(), temperature(day, 0), temperature(day, 14), chance, uv,
                        date.atTime(5, 52).toString(), date.atTime(19, 21).toString(), code(day, 23));
            }
            return new JSONObject().put("current", current).put("hourly", hourly)
                    .put("daily", daily).toString();
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
    }

    private static JSONObject lists(String... names) throws JSONException {
        JSONObject made = new JSONObject();
        JSONArray order = new JSONArray();
        for (String name : names) {
            made.put(name, new JSONArray());
            order.put(name);
        }
        return made.put("order", order);
    }

    private static void add(JSONObject lists, Object... values) throws JSONException {
        for (int i = 0; i < values.length; i++) {
            lists.getJSONArray(lists.getJSONArray("order").getString(i)).put(values[i]);
        }
    }

    Forecast forecast() {
        try {
            return Forecast.parse(json());
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
    }
}
