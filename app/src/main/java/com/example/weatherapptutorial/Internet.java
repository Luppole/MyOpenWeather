package com.example.weatherapptutorial;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Talks to Open-Meteo, which needs no account and no key. */
final class Internet {
    private static final String FORECAST = "https://api.open-meteo.com/v1/forecast";
    private static final String SEARCH = "https://geocoding-api.open-meteo.com/v1/search";
    private static final int TIMEOUT = 10_000;

    private static final ExecutorService WORK = Executors.newFixedThreadPool(2);
    private static final Handler SCREEN = new Handler(Looper.getMainLooper());

    interface Job<T> {
        T run() throws IOException, JSONException;
    }

    interface Source {
        String get(String address) throws IOException;
    }

    /** The tests put their own answers here. */
    static Source source = Internet::get;

    private Internet() {
    }

    /** Runs a job away from the screen, and gives the result, or null when it failed, back on it. */
    static <T> void later(Job<T> job, Consumer<T> done) {
        WORK.execute(() -> {
            T result;
            try {
                result = job.run();
            } catch (IOException | JSONException e) {
                result = null;
            }
            T answer = result;
            SCREEN.post(() -> done.accept(answer));
        });
    }

    /** The weather for a week from today. */
    static String forecast(City city) throws IOException {
        return forecast(city, "&forecast_days=7");
    }

    private static String forecast(City city, String days) throws IOException {
        // Three digits are about a hundred meters, which is closer than the forecast itself.
        return source.get(String.format(Locale.ROOT, "%s?latitude=%.3f&longitude=%.3f%s%s",
                FORECAST, city.latitude(), city.longitude(), Forecast.FIELDS, days));
    }

    /** The weather for the days of a trip. */
    static String trip(Trip trip) throws IOException {
        return forecast(trip.city(), "&start_date=" + trip.from() + "&end_date=" + trip.to());
    }

    static List<City> search(String name) throws IOException, JSONException {
        return City.parseSearch(source.get(SEARCH + "?count=8&language="
                + Locale.getDefault().getLanguage() + "&name=" + Uri.encode(name)));
    }

    private static String get(String address) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(TIMEOUT);
        connection.setReadTimeout(TIMEOUT);
        try (InputStream in = connection.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] part = new byte[8192];
            for (int n; (n = in.read(part)) > 0; ) out.write(part, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            connection.disconnect();
        }
    }
}
