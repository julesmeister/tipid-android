# Tipid Android

Tipid is an Android application for pantry management, grocery planning, price tracking, meal recommendations, and budget-conscious meal scheduling.

The Android client is designed to work offline with Room and later synchronize with the Tipid GraphQL backend through Apollo Kotlin.

## Android Package

```text
com.julesmeister.tipid
```

## Technology Stack

| Area | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose and Material 3 |
| Navigation | Navigation Compose |
| Dependency injection | Hilt |
| Local database | Room |
| Code generation | KSP |
| GraphQL client | Apollo Kotlin |
| Asynchronous state | Kotlin Coroutines and Flow |
| Architecture | Repository-based feature architecture |
| Build configuration | Gradle Kotlin DSL |
| Java toolchain | Java 17 |

## Architecture

```text
Compose Screen
      ↓
ViewModel
      ↓
Repository Interface
      ↓
Repository Implementation
      ↓
┌───────────────┬──────────────────┐
│ Room Database │ Apollo GraphQL   │
│ Local storage │ Remote backend   │
└───────────────┴──────────────────┘
```

Tipid separates Android UI, domain, local storage, and network concerns.

```text
com.julesmeister.tipid
├── core
│   └── navigation
├── data
│   ├── local
│   │   ├── dao
│   │   └── entity
│   ├── mapper
│   └── repository
├── di
├── domain
│   ├── model
│   └── repository
├── feature
│   ├── community
│   ├── grocery
│   ├── home
│   ├── meals
│   ├── pantry
│   ├── planner
│   └── profile
└── graphql
```

## Code Generation

Tipid uses several code-generation systems, each with a separate responsibility.

### KSP

KSP runs compile-time processors used by Room and Hilt.

```text
Room + KSP
├── Generates database implementations
└── Generates DAO implementations

Hilt + KSP
├── Generates dependency-injection components
└── Generates ViewModel integration
```

Generated KSP files are build outputs and must not be edited manually.

### Apollo Kotlin

Apollo Kotlin will generate type-safe Kotlin models from the backend GraphQL schema and Android GraphQL operations.

```text
GraphQL schema
      ↓
GraphQL query or mutation
      ↓
Apollo Kotlin code generation
      ↓
Generated Kotlin operation models
      ↓
Repository
```

The GraphQL schema must be placed at:

```text
app/src/main/graphql/com/julesmeister/tipid/schema.graphqls
```

The Android app is currently waiting for the backend team to provide:

```text
schema.graphqls
GraphQL endpoint URL
Authentication requirements
```

The endpoint is:

```text
https://ti-21665fb7d85344e290d51f686dc5d06a.ecs.ap-southeast-1.on.aws/graphql
```

The `.invalid` domain is intentionally non-routable and prevents accidental calls to a real server.

### Tipid Feature Generator

Tipid includes a project-local generator for creating repeatable Android feature scaffolding.

The generator is located in:

```text
build-logic/
```

It can generate:

```text
Domain model
Repository interface
Room entity
Room DAO
Room mapper
Room repository
UI state
ViewModel
Compose screen
```

## Running the Generator

Run commands from the project root:

```text
C:\Users\<USER>\AndroidStudioProjects\Tipid
```

### Preview generation

Use a dry run before generating a feature:

```powershell
.\gradlew.bat generateTipidFeature `
    -PfeatureName=grocery `
    -PfeatureType=local `
    -PdryRun=true `
    --no-configuration-cache
```

A dry run lists the files that would be created without changing the project.

### Generate a local feature

```powershell
.\gradlew.bat generateTipidFeature `
    -PfeatureName=grocery `
    -PfeatureType=local `
    --no-configuration-cache
```

### Supported feature types

```text
local
graphql
hybrid
ui
```

#### Local

Use for features backed primarily by Room:

```powershell
.\gradlew.bat generateTipidFeature `
    -PfeatureName=pantry `
    -PfeatureType=local `
    --no-configuration-cache
```

#### GraphQL

Use for remote-only features backed by Apollo Kotlin:

```powershell
.\gradlew.bat generateTipidFeature `
    -PfeatureName=community `
    -PfeatureType=graphql `
    --no-configuration-cache
```

#### Hybrid

Use for features that combine Room caching and GraphQL synchronization:

```powershell
.\gradlew.bat generateTipidFeature `
    -PfeatureName=meal `
    -PfeatureType=hybrid `
    --no-configuration-cache
```

#### UI

Use for UI-focused features that do not initially require persistence:

```powershell
.\gradlew.bat generateTipidFeature `
    -PfeatureName=profile `
    -PfeatureType=ui `
    --no-configuration-cache
```

## Generator Safety

The generator does not overwrite existing source files.

When a file already exists, the result is:

```text
SKIPPED: path/to/File.kt
```

When running a dry run, the result is:

```text
CREATE: path/to/File.kt
```

When generation succeeds, the result is:

```text
CREATED: path/to/File.kt
```

Do not repeatedly run the generator expecting it to modify an existing feature. Existing source files should be edited normally after their initial generation.

## Required Manual Wiring

Generated local features currently require three manual wiring steps.

### Register the Room entity and DAO

Add the generated entity to:

```text
app/src/main/java/com/julesmeister/tipid/data/local/TipidDatabase.kt
```

Example:

```kotlin
@Database(
    entities = [
        PantryEntity::class,
        GroceryEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class TipidDatabase : RoomDatabase() {

    abstract fun pantryDao(): PantryDao

    abstract fun groceryDao(): GroceryDao
}
```

### Provide the DAO through Hilt

Add the generated DAO provider to:

```text
app/src/main/java/com/julesmeister/tipid/di/DatabaseModule.kt
```

Example:

```kotlin
@Provides
fun provideGroceryDao(
    database: TipidDatabase
): GroceryDao {
    return database.groceryDao()
}
```

### Bind the repository implementation

Add the repository binding to:

```text
app/src/main/java/com/julesmeister/tipid/di/RepositoryModule.kt
```

Example:

```kotlin
@Binds
@Singleton
abstract fun bindGroceryRepository(
    implementation: RoomGroceryRepository
): GroceryRepository
```

Without this binding, Hilt reports an error similar to:

```text
[Dagger/MissingBinding]
GroceryRepository cannot be provided without an @Provides-annotated method
```

Automatic database and dependency-injection registration is planned for a future generator version.

## Gradle File Responsibilities

Tipid contains three different Gradle build files. Their contents must not be mixed.

### Root Android build

```text
Tipid/build.gradle.kts
```

Responsibilities:

```text
Android plugin declarations
Generator JavaExec task
Generator runtime classpath
Shared root build configuration
```

This file can use the root `libs` version catalog.

### Android app module

```text
Tipid/app/build.gradle.kts
```

Responsibilities:

```text
Android application configuration
Compose
Hilt
KSP
Room
Apollo Kotlin
Application dependencies
BuildConfig fields
```

This is where Android, Compose, KSP, Hilt, Room, and Apollo plugins are applied.

### Generator build

```text
Tipid/build-logic/build.gradle.kts
```

Responsibilities:

```text
Compile the standalone Tipid generator
Create build-logic-1.0.0.jar
Use the Java 17 toolchain
```

Its complete plugin configuration is intentionally minimal:

```kotlin
plugins {
    kotlin("jvm") version "2.2.10"
}
```

Do not paste Android app plugin aliases into `build-logic/build.gradle.kts`.

The following declarations do not belong in `build-logic/build.gradle.kts`:

```kotlin
alias(libs.plugins.android.application)
alias(libs.plugins.kotlin.compose)
alias(libs.plugins.ksp)
alias(libs.plugins.hilt)
alias(libs.plugins.room)
alias(libs.plugins.apollo)
```

The included generator build does not automatically share the Android project's `libs` version catalog.

## Build Commands

### Compile the standalone generator

```powershell
.\gradlew.bat -p build-logic clean jar --no-configuration-cache
```

The generated JAR should appear at:

```text
build-logic/build/libs/build-logic-1.0.0.jar
```

### Verify Gradle configuration

```powershell
.\gradlew.bat help --no-configuration-cache
```

### Verify the generator task

```powershell
.\gradlew.bat tasks --all |
    Select-String "generateTipidFeature"
```

Expected output:

```text
generateTipidFeature - Generates Tipid Android feature scaffolding.
```

### Build the Android application

```powershell
.\gradlew.bat assembleDebug --no-configuration-cache
```

### Stop Gradle daemons

```powershell
.\gradlew.bat --stop
```

## Current Android Progress

Completed:

```text
Project and Compose setup
Navigation shell
Home dashboard prototype
Hilt configuration
KSP configuration
Room configuration
Pantry database foundation
Grocery feature generation
Repository injection
Apollo Kotlin dependency setup
ApolloClient Hilt provider
Custom feature generator
```

In progress:

```text
Real Pantry domain model
Pantry repository
Pantry ViewModel
Pantry list UI
Add/edit pantry workflow
Delete pantry workflow
Pantry search and filters
```

Waiting for the backend team:

```text
GraphQL schema
GraphQL endpoint
Authentication contract
Queries and mutations
Subscription requirements
Error response format
```

## Planned Android Features

```text
Pantry management
Grocery shopping list
Store and product price history
Receipt JSON import
Meal recommendations
Budget-based meal planning
Calendar meal scheduling
Community ratings and recommendations
Offline-first synchronization
Phone and tablet layouts
```

## Team Boundary

The Android application does not access DynamoDB or other backend databases directly.

```text
Android application
        ↓
Apollo Kotlin
        ↓
GraphQL API
        ↓
Backend services
        ↓
Backend database
```

This separation allows the backend team to change database implementation details without requiring the Android UI and domain layers to be rewritten.