# My Open Weather

An Android weather app that tells you what to wear. It started as my final project in high school software engineering.

![Three screens: today's weather with clothing advice, the forecast for the week, and the outfit diary](docs/screens.png)

## What it does

- **Tells you what to wear**, and why: a jacket because it feels like 11° in the evening, an umbrella because of a 70% chance of rain at three
- Shows the next 24 hours and the next seven days, with wind, humidity, UV index, sunrise and sunset
- Finds any city by name, or uses your approximate location, and remembers the cities you picked
- **Keeps an outfit diary.** Write down what you wore and if it was too cold, just right or too warm. On a day that feels about the same, the app reminds you what was right
- Keeps the last forecast for when there is no connection
- Works in °C and °F, in light and dark

There is no account and no API key. The weather comes from [Open-Meteo](https://open-meteo.com/), and the diary stays on your phone.

## Run it

Open the folder in Android Studio and press Run, or build it on the command line:

```bash
./gradlew installDebug
```

It needs JDK 17 or newer, and a phone or emulator with Android 8 or newer.

## How it chooses clothes

It looks at the hours from 7:00 to 22:00 that are still ahead, or at tomorrow once it is after 20:00.

| When | Wear |
| --- | --- |
| The coldest hour feels like less than 3° | Winter coat, hat and gloves |
| less than 9° | Warm coat |
| less than 14° | Jacket over a sweater |
| less than 18° | Light jacket |
| less than 23° | Long sleeves |
| 23° or more | T-shirt |
| The day warms up by 9° or more | Layers that you can take off |
| Rain with a chance of 40% or more | Umbrella, or a rain jacket in strong wind |
| Snow | Waterproof boots |
| UV index of 6 or more | Sunscreen and a hat |

## The code

| File | What it does |
| --- | --- |
| `Outfit.java` | The rules above |
| `Forecast.java`, `Condition.java` | The weather, read from the answer of the service |
| `Diary.java` | The outfits, in SQLite |
| `Settings.java` | Cities, unit and the last forecast |
| `Internet.java` | Requests, away from the screen's thread |
| `MainActivity`, `CityActivity`, `DiaryActivity` | The three screens |

## Development

```bash
./gradlew testDebugUnitTest lintDebug
```

The tests open the real screens with made-up weather through Robolectric, so they need no emulator. Add `-Dscreenshots=docs` to save pictures of the screens.

## License

MIT
