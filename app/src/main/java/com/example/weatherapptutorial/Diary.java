package com.example.weatherapptutorial;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** What was worn on which day, how warm it was, and whether it was the right choice. */
final class Diary extends SQLiteOpenHelper {
    private static final double SIMILAR = 4;

    enum Verdict { TOO_COLD, RIGHT, TOO_WARM }

    /** `feelsLike` is null for days without a forecast. */
    record Entry(LocalDate date, String outfit, Double feelsLike, Verdict verdict) {
    }

    Diary(Context context) {
        super(context, "register.db", null, 2);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE outfits (date TEXT PRIMARY KEY, outfit TEXT NOT NULL,"
                + " feels_like REAL, verdict TEXT NOT NULL)");
    }

    /** Version 1 kept the outfits by user name, with dates such as 3/12/2023, next to passwords. */
    @Override
    public void onUpgrade(SQLiteDatabase db, int from, int to) {
        onCreate(db);
        try (Cursor old = db.rawQuery("SELECT date, value FROM user_dates", null)) {
            while (old.moveToNext()) {
                String[] parts = old.getString(0).split("/");
                try {
                    LocalDate date = LocalDate.of(Integer.parseInt(parts[2]),
                            Integer.parseInt(parts[1]), Integer.parseInt(parts[0]));
                    put(db, new Entry(date, old.getString(1), null, Verdict.RIGHT));
                } catch (DateTimeException | NumberFormatException | IndexOutOfBoundsException e) {
                    // Not a day, so there is nothing to keep.
                }
            }
        }
        db.execSQL("DROP TABLE user_dates");
        db.execSQL("DROP TABLE users");
    }

    private static void put(SQLiteDatabase db, Entry entry) {
        ContentValues values = new ContentValues();
        values.put("date", entry.date().toString());
        values.put("outfit", entry.outfit());
        values.put("feels_like", entry.feelsLike());
        values.put("verdict", entry.verdict().name());
        db.insertWithOnConflict("outfits", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    void save(Entry entry) {
        put(getWritableDatabase(), entry);
    }

    void delete(LocalDate date) {
        getWritableDatabase().delete("outfits", "date = ?", new String[]{date.toString()});
    }

    Entry on(LocalDate date) {
        List<Entry> found = read("WHERE date = ?", date.toString());
        return found.isEmpty() ? null : found.get(0);
    }

    /** All days, newest first. */
    List<Entry> all() {
        return read("ORDER BY date DESC");
    }

    /** An outfit that was right on a day that felt about the same. */
    Entry forWeather(double feelsLike, LocalDate before) {
        List<Entry> found = read("WHERE verdict = 'RIGHT' AND date < ?"
                + " AND abs(feels_like - CAST(? AS REAL)) <= " + SIMILAR
                + " ORDER BY date DESC LIMIT 1", before.toString(), String.valueOf(feelsLike));
        return found.isEmpty() ? null : found.get(0);
    }

    private List<Entry> read(String where, String... arguments) {
        List<Entry> entries = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT date, outfit, feels_like, verdict FROM outfits " + where, arguments)) {
            while (c.moveToNext()) {
                entries.add(new Entry(LocalDate.parse(c.getString(0)), c.getString(1),
                        c.isNull(2) ? null : c.getDouble(2), Verdict.valueOf(c.getString(3))));
            }
        }
        return entries;
    }
}
