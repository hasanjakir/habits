# HabitFlow — Final File Inventory & Integration Guide

## Complete file list

```
HabitFlow/
├── build.gradle.kts                              # Root build file
├── gradle/
│   └── libs.versions.toml                        # Version catalog
│
└── app/
    ├── build.gradle.kts                          # App dependencies + plugins
    └── src/main/
        ├── AndroidManifest.xml                   # Permissions, providers, activities
        ├── res/
        │   ├── drawable/
        │   │   └── ic_splash.xml                 # Splash screen vector icon
        │   ├── values/
        │   │   ├── strings.xml                   # All string resources
        │   │   └── themes.xml                    # Splash + base Material theme
        │   └── xml/
        │       └── file_paths.xml                # FileProvider paths for CSV export
        │
        └── java/com/habitflow/app/
            │
            ├── HabitFlowApp.kt                   # @HiltAndroidApp + WorkManager config
            ├── MainActivity.kt                   # Edge-to-edge, splash, dark mode
            │
            ├── data/
            │   ├── local/
            │   │   ├── entity/Entities.kt        # 8 Room @Entity classes
            │   │   ├── dao/Daos.kt               # 7 DAO interfaces
            │   │   ├── Converters.kt             # LocalDateTime + DayOfWeek converters
            │   │   └── HabitDatabase.kt          # @Database class
            │   ├── preferences/
            │   │   └── UserPreferencesRepository.kt  # DataStore settings
            │   └── repository/
            │       └── HabitRepositoryImpl.kt    # Full repo implementation
            │
            ├── domain/
            │   ├── model/Models.kt               # Pure Kotlin domain models
            │   └── repository/HabitRepository.kt # Repository interface
            │
            ├── di/
            │   └── Modules.kt                    # DatabaseModule + RepositoryModule
            │
            ├── ui/
            │   ├── navigation/Navigation.kt      # NavGraph + Screen sealed class
            │   ├── theme/
            │   │   └── Theme.kt                  # HabitFlowTheme + AppTypography
            │   ├── viewmodel/
            │   │   ├── HomeViewModel.kt          # Today + grouped tasks + reminders
            │   │   ├── ViewModels.kt             # Weekly, Analytics, Template VMs
            │   │   ├── ReportViewModel.kt        # Week/Month/Year report builder
            │   │   └── SettingsViewModel.kt      # Settings + dark mode + WorkManager
            │   ├── screen/
            │   │   ├── HomeScreen.kt             # Calendar strip, progress ring, task cards
            │   │   ├── HomeWeeklyScreens.kt      # WeeklyScreen
            │   │   ├── ReportScreen.kt           # Week grid / Month calendars / Year heatmap
            │   │   ├── AnalyticsTemplateScreens.kt
            │   │   ├── SettingsScreen.kt         # Full settings with time picker
            │   │   └── SettingsBadgesTheme.kt    # Badges screen
            │   └── components/Components.kt      # Reusable Composables + Vico charts
            │
            ├── worker/Workers.kt                 # DailyReminderWorker + MissedHabitAlertWorker
            └── util/Utilities.kt                 # CsvExporter + ProductivityScoreCalculator
```

---

## Screens matched to screenshots

| Screenshot | Screen | Key components |
|---|---|---|
| Image 1 | `HomeScreen` | Calendar strip with progress ring · Teal progress banner · Colored habit cards with streak/tag badges · Reminders toggle |
| Image 2 | `ReportScreen` → Week tab | Top habit summary strip · 7-column completion grid (colored squares) · 4 stat cards (Met %, Best Day, Total Done, Best Streak) |
| Image 3 | `ReportScreen` → Month tab | Habit summary strip · 2-column mini-calendar grid per habit · Completion % + streak footer |
| Image 4 | `ReportScreen` → Year tab | Habit summary strip · GitHub-style heatmap per habit (Jan–Aug columns) |

---

## Wiring the Report screen to the Home top bar

In `HomeScreen.kt` the top bar has:
```kotlin
IconButton(onClick = { navController.navigate(Screen.Report.route) }) {
    Icon(Icons.Default.BarChart, "Reports")
}
```
This pushes `ReportScreen` onto the back stack. The back arrow pops it.

The `ReportScreen` tab selector calls `vm.setActiveTab(tab)` which tells the
`ReportViewModel` which period to use for `navigatePrev` / `navigateNext`.

---

## Key compile notes

### 1. Split multi-class files
Several files delivered above contain two logical units separated by a full
package declaration comment. Create separate `.kt` files for each as shown in
the inventory above. The package declarations inside the comments are the
correct target file paths.

### 2. Missing `tools` namespace in Manifest
Add `xmlns:tools="http://schemas.android.com/tools"` to the `<manifest>` tag
if the `tools:node` attributes cause a lint error.

### 3. Vico 2.x API note
The `CartesianChartModelProducer.build {}` syntax targets Vico 2.0.0-alpha.
Pin to `2.0.0-alpha.26` (in `libs.versions.toml`) or later. If you prefer the
stable Vico 1.x API, swap `lineSeries` / `columnSeries` for
`ChartEntryModelProducer`.

### 4. Room schema export
Add to `app/build.gradle.kts` android block:
```kotlin
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
```

### 5. Hilt `@HiltAndroidApp` entry point
Ensure `HabitFlowApp` is declared in `AndroidManifest.xml` as
`android:name=".HabitFlowApp"` — this is already done in the manifest above.

---

## Quick-start checklist

- [ ] Sync Gradle (JDK 17, Android Studio Ladybug+)
- [ ] Split combined `.kt` files into individual files per inventory above
- [ ] Add `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml`
      (Android Studio generates these; just create empty ones if not present)
- [ ] Replace `ic_splash` with your own icon or keep the vector placeholder
- [ ] Run on API 26+ device or emulator
- [ ] Create first template → tasks appear automatically on Today screen
