# track

An all-in-one, offline personal tracker for Android: daily log, gym, food, recipes, habits, goals, wishlist, money and cycle, all in one minimal black-and-white app.

I built it because every tracker I tried did one thing, wanted an account, and showed ads. This one keeps everything on the phone, needs no internet, and is fast enough to log something in a couple of taps.

## Features

| Tab | What it does |
|---|---|
| **today** | One-line diary, water, sleep, mood and a year heatmap. A monthly review sums up the month. |
| **gym** | Workouts and sets, with kg/lb switching and editing. Each exercise is matched to the muscles it trains automatically (`ExerciseGuess`). Shows weekly sets per muscle on an anatomy map and gives progressive-overload hints. Tracks body weight and waist. |
| **food** | 126 specific Indian and everyday dishes with macros and micros. Calorie and protein targets are calculated from your body stats and gym activity rather than fixed defaults. |
| **recipes** | Build recipes from 208 ingredients (millets, dals, greens, meats, fish, dairy), see nutrition per serving, and attach photos. |
| **habits / goals** | Habits with streaks and heatmaps; habits can be linked to goals so progress rolls up. |
| **wish / money** | A wishlist with links and saved-up amounts, and a simple expense log. |
| **cycle** | Period, flow and symptom log, a visual cycle ring, predictions, and medicine / contraception tracking. It can be locked with a PIN. |

**More:**

- Everything is stored locally.
- One-tap backup to `Download/track-backup/`, plus restore.
- Optionally sends one line of the day's plan to the home screen of [OSLock](https://github.com/vrindapandeyyy/oslock), my minimal launcher.

## Building

No Gradle and no Android Studio. Just the command-line SDK tools on Ubuntu:

```bash
sudo apt install android-sdk aapt zipalign apksigner dalvik-exchange android-sdk-platform-23 openjdk-17-jdk
bash build.sh             # produces Track.apk
adb install -r Track.apk
```

`build.sh` runs aapt, javac, dx, zipalign and apksigner in sequence. It creates a debug keystore on first run; point `KEYSTORE=` at your own to keep the signature stable across builds.

## Technical notes

- **Targets:** `minSdk 23`, `targetSdk 28`, compiled against the API 23 `android.jar`.
- **Java 8, no lambdas.** The API 23 jar has no `MethodHandle` support, so all listeners are anonymous classes. Any API 24+ call (e.g. `Math.floorDiv`) is avoided or reached via reflection.
- **No libraries:**
  - Charts, the heatmap, the cycle ring and the muscle map are custom `View`s drawn on `Canvas`.
  - Storage is JSON in `SharedPreferences` via a tiny `Db` wrapper.
- **Food and ingredient data** (`FoodData`, `IngData`) were hand-compiled and checked for energy consistency (4/4/9 kcal per gram).
- The logic classes (`Streaks`, `Overload`, `CycleLogic`, `ExerciseGuess`, `Targets`) are plain Java and were unit-tested on a normal JVM.

## Disclaimer

Nutrition values and cycle predictions are estimates. The app is not medical advice and the fertile-window estimate must never be used as contraception.

## License

MIT
