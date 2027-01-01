package com.example.weatherapptutorial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;

/**
 * Opens the real screens with made-up weather. With -Dscreenshots=folder it also saves pictures of
 * them, which are the ones in the README.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreensTest {
    private final Context context = RuntimeEnvironment.getApplication();
    private final Settings settings = new Settings(context);
    private String answer = new Sample().json();

    @Before
    public void prepare() {
        settings.choose(new City("Haifa", "Haifa District, Israel", 32.815, 34.989));
        settings.setFahrenheit(false);
        answer = new Sample().at(10).between(10, 21).wetFrom(15, 61).json();
        Internet.source = address -> {
            if (answer == null) throw new IOException("offline");
            return answer;
        };
    }

    private static void settle() throws InterruptedException {
        // The answer comes from another thread.
        for (int i = 0; i < 20; i++) {
            Thread.sleep(10);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50));
        }
    }

    private static <T extends Activity> T open(Class<T> screen) throws InterruptedException {
        T activity = Robolectric.buildActivity(screen).setup().get();
        settle();
        return activity;
    }

    private static String text(Activity activity, int id) {
        return ((TextView) activity.findViewById(id)).getText().toString();
    }

    private static String all(View view) {
        if (view instanceof TextView text) return text.getText() + "\n";
        StringBuilder found = new StringBuilder();
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) found.append(all(group.getChildAt(i)));
        }
        return found.toString();
    }

    private static void picture(Activity activity, String name) throws IOException {
        String folder = System.getProperty("screenshots", "");
        if (folder.isEmpty()) return;
        View view = activity.getWindow().getDecorView();
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        try (FileOutputStream out = new FileOutputStream(new File(folder, name + ".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    @Test
    public void mainScreenShowsTheWeatherAndTheClothes() throws Exception {
        try (Diary diary = new Diary(context)) {
            diary.save(new Diary.Entry(LocalDate.of(2026, 4, 12), "jeans, blue sweater, rain jacket",
                    11.0, Diary.Verdict.RIGHT));
        }
        MainActivity activity = open(MainActivity.class);
        assertEquals("Haifa", text(activity, R.id.city));
        assertEquals("Wear today", text(activity, R.id.wear_title));
        String items = all(activity.findViewById(R.id.items));
        assertTrue(items, items.contains("Umbrella\n70% chance of rain at"));
        assertTrue(text(activity, R.id.last_time).contains("blue sweater"));
        assertEquals(24, ((LinearLayout) activity.findViewById(R.id.hours)).getChildCount());
        assertEquals(7, ((LinearLayout) activity.findViewById(R.id.days)).getChildCount());
        picture(activity, "today");
        activity.findViewById(R.id.scroll).scrollTo(0, 1100);
        picture(activity, "week");

        activity.findViewById(R.id.unit).performClick();
        assertTrue(text(activity, R.id.state).contains("63°"));
    }

    @Test
    public void nightHasItsOwnColor() throws Exception {
        answer = new Sample().at(21).between(24, 31).uv(8).sky(0).json();
        MainActivity activity = open(MainActivity.class);
        assertEquals("Wear tomorrow", text(activity, R.id.wear_title));
        picture(activity, "night");
    }

    @Test
    public void withoutNetworkTheLastForecastStays() throws Exception {
        open(MainActivity.class);
        answer = null;
        MainActivity again = open(MainActivity.class);
        assertEquals(View.VISIBLE, again.findViewById(R.id.content).getVisibility());
        assertTrue(text(again, R.id.message).contains("No connection"));
    }

    @Test
    public void withoutACityItAsksForOne() throws Exception {
        settings.remove(settings.city());
        MainActivity activity = open(MainActivity.class);
        assertEquals("Choose a city", text(activity, R.id.city));
        assertEquals(View.GONE, activity.findViewById(R.id.content).getVisibility());
    }

    @Test
    public void citiesCanBeSearchedAndChosen() throws Exception {
        answer = "{\"results\":[{\"name\":\"Lisbon\",\"admin1\":\"Lisbon District\","
                + "\"country\":\"Portugal\",\"latitude\":38.72,\"longitude\":-9.13}]}";
        CityActivity activity = open(CityActivity.class);
        LinearLayout list = activity.findViewById(R.id.list);
        assertTrue(all(list).contains("Haifa"));
        ((EditText) activity.findViewById(R.id.search)).setText("Lisb");
        settle();
        assertEquals("Lisbon\nLisbon District, Portugal\n", all(list));
        list.getChildAt(0).performClick();
        assertTrue(activity.isFinishing());
        assertEquals("Lisbon", settings.city().name());
        assertEquals(2, settings.cities().size());
    }

    @Test
    public void diarySavesEditsAndDeletes() throws Exception {
        DiaryActivity activity = open(DiaryActivity.class);
        View save = activity.findViewById(R.id.save);
        assertFalse(save.isEnabled());
        EditText outfit = activity.findViewById(R.id.outfit);
        outfit.setText("Linen shirt, shorts");
        activity.findViewById(R.id.too_cold).performClick();
        save.performClick();
        try (Diary diary = new Diary(context)) {
            assertEquals(Diary.Verdict.TOO_COLD, diary.on(LocalDate.now()).verdict());
            diary.save(new Diary.Entry(LocalDate.now().minusDays(1), "Jeans, grey sweater", 13.0,
                    Diary.Verdict.RIGHT));
            diary.save(new Diary.Entry(LocalDate.now().minusDays(2), "Raincoat, boots", 8.0,
                    Diary.Verdict.TOO_WARM));
        }
        save.performClick();
        LinearLayout list = activity.findViewById(R.id.list);
        assertEquals(4, list.getChildCount());
        settle();
        picture(activity, "diary");
        list.getChildAt(1).findViewById(R.id.remove).performClick();
        try (Diary diary = new Diary(context)) {
            assertNull(diary.on(LocalDate.now()));
        }
    }
}
