# GitHubDaily Android App Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a local-first Android app that reads the public daily JSON and lets users browse, search, save, annotate, and batch-select GitHub projects.

**Architecture:** Kotlin + Jetpack Compose app with Room, Hilt, WorkManager, OkHttp, Kotlin Serialization, and DataStore. The app reads public `latest.json`, stores snapshots in Room, and never stores AI or GitHub secrets. UI follows DailyHot with a four-tab shell and card-to-detail navigation.

**Tech Stack:** Kotlin 2.x, Jetpack Compose Material 3, Room 2.6, Hilt, WorkManager, OkHttp, Kotlin Serialization, DataStore, JDK 17, Android SDK 35, minSdk 26.

**Spec:** `D:/AndroidProjects/GitHubDaily/docs/superpowers/specs/2026-12-13-githubdaily-design.md`

## Global Constraints

- Final product is the Android app only; website and QQ email are not final deliverables.
- Public data URL: `https://raw.githubusercontent.com/HY-hyden/github-daily-data/main/latest.json`.
- History URL pattern: `https://raw.githubusercontent.com/HY-hyden/github-daily-data/main/history/YYYY-MM-DD.json`.
- Exactly 15 items per valid daily snapshot.
- AI content is precomputed in cloud; no AI API Key on device.
- No GitHub login, no in-app downloads, no APK installation.
- User notes and favorites never leave the device.
- Every task has a failing test, passing test, and commit.
- Preserve DailyHot patterns: Compose, Room, Hilt, WorkManager, local-first behavior.

---

## File Structure

```text
D:\AndroidProjects\GitHubDaily\
├─ app/src/main/java/com/hongyang/githubdaily/
│  ├─ MainActivity.kt
│  ├─ GitHubDailyApp.kt
│  ├─ di/AppModule.kt
│  ├─ domain/model/
│  ├─ data/remote/
│  ├─ data/local/
│  ├─ data/repository/
│  ├─ data/backup/
│  ├─ worker/
│  └─ ui/
│     ├─ home/
│     ├─ detail/
│     ├─ history/
│     ├─ favorites/
│     ├─ notes/
│     ├─ selection/
│     ├─ settings/
│     └─ theme/
└─ app/src/test/, app/src/androidTest/
```

---

### Task 1: Scaffold the Android application

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle/libs.versions.toml`
- Create: `gradlew.bat`, `gradlew`, `gradle/wrapper/*` (copy from DailyHot)
- Create: `app/build.gradle.kts`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/hongyang/githubdaily/MainActivity.kt`
- Create: `app/src/main/java/com/hongyang/githubdaily/GitHubDailyApp.kt`
- Create: `app/src/main/java/com/hongyang/githubdaily/ui/theme/Theme.kt`

**Interfaces:**
- Consumes: Android SDK 35 and JDK 17.
- Produces: installable debug APK with package `com.hongyang.githubdaily`.

- [ ] **Step 1: Copy the Gradle wrapper and version catalog**

Run:

```powershell
Copy-Item -Recurse 'D:\AndroidProjects\DailyHot\gradle' 'D:\AndroidProjects\GitHubDaily\gradle'
Copy-Item 'D:\AndroidProjects\DailyHot\gradlew' 'D:\AndroidProjects\GitHubDaily\gradlew'
Copy-Item 'D:\AndroidProjects\DailyHot\gradlew.bat' 'D:\AndroidProjects\GitHubDaily\gradlew.bat'
```

- [ ] **Step 2: Create settings and root build files**

`settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/central")
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/central")
    }
}
rootProject.name = "GitHubDaily"
include(":app")
```

- [ ] **Step 3: Create app module**

`app/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.hongyang.githubdaily"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.hongyang.githubdaily"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
```

Use the same dependency list as DailyHot, replacing nothing except package-related values.

- [ ] **Step 4: Add the minimal manifest and activity**

`AndroidManifest.xml` must include:

```xml
<uses-permission android:name="android.permission.INTERNET" />
<application android:name=".GitHubDailyApp" android:theme="@style/Theme.GitHubDaily">
    <activity android:name=".MainActivity" android:exported="true">
        <intent-filter>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent-filter>
    </activity>
</application>
```

`MainActivity.kt`:

```kotlin
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GitHubDailyTheme { GitHubDailyApp() } }
    }
}
```

- [ ] **Step 5: Build the empty app**

Run:

```powershell
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot'
$env:ANDROID_HOME='D:\Android\Sdk'
$env:ANDROID_SDK_ROOT='D:\Android\Sdk'
.\gradlew.bat assembleDebug
```

Expected: build succeeds.

- [ ] **Step 6: Commit**

```powershell
git add settings.gradle.kts build.gradle.kts gradle app gradlew gradlew.bat
git commit -m "chore: scaffold GitHubDaily Android app"
```

### Task 2: Add structured domain models and JSON parser

**Files:**
- Create: `app/src/main/java/com/hongyang/githubdaily/domain/model/DailySnapshot.kt`
- Create: `app/src/main/java/com/hongyang/githubdaily/data/remote/DailyJsonParser.kt`
- Test: `app/src/test/java/com/hongyang/githubdaily/data/remote/DailyJsonParserTest.kt`

**Interfaces:**
- Consumes: JSON with `schema_version`, `date`, `generated_at`, `source_note`, `report_html`, `items`.
- Produces: `DailySnapshot`, `DailyProject`, `parseDailySnapshot(json: String): DailySnapshot`.

- [ ] **Step 1: Write the failing parser test**

```kotlin
class DailyJsonParserTest {
    @Test
    fun parsesFifteenItems() {
        val json = """
        {
          "schema_version": 1,
          "date": "2026-12-13",
          "generated_at": "2026-12-13T09:00:00+08:00",
          "source_note": "source",
          "report_html": "<html></html>",
          "items": [${(1..15).joinToString(",") { i ->
            "{\"id\":\"owner/repo-$i\",\"rank\":$i,\"full_name\":\"owner/repo-$i\",\"url\":\"https://github.com/owner/repo-$i\",\"stars\":$i,\"language\":\"Rust\",\"description\":\"desc\"}"
          }}]
        }
        """.trimIndent()

        val snapshot = parseDailySnapshot(json)
        assertEquals(1, snapshot.schemaVersion)
        assertEquals(15, snapshot.items.size)
        assertEquals("owner/repo-1", snapshot.items.first().fullName)
    }
}
```

- [ ] **Step 2: Run to verify failure**

```powershell
.\gradlew.bat testDebugUnitTest --tests "*DailyJsonParserTest*"
```

Expected: unresolved parser/types.

- [ ] **Step 3: Implement models and parser**

`DailySnapshot.kt`:

```kotlin
@Serializable
data class DailySnapshot(
    @SerialName("schema_version") val schemaVersion: Int,
    val date: String,
    @SerialName("generated_at") val generatedAt: String,
    @SerialName("source_note") val sourceNote: String,
    @SerialName("report_html") val reportHtml: String,
    val items: List<DailyProject>,
)

@Serializable
data class DailyProject(
    val id: String,
    val rank: Int,
    @SerialName("full_name") val fullName: String,
    val url: String,
    val stars: Long,
    val language: String,
    val description: String,
)
```

`DailyJsonParser.kt`:

```kotlin
private val json = Json { ignoreUnknownKeys = true }

fun parseDailySnapshot(raw: String): DailySnapshot {
    val snapshot = json.decodeFromString<DailySnapshot>(raw)
    require(snapshot.schemaVersion == 1) { "Unsupported schema: ${snapshot.schemaVersion}" }
    require(snapshot.items.size == 15) { "Expected 15 items, got ${snapshot.items.size}" }
    return snapshot
}
```

- [ ] **Step 4: Run the test**

```powershell
.\gradlew.bat testDebugUnitTest --tests "*DailyJsonParserTest*"
```

Expected: pass.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/com/hongyang/githubdaily/domain/model/DailySnapshot.kt app/src/main/java/com/hongyang/githubdaily/data/remote/DailyJsonParser.kt app/src/test/java/com/hongyang/githubdaily/data/remote/DailyJsonParserTest.kt
git commit -m "feat: parse daily snapshot JSON"
```

### Task 3: Add Room schema and DAOs

**Files:**
- Create: `data/local/entity/SnapshotEntity.kt`
- Create: `data/local/entity/ProjectEntity.kt`
- Create: `data/local/entity/SnapshotItemEntity.kt`
- Create: `data/local/entity/FavoriteEntity.kt`
- Create: `data/local/entity/NoteEntity.kt`
- Create: `data/local/dao/DailyDao.kt`
- Create: `data/local/GitHubDailyDatabase.kt`
- Test: `app/src/androidTest/java/com/hongyang/githubdaily/data/local/DailyDaoTest.kt`

**Interfaces:**
- Produces: `DailyDao` with snapshot upsert, project upsert, favorites, notes, history query.

- [ ] **Step 1: Define entities**

Use unique indices:

```kotlin
@Entity(tableName = "snapshots", indices = [Index(value = ["date"], unique = true)])
data class SnapshotEntity(
    @PrimaryKey val date: String,
    val generatedAt: String,
    val sourceNote: String,
    val reportHtml: String,
    val cachedAt: Long,
)

@Entity(tableName = "projects", indices = [Index(value = ["fullName"], unique = true)])
data class ProjectEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val url: String,
    val stars: Long,
    val language: String,
    val description: String,
)

@Entity(tableName = "snapshot_items", primaryKeys = ["date", "projectId"])
data class SnapshotItemEntity(
    val date: String,
    val projectId: String,
    val rank: Int,
)
```

- [ ] **Step 2: Write DAO test**

Use in-memory Room and verify upsert + query by date:

```kotlin
@Test
fun insertsAndReadsSnapshot() = runTest {
    val db = Room.inMemoryDatabaseBuilder(context, GitHubDailyDatabase::class.java).build()
    val dao = db.dailyDao()
    dao.upsertSnapshot(SnapshotEntity("2026-12-13", "now", "source", "<html></html>", 1L))
    assertEquals("2026-12-13", dao.getSnapshot("2026-12-13")?.date)
    db.close()
}
```

- [ ] **Step 3: Implement DAO and database**

```kotlin
@Dao
interface DailyDao {
    @Upsert suspend fun upsertSnapshot(snapshot: SnapshotEntity)
    @Upsert suspend fun upsertProjects(projects: List<ProjectEntity>)
    @Upsert suspend fun upsertItems(items: List<SnapshotItemEntity>)
    @Query("SELECT * FROM snapshots WHERE date = :date") suspend fun getSnapshot(date: String): SnapshotEntity?
    @Query("SELECT * FROM snapshots ORDER BY date DESC") fun observeSnapshots(): Flow<List<SnapshotEntity>>
}
```

`GitHubDailyDatabase` uses Room and `@Database(entities = [...], version = 1, exportSchema = true)`.

- [ ] **Step 4: Run the Android test**

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

Expected: DAO test passes on the `DailyHotApi35` emulator or a connected device.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/com/hongyang/githubdaily/data/local app/src/androidTest/java/com/hongyang/githubdaily/data/local
git commit -m "feat: add Room storage for snapshots"
```

### Task 4: Add network repository and WorkManager sync

**Files:**
- Create: `data/remote/DailyApi.kt`
- Create: `data/repository/DailyRepository.kt`
- Create: `worker/DailySyncWorker.kt`
- Create: `di/AppModule.kt`
- Test: `app/src/test/java/com/hongyang/githubdaily/data/repository/DailyRepositoryTest.kt`

**Interfaces:**
- Consumes: `parseDailySnapshot`, `DailyDao`.
- Produces: `suspend fun syncLatest(): SyncResult`, `fun schedule(context)`.

- [ ] **Step 1: Write the failing repository test**

```kotlin
@Test
fun invalidJsonDoesNotOverwriteCache() = runTest {
    val dao = fakeDaoWithExistingSnapshot()
    val repo = DailyRepository(api = FakeApi("bad json"), dao = dao)
    assertTrue(repo.syncLatest().isFailure)
    assertEquals("2026-12-13", dao.currentDate)
}
```

- [ ] **Step 2: Implement API and repository**

`DailyApi` uses OkHttp to GET `DAILY_REPORT_URL`, returns the raw JSON string.

```kotlin
class DailyRepository(
    private val api: DailyApi,
    private val dao: DailyDao,
) {
    suspend fun syncLatest(): Result<DailySnapshot> = runCatching {
        val snapshot = parseDailySnapshot(api.fetchLatest())
        dao.upsertSnapshot(snapshot.toEntity())
        dao.upsertProjects(snapshot.items.map { it.toEntity() })
        dao.upsertItems(snapshot.items.map { SnapshotItemEntity(snapshot.date, it.id, it.rank) })
        snapshot
    }
}
```

- [ ] **Step 3: Add the worker**

```kotlin
@HiltWorker
class DailySyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: DailyRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        if (repository.syncLatest().isSuccess) Result.success() else Result.retry()
}
```

Schedule once per day with a 24-hour periodic work request and network constraint.

- [ ] **Step 4: Run unit tests and build**

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

Expected: tests and build pass.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/com/hongyang/githubdaily/data/remote/DailyApi.kt app/src/main/java/com/hongyang/githubdaily/data/repository app/src/main/java/com/hongyang/githubdaily/worker app/src/main/java/com/hongyang/githubdaily/di
git commit -m "feat: sync daily JSON with WorkManager"
```

### Task 5: Build the home screen and project card

**Files:**
- Create: `ui/home/HomeScreen.kt`
- Create: `ui/home/HomeViewModel.kt`
- Create: `ui/components/ProjectCard.kt`
- Create: `ui/navigation/AppNavGraph.kt`
- Test: `app/src/androidTest/java/com/hongyang/githubdaily/ui/home/HomeScreenTest.kt`

**Interfaces:**
- Consumes: `DailyDao`.
- Produces: card click route `detail/{id}` and long-press selection callback.

- [ ] **Step 1: Write the card UI test**

```kotlin
@Test
fun cardShowsPlainSummaryAndAiLine() {
    composeTestRule.setContent {
        ProjectCard(
            project = DailyProject(
                "owner/repo", 1, "owner/repo", "https://github.com/owner/repo",
                7300, "C++", "Windows 任务栏查看无线外设电量。"
            ),
            aiOneLiner = "不想装厂商全家桶的人，这个很实用。",
            onClick = {},
            onLongClick = {},
        )
    }
    composeTestRule.onNodeWithText("大白话").assertIsDisplayed()
    composeTestRule.onNodeWithText("AI一句话").assertIsDisplayed()
}
```

- [ ] **Step 2: Implement the card**

The card must use four visual lines:

```text
#rank  full_name                 ★stars  growth
【大白话】description
【AI一句话】aiOneLiner
[普通可用/需开发环境] [难度]       收藏  详情 >
```

Use `combinedClickable(onClick = onClick, onLongClick = onLongClick)`.

- [ ] **Step 3: Implement HomeScreen**

- Top app bar with title, date, search, refresh
- Tabs: 今日 / 本周 / 本月
- Filter chips: 全部 / AI / 开发 / 系统 / 手机 / 影音 / 效率
- `LazyColumn` of cards
- Empty/error/loading states
- Selection mode bottom bar when `selectedIds.isNotEmpty()`

- [ ] **Step 4: Run the Compose test**

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

Expected: project card test passes.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/com/hongyang/githubdaily/ui/home app/src/main/java/com/hongyang/githubdaily/ui/components/ProjectCard.kt app/src/androidTest/java/com/hongyang/githubdaily/ui/home
git commit -m "feat: add home list and project cards"
```

### Task 6: Build the project detail page

**Files:**
- Create: `ui/detail/DetailScreen.kt`
- Create: `ui/detail/DetailViewModel.kt`
- Modify: `ui/navigation/AppNavGraph.kt`
- Test: `app/src/androidTest/java/com/hongyang/githubdaily/ui/detail/DetailScreenTest.kt`

**Interfaces:**
- Consumes: project ID.
- Produces: detail screen with all spec fields and actions.

- [ ] **Step 1: Write the detail test**

```kotlin
@Test
fun detailShowsUsageAndRiskSections() {
    composeTestRule.setContent {
        DetailScreen(projectId = "owner/repo", onBack = {})
    }
    composeTestRule.onNodeWithText("普通人怎么用").assertIsDisplayed()
    composeTestRule.onNodeWithText("限制和风险").assertIsDisplayed()
}
```

- [ ] **Step 2: Implement detail page**

Required blocks:

1. 大白话
2. AI 一句话
3. 它是干什么的
4. 解决什么问题
5. 普通人什么时候会用到
6. 普通人能不能直接用
7. 前置条件
8. 核心亮点
9. 限制和风险
10. README 摘要

Bottom actions: 收藏、写笔记、复制链接、打开 GitHub.

- [ ] **Step 3: Wire navigation and back behavior**

Clicking a card navigates to `detail/{projectId}`. Back returns to the previous scroll position.

- [ ] **Step 4: Run tests**

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

Expected: detail test passes.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/com/hongyang/githubdaily/ui/detail app/src/main/java/com/hongyang/githubdaily/ui/navigation
git commit -m "feat: add project detail page"
```

### Task 7: Add history, favorites, and notes

**Files:**
- Create: `ui/history/HistoryScreen.kt`, `ui/favorites/FavoritesScreen.kt`, `ui/notes/NotesScreen.kt`
- Create: corresponding ViewModels
- Create: `data/local/entity/FavoriteEntity.kt`, `NoteEntity.kt`, `TagEntity.kt`
- Modify: `DailyDao.kt`, `AppNavGraph.kt`
- Test: Room DAO tests and Compose navigation test

**Interfaces:**
- Produces: four-tab navigation and local persistence.

- [ ] **Step 1: Write DAO tests for favorites and notes**

```kotlin
@Test
fun favoriteAndNoteSurviveReopen() = runTest {
    dao.upsertFavorite(FavoriteEntity("owner/repo", System.currentTimeMillis()))
    dao.upsertNote(NoteEntity("owner/repo", "我的感想", "tag1", System.currentTimeMillis()))
    assertEquals(1, dao.countFavorites())
    assertEquals("我的感想", dao.getNote("owner/repo")?.text)
}
```

- [ ] **Step 2: Implement entities and DAOs**

Favorites use `fullName` primary key. Notes use `fullName` primary key and a comma-separated tag field for MVP. Tags table is optional in Task 9.

- [ ] **Step 3: Implement screens**

History: date list, day detail, text search.  
Favorites: favorite list, tag filter.  
Notes: editable text, tag input, Markdown export.

- [ ] **Step 4: Run tests**

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
```

Expected: pass.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/com/hongyang/githubdaily/ui/history app/src/main/java/com/hongyang/githubdaily/ui/favorites app/src/main/java/com/hongyang/githubdaily/ui/notes app/src/main/java/com/hongyang/githubdaily/data/local
git commit -m "feat: add history favorites and notes"
```

### Task 8: Add batch selection and download prompt generation

**Files:**
- Create: `ui/selection/SelectionStore.kt`
- Create: `domain/prompt/PromptBuilder.kt`
- Create: `ui/selection/SelectionPreviewScreen.kt`
- Create: `ui/selection/SelectionViewModel.kt`
- Test: `app/src/test/java/com/hongyang/githubdaily/domain/prompt/PromptBuilderTest.kt`

**Interfaces:**
- Produces: `buildDownloadPrompt(items: List<SelectedProject>): String`, cross-screen selection state.

- [ ] **Step 1: Write the failing prompt test**

```kotlin
@Test
fun promptContainsPurposeAndPreference() {
    val prompt = buildDownloadPrompt(listOf(
        SelectedProject(
            name = "Wireless-Device-Battery-Monitor",
            url = "https://github.com/krisgfx9/Wireless-Device-Battery-Monitor",
            purpose = "在 Windows 任务栏显示无线设备电量。",
            type = "Windows 系统工具",
            preference = "Windows x64 安装版优先",
        )
    ))
    assertTrue(prompt.contains("作用：在 Windows 任务栏显示无线设备电量。"))
    assertTrue(prompt.contains("下载偏好：Windows x64 安装版优先"))
    assertTrue(prompt.contains("不执行安装包"))
}
```

- [ ] **Step 2: Implement PromptBuilder**

```kotlin
fun buildDownloadPrompt(items: List<SelectedProject>): String = buildString {
    appendLine("请帮我下载以下 GitHub 开源软件，并保存到 E:\\工具。")
    appendLine()
    appendLine("下载列表：")
    items.forEachIndexed { index, item ->
        appendLine()
        appendLine("${index + 1}. ${item.name}")
        appendLine("   地址：${item.url}")
        appendLine("   作用：${item.purpose}")
        appendLine("   类型：${item.type}")
        appendLine("   下载偏好：${item.preference}")
    }
    appendLine()
    appendLine("下载要求：")
    appendLine("- 优先官方 GitHub Releases")
    appendLine("- 已下载且 SHA256 一致的工具跳过")
    appendLine("- 不执行安装包")
    appendLine("- 每个软件建立独立目录")
    appendLine("- 每个目录写入说明.txt，包含软件作用、版本、来源链接")
    appendLine("- 按现有分类整理")
    appendLine("- 完成后更新 00_索引")
}
```

- [ ] **Step 3: Implement selection store**

```kotlin
@Stable
class SelectionStore {
    private val _selected = MutableStateFlow<Set<String>>(emptySet())
    val selected: StateFlow<Set<String>> = _selected.asStateFlow()
    fun toggle(id: String) { _selected.value = _selected.value.toMutableSet().apply { if (!add(id)) remove(id) } }
    fun clear() { _selected.value = emptySet() }
}
```

Selection state is held at app level so it survives tab and page navigation.

- [ ] **Step 4: Implement preview page**

- List selected projects
- Show name, URL, purpose, type, preference
- Allow delete
- Buttons: 复制 GitHub 地址、复制提示词、导出 Markdown

- [ ] **Step 5: Run unit tests**

```powershell
.\gradlew.bat testDebugUnitTest --tests "*PromptBuilderTest*"
```

Expected: pass.

- [ ] **Step 6: Commit**

```powershell
git add app/src/main/java/com/hongyang/githubdaily/domain/prompt app/src/main/java/com/hongyang/githubdaily/ui/selection app/src/test/java/com/hongyang/githubdaily/domain/prompt
git commit -m "feat: add batch selection and download prompts"
```

### Task 9: Add backup, settings, and notifications

**Files:**
- Create: `data/backup/BackupManager.kt`
- Create: `ui/settings/SettingsScreen.kt`
- Create: `worker/NotificationHelper.kt`
- Modify: `DailySyncWorker.kt`
- Modify: `AppNavGraph.kt`
- Test: `app/src/test/java/com/hongyang/githubdaily/data/backup/BackupManagerTest.kt`

**Interfaces:**
- Produces: ZIP backup, restore, theme, sync status, new-snapshot notification.

- [ ] **Step 1: Write backup round-trip test**

```kotlin
@Test
fun zipBackupRoundTripsNotesAndFavorites() = runTest {
    val manager = BackupManager(fakeDao())
    val bytes = manager.export(password = null)
    manager.import(bytes, password = null)
    assertEquals(1, manager.favoriteCount())
}
```

- [ ] **Step 2: Implement ZIP format**

Archive contains:

```text
manifest.json
favorites.json
notes.json
settings.json
```

`manifest.json` includes `schema_version`, `created_at`, and optional encryption metadata.

- [ ] **Step 3: Implement settings and notification**

- Theme: system/light/dark
- Sync now button
- Last successful sync
- Export/import backup
- Notification only when a new date is inserted

- [ ] **Step 4: Run tests and release build**

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleRelease
```

Expected: pass and produce `app/build/outputs/apk/release/app-release.apk`.

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/com/hongyang/githubdaily/data/backup app/src/main/java/com/hongyang/githubdaily/ui/settings app/src/main/java/com/hongyang/githubdaily/worker/NotificationHelper.kt
git commit -m "feat: add backup settings and notifications"
```

### Task 10: End-to-end acceptance and release

**Files:**
- No new source files.

**Interfaces:**
- Consumes: full app and public JSON.
- Produces: verified release APK.

- [ ] **Step 1: Run all checks**

```powershell
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot'
$env:ANDROID_HOME='D:\Android\Sdk'
$env:ANDROID_SDK_ROOT='D:\Android\Sdk'
.\gradlew.bat testDebugUnitTest lintDebug assembleRelease
```

Expected: all pass.

- [ ] **Step 2: Install on emulator**

```powershell
adb install -r app\build\outputs\apk\release\app-release.apk
```

Expected: app installs and opens.

- [ ] **Step 3: Manual acceptance**

Verify:

- 15 projects on the current date
- card shows rank, name, Stars, 大白话, AI 一句话, tags
- tapping card opens a new detail page
- back restores the previous scroll position
- long-press enters multi-select
- selection persists across tabs
- prompt contains name, URL, purpose, type, preference
- copy and export work
- offline mode shows cached data
- history, favorites, notes and backup work
- no AI or GitHub secret exists in the APK or source repository

- [ ] **Step 4: Commit release notes**

Create `docs/releases/0.1.0.md` with the acceptance results and commit:

```powershell
git add docs/releases/0.1.0.md
git commit -m "docs: record 0.1.0 acceptance"
```

## Execution Handoff

This plan produces a single working Android app. The cloud JSON plan must be complete before Task 10 can pass end-to-end.
