# StudyShelf

**StudyShelf** is a local-first Android study organizer with an integrated **Agentic AI Assistant**, **automated unit testing (JUnit 4, Hamcrest, Mockito)**, and a standalone **Flutter companion app** — built for **FNI 421: Mobile Computing** (Team 39).

## Key Features

### Phase 1 — Core Study Organizer (Android + Room)
- **Subjects & Resources Management:** Create, edit, and delete subjects and attach study resources organized into three fixed categories: `Lectures`, `Labs`, and `Tasks`.
- **Room Database Persistence:** Relational SQLite schema (`Subject`, `Resource`, `SubjectWithResources`) with `CASCADE` delete so removing a subject cleans up its linked resources automatically.
- **Native Intents & Navigation:** Seamless navigation across subject lists, resource views, and external resource links via implicit intents.

### Phase 2 — Agentic AI, Testing & Flutter Companion
- **Agentic AI Assistant (Gemini + OkHttp3):**
  - Natural-language chat interface (`AgentActivity.kt`) powered by the Google Gemini API (`GeminiAgentClient.kt`) with streaming responses, a structured system prompt, and persistent chat history in `SharedPreferences`.
  - Command parser (`AgentCommandParser.kt`) that translates LLM output into real in-app actions: `ADD_SUBJECT`, `ADD_RESOURCE`, `LIST_SUBJECTS`, `DELETE_SUBJECT`, and `SET_BG`.
  - Executes database changes through `StudyRepository.kt` with confirmation prompts before destructive actions.
- **Automated Unit Testing (JUnit 4 + Hamcrest + Mockito):**
  - `StudyShelfValidatorTest.kt`: Pure Kotlin validation tests for subject names, resource URLs, and allowed categories using JUnit 4 and Hamcrest matchers.
  - `AgentCommandParserTest.kt`: Unit tests verifying structured command parsing from LLM replies.
  - `StudyShelfServiceTest.kt`: Isolated business-logic tests using Mockito (`@Mock`, `@InjectMocks`, `when/thenReturn`, `verify`) against a mocked `StudyRepository`.
- **Flutter Outside Project (`studyshelf_flutter/`):**
  - Standalone cross-platform Flutter companion app sharing StudyShelf's `Lectures`, `Labs`, and `Tasks` structure.
  - Interactive `HomeScreen` (`StatefulWidget`) with `TextEditingController`, category filtering (`ChoiceChip`), completion toggles, item deletion, and widget tests.

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Android App** | Kotlin, Jetpack Compose, Material 3, Room Database, KSP |
| **Agentic AI** | Google Gemini API, OkHttp3, `SharedPreferences`, `BuildConfig` |
| **Unit Testing** | JUnit 4, Hamcrest, Mockito, `mockito-kotlin`, Kotlin Coroutines |
| **Flutter Companion** | Flutter, Dart, Material UI, `flutter_test` |

## Repository Structure

```text
studyshelf/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   └── java/com/example/studyshelf/
│       │       ├── MainActivity.kt
│       │       ├── agent/
│       │       │   ├── GeminiAgentClient.kt
│       │       │   └── AgentCommandParser.kt
│       │       ├── data/
│       │       │   ├── Subject.kt
│       │       │   ├── SubjectDao.kt
│       │       │   ├── Resource.kt
│       │       │   ├── ResourceDao.kt
│       │       │   ├── SubjectWithResources.kt
│       │       │   ├── StudyShelfDatabase.kt
│       │       │   └── StudyRepository.kt
│       │       ├── logic/
│       │       │   ├── StudyShelfService.kt
│       │       │   └── StudyShelfValidator.kt
│       │       ├── screens/
│       │       │   ├── AgentActivity.kt
│       │       │   ├── AddEditSubjectActivity.kt
│       │       │   ├── SubjectDetailsActivity.kt
│       │       │   ├── ResourcesActivity.kt
│       │       │   ├── AddResourceActivity.kt
│       │       │   └── ResourceDetailActivity.kt
│       │       ├── ui/theme/
│       │       └── utils/
│       └── test/java/com/example/studyshelf/
│           ├── StudyShelfServiceTest.kt
│           ├── StudyShelfValidatorTest.kt
│           └── agent/
│               └── AgentCommandParserTest.kt
├── studyshelf_flutter/
│   ├── pubspec.yaml
│   ├── lib/
│   │   ├── main.dart
│   │   ├── models/study_item.dart
│   │   ├── screens/home_screen.dart
│   │   └── widgets/item_card.dart
│   └── test/
│       └── widget_test.dart
└── Abstract/
    └── StudyShelf_2Page_Abstract_ACM_Final.pdf
```

## Getting Started

### Prerequisites
- **Android Studio** (latest stable) with Android SDK (`minSdk 24`).
- **Git** installed locally.
- **Google Gemini API Key** from [Google AI Studio](https://www.google.com/search?q=https%3A%2F%2Faistudio.google.com%2Fapikey).
- **Flutter SDK** (for running the `studyshelf_flutter/` companion project).

### 1. Clone the Repository

```bash
git clone https://github.com/Mahmoudelsa7ed/studyshelf.git
cd studyshelf
```

### 2. Configure the Gemini API Key

Open (or create) `local.properties` in the project root directory (`studyshelf/local.properties`) and add your Gemini API key:

```properties
sdk.dir=/path/to/your/Android/Sdk
GEMINI_API_KEY=YOUR_GEMINI_API_KEY_HERE
```

> `local.properties` is listed in `.gitignore` and must never be committed to version control. You can also enter or override the API key directly inside the AI Assistant screen settings.

### 3. Open and Run the Android App

1. Launch **Android Studio** and select **File → Open**.
2. Choose the root `studyshelf/` directory (not `app/`).
3. Wait for **Gradle Sync** to finish automatically.
4. Select an Android Emulator or physical device and click **Run** (or build via CLI):

```bash
./gradlew assembleDebug
```

### 4. Run Android Unit Tests (JUnit 4 + Hamcrest + Mockito)

Unit tests run locally on the JVM without requiring an emulator:

```bash
./gradlew testDebugUnitTest
```

### 5. Run the Flutter Companion Project (`studyshelf_flutter`)

Open a terminal inside the Flutter sub-project:

```bash
cd studyshelf_flutter
flutter pub get
flutter analyze
flutter test
```

To launch the Flutter app on Chrome or a connected Android emulator/device:

```bash
flutter run -d chrome
# or
flutter run
```

## Team 39 Contributors

| Member | GitHub | Phase 2 Responsibilities |
| :--- | :--- | :--- |
| **Mahmoud ElSayed** | [@Mahmoudelsa7ed](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FMahmoudelsa7ed) | Core Gradle/Manifest Setup, `StudyRepository`, `GeminiAgentClient`, Final Integration |
| **Mohamed Mosaad** | [@MoSaad887](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FMoSaad887) | `AgentCommandParser`, `AgentActivity` UI & Room Actions, `AgentCommandParserTest`, App Icon |
| **Ahmed Taha** | [@ahmedtaha808](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2Fahmedtaha808) | `StudyShelfValidator` & JUnit 4 + Hamcrest Unit Tests |
| **Mohamed Osama** | [@mohamed-osama12680](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2Fmohamed-osama12680) | `StudyShelfService` & Mockito Unit Tests |
| **Mohamed Hany** | [@Mohammedhany74](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FMohammedhany74) | `studyshelf_flutter` Project Core, Theme & `StudyItem` Model |
| **Anas** | [@htanaas](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2Fhtanaas) | Flutter Interactive `HomeScreen`, `ItemCard` & Widget Tests |
