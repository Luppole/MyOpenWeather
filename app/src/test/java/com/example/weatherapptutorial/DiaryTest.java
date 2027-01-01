package com.example.weatherapptutorial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.time.LocalDate;

@RunWith(RobolectricTestRunner.class)
public class DiaryTest {
    private static final LocalDate DAY = LocalDate.of(2026, 5, 4);

    private final Context context = RuntimeEnvironment.getApplication();
    private Diary diary;

    @After
    public void close() {
        diary.close();
    }

    private static Diary.Entry entry(int daysAgo, String outfit, double feels, Diary.Verdict verdict) {
        return new Diary.Entry(DAY.minusDays(daysAgo), outfit, feels, verdict);
    }

    @Test
    public void keepsOneOutfitForEachDay() {
        diary = new Diary(context);
        diary.save(entry(1, "Coat", 5, Diary.Verdict.TOO_WARM));
        diary.save(entry(1, "Jacket", 5, Diary.Verdict.RIGHT));
        diary.save(entry(0, "Shirt", 20, Diary.Verdict.RIGHT));
        assertEquals(2, diary.all().size());
        assertEquals("Shirt", diary.all().get(0).outfit());
        assertEquals("Jacket", diary.on(DAY.minusDays(1)).outfit());
        diary.delete(DAY);
        assertNull(diary.on(DAY));
    }

    @Test
    public void suggestsTheLastOutfitThatWasRight() {
        diary = new Diary(context);
        diary.save(entry(9, "Old jacket", 11, Diary.Verdict.RIGHT));
        diary.save(entry(5, "New jacket", 9, Diary.Verdict.RIGHT));
        diary.save(entry(3, "Shirt", 10, Diary.Verdict.TOO_COLD));
        diary.save(entry(2, "Winter coat", -2, Diary.Verdict.RIGHT));
        assertEquals("New jacket", diary.forWeather(10, DAY).outfit());
        assertNull(diary.forWeather(25, DAY));
    }

    @Test
    public void keepsTheOutfitsOfTheFirstVersion() {
        SQLiteDatabase old = context.openOrCreateDatabase("register.db", 0, null);
        old.execSQL("create table users(username, TEXT primary key, password TEXT)");
        old.execSQL("create table user_dates(username TEXT, date TEXT, value TEXT,"
                + " primary key (username, date))");
        old.execSQL("insert into user_dates values ('dana', '3/12/2023', 'Blue coat')");
        old.execSQL("insert into user_dates values ('dana', 'never', 'Nothing')");
        old.setVersion(1);
        old.close();

        diary = new Diary(context);
        assertEquals(1, diary.all().size());
        assertEquals("Blue coat", diary.on(LocalDate.of(2023, 12, 3)).outfit());
        assertNull(diary.on(LocalDate.of(2023, 12, 3)).feelsLike());
    }
}
