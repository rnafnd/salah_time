# implementation Plan: Prayer Tracker, Hasanat Engine, and Localization

This document outlines the step-by-step technical and visual design plan to implement the requested features:
1. **Multi-Language Support**: Automatic device-language adaptation (Arabic & English) alongside an active in-app language override toggle.
2. **Interactive Prayer Logger**: Local persistence storing whether each prayer was completed on-time, completed late, or missed.
3. **Hasanat Scoring & Gamification Engine**: A rewarding scoring system representing spiritual dedication based on punctuality and daily completion streaks.

---

## 🗺️ Architectural Map

```
                     ┌──────────────────────────┐
                     │       HomeScreen UI      │
                     └─────────────┬────────────┘
                                   │
                     ┌─────────────▼────────────┐
                     │       HomeViewModel      │
                     └─────────────┬────────────┘
                                   │
              ┌────────────────────┴────────────────────┐
              ▼                                         ▼
┌───────────────────────────┐             ┌───────────────────────────┐
│     PrayerRepository      │             │     SettingsDataStore     │
│   (Database + Hasanat)    │             │   (Locale & Preferences)  │
└─────────────┬─────────────┘             └───────────────────────────┘
              ▼
┌───────────────────────────┐
│     AppDatabase (Room)    │
└───────────────────────────┘
```

---

## 📦 Phase 1: Local Storage with Room (Database & Entities)

We will use **Room Persistence** to track user logs. All queries will return reactive Kotlin `Flow`s, keeping the UI modern and performant.

### 1. The Entity (`PrayerRecord.kt`)
Stores the completion status of each of the five daily prayers.
```kotlin
package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prayer_records")
data class PrayerRecord(
    @PrimaryKey 
    val id: String,              // Format: "YYYY-MM-DD_PRAYER_NAME" (e.g., "2026-07-07_FAJR")
    val date: String,            // Format: "YYYY-MM-DD"
    val prayerName: String,      // "FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"
    val status: String,          // "PENDING", "DONE_ON_TIME", "DONE_LATE", "MISSED"
    val loggedAtMs: Long,        // Epoch timestamp when updated
    val hasanatEarned: Int       // Hasanat score granted for this record
)
```

### 2. The DAO (`PrayerRecordDao.kt`)
Enables transactional database operations with reactive Flow collectors.
```kotlin
package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerRecordDao {
    @Query("SELECT * FROM prayer_records WHERE date = :date")
    fun getRecordsForDate(date: String): Flow<List<PrayerRecord>>

    @Query("SELECT SUM(hasanatEarned) FROM prayer_records")
    fun getTotalHasanatFlow(): Flow<Int?>

    @Query("SELECT COUNT(*) FROM prayer_records WHERE status = 'DONE_ON_TIME' OR status = 'DONE_LATE'")
    fun getCompletedPrayersCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM prayer_records")
    fun getTotalLoggedPrayersCountFlow(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateRecord(record: PrayerRecord)
}
```

### 3. Database Singleton (`AppDatabase.kt`)
Configured to run securely via modern Kotlin Symbol Processing (KSP).
```kotlin
package com.example.data.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [PrayerRecord::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun prayerRecordDao(): PrayerRecordDao
}
```

---

## 🏆 Phase 2: Spiritual Reward & Hasanat Engine

To foster a motivating, beautiful tracking experience, we will introduce a mathematical **Hasanat Engine** celebrating consistency.

### 🔢 Scoring Matrix
| Status | Reward Value | Description |
| :--- | :--- | :--- |
| **Pending** | `0` | Prayer is waiting or upcoming. |
| **Done On Time** | `+27` | Modeled after the traditional reward multiplication for punctual devotion (27x). |
| **Done Late** | `+10` | Granted for completed prayers performed outside their optimal on-time window. |
| **Missed** | `0` | Marked explicitly as missed; no score penalty, encouraging grace. |

### 🔥 Consistency Multipliers (Streaks)
*   **Daily Completion Multiplier**: If all 5 prayers are completed (`DONE_ON_TIME` or `DONE_LATE`) within a single day, the user receives a **+50 Hasanat bonus**.
*   **Punctuality Multiplier**: If all 5 prayers are completed `DONE_ON_TIME` within a single day, the user receives an additional **+100 Hasanat bonus**!

---

## 🌍 Phase 3: Device & Custom Localization (Multi-Language)

We will support **English** (default) and **Arabic** (fully localized, utilizing premium right-to-left layout adjustments).

### 1. Dual-Path Language Detection
*   **Automatic Path (Default)**: Automatically respects the current device locale settings via `Configuration.locales`.
*   **Manual Override**: Add an explicit, elegant Language Selector in Settings, saving preferences securely in `SettingsDataStore.kt`.

### 2. Localization Directories
We will localize all headers, prayer names, and button texts inside separate resource folders:
*   `res/values/strings.xml` (English defaults)
*   `res/values-ar/strings.xml` (Arabic Translations)

#### Example Arabic Translations:
```xml
<resources>
    <string name="app_name">وقت الصلاة</string>
    <string name="current_location">الموقع الحالي</string>
    <string name="spiritual_journey">من رحلتك الروحية</string>
    <string name="done_on_time">في الوقت</string>
    <string name="done_late">قضاء</string>
    <string name="missed">فاتتني</string>
    <string name="hasanat_score">حسنات</string>
</resources>
```

---

## 🎨 Phase 4: Aesthetic User Interface Upgrades

We will update the Jetpack Compose layer to reflect these changes with gorgeous, premium Material 3 design details.

### 🥇 1. Core Scoreboard Header
Instead of a simple progress label, we will introduce a beautiful high-contrast scoreboard card at the top of the `HomeScreen.kt` indicating lifetime and daily accomplishments.

*   **Design Details**: Framed by a 1.5dp deep gold boundary, styled with negative space, utilizing bold display typography paired with a monospace font.
*   **Symmetrical Cards**:
    *   **Hasanat Dashboard**: Showing a golden star icon and the total hasanat earned (e.g., `1,242★`).
    *   **Spiritual Status**: Showing a beautiful percentage ring indicating today's completeness (e.g., `4 of 5 Done`).

### 📊 2. Interactive "Timetable" logging
Clicking a prayer item in the timetable list will open a modern, interactive **Bottom Sheet** or inline **Chip-Selector** allowing users to log their status.

```
┌──────────────────────────────────────────────┐
│           Log Prayer: Dhuhr                  │
├──────────────────────────────────────────────┤
│  [☀️ Done On Time]   [⏳ Done Late]          │
│  [❌ Missed]         [🔄 Reset to Pending]   │
└──────────────────────────────────────────────┘
```

*   **Interactive Toggles**: A clean visual state selector using native Compose ripples. Selected states glow with a low-opacity golden or emerald background.
*   **Dynamic Labels**: Shows the exact time the prayer was checked off.

---

## 🛠️ Step-by-Step Execution Playbook

1.  **Step 1: Database & DAO Setup**
    *   Create `PrayerRecord.kt`, `PrayerRecordDao.kt`, and register them in `AppDatabase.kt`.
    *   Provide database instances through `PrayerRepository.kt`.
2.  **Step 2: String Localization**
    *   Translate current resource keys to Arabic and store them under `res/values-ar/strings.xml`.
    *   Add a local helper flow in settings to select English/Arabic.
3.  **Step 3: ViewModel Integration**
    *   Expose `totalHasanatFlow`, `completedCountFlow`, and today's local records list.
    *   Write a function `logPrayer(name, status)` that calculates Hasanat based on the status, inserts it into the database, and triggers an in-app congratulations animation.
4.  **Step 4: Jetpack Compose UI Hookup**
    *   Modify `HomeScreen.kt` to observe the newly added reactive flows.
    *   Replace the "Today's Progress" card with the new dual-path **Symmetric Hasanat & Streak Dashboard**.
    *   Connect click events on the prayer items list to display the logging bottom sheet, allowing seamless state modification.
5.  **Step 5: Testing & Verification**
    *   Build the application utilizing `compile_applet` to confirm compilation success.
    *   Execute local Robolectric unit and UI tests to verify that Hasanat increments properly and the database persists data flawlessly.
