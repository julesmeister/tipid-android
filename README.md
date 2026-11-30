# Tipid Android

Tipid (Filipino for thrifty) helps a household spend less on food. It tracks the pantry, plans meals
on a calendar, builds the next grocery list from those plans, and compares the prices you recorded
from receipts. Everything works offline on the device.

- Package: `com.julesmeister.tipid`
- Platforms: phones and tablets, including landscape tablet layouts
- Currency: Philippine peso

## Screenshots

| Calendar | Next grocery | Pantry |
|---|---|---|
| <img src="https://raw.githubusercontent.com/julesmeister/julesmeister.github.io/master/app/assets/tipid/calendar.jpg" alt="Calendar" width="320"> | <img src="https://raw.githubusercontent.com/julesmeister/julesmeister.github.io/master/app/assets/tipid/next_grocery.jpg" alt="Next grocery" width="320"> | <img src="https://raw.githubusercontent.com/julesmeister/julesmeister.github.io/master/app/assets/tipid/pantry_ingredients.jpg" alt="Pantry" width="320"> |

| Profile and household | Recipe | Store prices |
|---|---|---|
| <img src="https://raw.githubusercontent.com/julesmeister/julesmeister.github.io/master/app/assets/tipid/profile_and_household.jpg" alt="Profile and household" width="320"> | <img src="https://raw.githubusercontent.com/julesmeister/julesmeister.github.io/master/app/assets/tipid/recipe.jpg" alt="Recipe" width="320"> | <img src="https://raw.githubusercontent.com/julesmeister/julesmeister.github.io/master/app/assets/tipid/store_prices.jpg" alt="Store prices" width="320"> |

## Features

| Area | What it does |
|---|---|
| Pantry | Ingredients grouped by category with search, All / Expiring / Frozen filters, edit mode, and expiry tracking. A detail panel opens beside the list on tablets. |
| Calendar | Day, Week and Month views with four meal slots per day. Swipe a planned meal to remove it, with undo. |
| Next grocery | Pick meals from a photo gallery, set servings, and see what to buy after subtracting the pantry and your grocery list. Shows a trip estimate by store, and a List / Week toggle to plan the whole week. |
| Grocery list | Items with quantity and estimated price. Edit or remove them in a bottom sheet. |
| Meal ideas | Typed recipes stored in Room, with favorites, ratings, archive and delete. Missing ingredients can be swiped to mark as available, with an optional quantity and price. |
| Ask AI and Paste | Copies a prompt built from your pantry and saved meals, then imports the JSON reply from any external AI. Nothing is saved until you confirm. Tipid does not call an AI service. |
| Meal photos | Long-press a meal to open its photo gallery. Add several photos, paste an image from the clipboard, set a cover, caption and reorder. Stored on the device. |
| Cook today | Today's scheduled meals by slot, with a cooking flow and ratings. |
| Receipts and prices | Capture or import receipts, browse purchase history (swipe to remove non-food receipts or single items), and compare recorded prices by product and store. |
| Profile | Cooking stats, weekly food budget, reminders, and a local household. |

## Offline first

The app does not need a network to be useful.

| Data | Where it lives |
|---|---|
| Pantry, grocery, recipes, meal plans, receipts, prices, ratings, households | Room database (schemas exported to `app/schemas`) |
| Meal photos | Compressed JPEG files in app-private storage, with one Room row per photo |
| Preferences | Room and app settings |

Meal plans, recipes and photos already carry household, author, revision and sync-state fields so
synchronization can be added without reshaping the data.

## Technology stack

| Area | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Dependency injection | Hilt |
| Local database | Room |
| Code generation | KSP |
| GraphQL client | Apollo Kotlin |
| Async state | Kotlin Coroutines and Flow |
| Sign-in | Amazon Cognito (public client, Authorization Code with PKCE) |
| Build | Gradle Kotlin DSL, Java 17 |

## Architecture

~~~text
Compose screen
     |
ViewModel
     |
Repository interface (domain)
     |
Repository implementation (data)
     |
  Room database       Apollo GraphQL
  (local, offline)    (planned sync)
~~~

Packages under `com.julesmeister.tipid` (abridged):

~~~text
core/navigation      destinations and nav host
data/local           Room entities, DAOs and the database
data/repository      Room repository implementations
domain/model         domain models
domain/repository    repository interfaces
feature/grocery      Next grocery, grocery list, meal photos
feature/home         Discover, Meal ideas, Cook today, Store prices
feature/pantry       pantry list, add and edit ingredient
feature/planner      Calendar and meal ratings
feature/profile      profile, household, preferences
feature/purchase     receipts and purchase history
ui/components        shared Tipid components, including the form kit
ui/theme, ui/icons   theme tokens and icons
di                   Hilt modules
graphql              Apollo operations
~~~

Screens use the shared Tipid components (sheets, form fields, chips, list rows, buttons) so a new
screen should not introduce its own input styles or colors.

## Build and test

Run from the project root with Windows PowerShell:

~~~powershell
.\gradlew.bat :app:compileDebugKotlin --console=plain
.\gradlew.bat :app:testDebugUnitTest --console=plain
.\gradlew.bat assembleDebug --no-configuration-cache
.\gradlew.bat --stop
~~~

Verify the generator and Gradle configuration:

~~~powershell
.\gradlew.bat help --no-configuration-cache
.\gradlew.bat tasks --all | Select-String "generateTipidFeature"
.\gradlew.bat -p build-logic clean jar --no-configuration-cache
~~~

## Code generation

- **KSP** runs the Room and Hilt processors. Generated files are build output; do not edit them.
- **Apollo Kotlin** generates typed models from the backend schema and the Android operations.
  The schema belongs at `app/src/main/graphql/com/julesmeister/tipid/schema.graphqls`.
  The endpoint and authentication contract come from the backend team.

## Feature generator

`build-logic/` holds a project-local generator for repeatable feature scaffolding: domain model,
repository interface, Room entity, DAO, mapper, repository, UI state, ViewModel and screen.

~~~powershell
# preview without writing files
.\gradlew.bat generateTipidFeature -PfeatureName=grocery -PfeatureType=local -PdryRun=true --no-configuration-cache
# generate
.\gradlew.bat generateTipidFeature -PfeatureName=grocery -PfeatureType=local --no-configuration-cache
~~~

Feature types: `local` (Room), `graphql` (Apollo), `hybrid` (Room cache plus GraphQL) and `ui`.
The generator never overwrites an existing file; it prints `SKIPPED` for it.

After generating a local feature, wire it by hand:

1. Add the entity and DAO accessor to `data/local/TipidDatabase.kt`, and bump the database version.
2. Provide the DAO in `di/DatabaseModule.kt`.
3. Bind the repository in `di/RepositoryModule.kt`. Without it Hilt reports `Dagger/MissingBinding`.

## Gradle files

| File | Responsibility |
|---|---|
| `build.gradle.kts` (root) | Plugin declarations, the generator task, shared configuration |
| `app/build.gradle.kts` | Android app, Compose, Hilt, KSP, Room, Apollo, dependencies, BuildConfig |
| `build-logic/build.gradle.kts` | Only the Kotlin JVM plugin; it builds the generator jar |

Do not put Android plugin aliases in `build-logic/build.gradle.kts`. It does not share the app version catalog.

## Status

Working on the device: pantry, calendar planning, Next grocery with pricing, meal ideas with AI
import, meal photos, receipts and price comparison, ratings, swipe-to-remove with undo, and phone and
landscape tablet layouts.

Not yet:

- Synchronization with the backend through Apollo Kotlin
- Households shared between two accounts (today a household is saved on one device)
- Cloud storage for meal photos
- Community ratings and recommendations from other users

## Backend boundary

The Android app never talks to a database directly.

~~~text
Android app -> Apollo Kotlin -> GraphQL API -> backend services -> backend database
~~~

The backend lives in its own repository (Spring Boot with DynamoDB). Authoritative identity always
comes from the Cognito token on the server, never from values sent by the app.
