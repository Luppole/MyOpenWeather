package com.example.weatherapptutorial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.List;
import java.util.stream.Collectors;

@RunWith(RobolectricTestRunner.class)
public class ForecastTest {
    private static List<Outfit.Kind> wear(Sample sample) {
        return Outfit.choose(sample.forecast()).items().stream()
                .map(Outfit.Item::kind).collect(Collectors.toList());
    }

    @Test
    public void readsTheAnswerOfTheService() {
        Forecast forecast = new Sample().at(9).sky(0).forecast();
        assertEquals(7, forecast.days().size());
        assertEquals(7 * 24, forecast.hours().size());
        assertEquals(Condition.CLEAR, forecast.now().condition());
        assertTrue(forecast.now().isDay());
    }

    @Test
    public void nextHoursStartWithTheOneThatIsGoingOn() {
        List<Forecast.Hour> next = new Sample().at(21).forecast().nextHours(24);
        assertEquals(24, next.size());
        assertEquals(21, next.get(0).time().getHour());
    }

    @Test
    public void knowsTheWeatherCodes() {
        assertEquals(Condition.FOG, Condition.of(45));
        assertEquals(Condition.RAIN, Condition.of(51));
        assertEquals(Condition.SNOW, Condition.of(75));
        assertEquals(Condition.RAIN, Condition.of(81));
        assertEquals(Condition.SNOW, Condition.of(86));
        assertEquals(Condition.STORM, Condition.of(95));
    }

    @Test
    public void dressesForTheColdestHourOfTheDay() {
        assertEquals(List.of(Outfit.Kind.WINTER_COAT), wear(new Sample().between(-4, 1)));
        assertEquals(List.of(Outfit.Kind.JACKET), wear(new Sample().between(11, 15)));
        assertEquals(List.of(Outfit.Kind.T_SHIRT), wear(new Sample().between(25, 30)));
    }

    @Test
    public void addsLayersWhenTheDayWarmsUp() {
        assertEquals(List.of(Outfit.Kind.JACKET, Outfit.Kind.LAYERS),
                wear(new Sample().between(10, 26)));
    }

    @Test
    public void takesAnUmbrellaUnlessItIsTooWindy() {
        Sample rain = new Sample().between(16, 18).wetFrom(15, 61);
        assertEquals(List.of(Outfit.Kind.LIGHT_JACKET, Outfit.Kind.UMBRELLA), wear(rain));
        assertEquals(List.of(Outfit.Kind.LIGHT_JACKET, Outfit.Kind.RAIN_JACKET), wear(rain.wind(50)));
    }

    @Test
    public void ignoresRainInTheNight() {
        assertEquals(List.of(Outfit.Kind.LIGHT_JACKET),
                wear(new Sample().between(16, 18).wetFrom(23, 61)));
    }

    @Test
    public void thinksOfSnowAndSun() {
        assertTrue(wear(new Sample().between(-3, 1).wetFrom(8, 73)).contains(Outfit.Kind.BOOTS));
        assertTrue(wear(new Sample().between(24, 30).uv(9)).contains(Outfit.Kind.SUN));
    }

    @Test
    public void looksAtTomorrowInTheEvening() {
        assertEquals(Sample.DAY, Outfit.choose(new Sample().at(19).forecast()).date());
        assertEquals(Sample.DAY.plusDays(1), Outfit.choose(new Sample().at(20).forecast()).date());
    }

    @Test
    public void givesNoAdviceWithoutHours() {
        Forecast all = new Sample().forecast();
        assertNull(Outfit.choose(new Forecast(all.now(), List.of(), all.days())));
    }
}
