# Field Visit Tracker

Field Visit Tracker is a native Android app for recording shop visits during the day. Visits and their shop-front photos are saved on the device first, so a visit can be recorded without waiting for a server.

## Features

- View today's visits, ordered from newest to oldest.
- Record a shop name, visit outcome, optional note, and required shop-front photo.
- Capture photos directly with the device camera. Preview, retake, or remove the photo before saving.
- See each visit's synchronization state: Pending, Syncing, Synced, or Failed.
- Retry a visit after synchronization fails.
- Tap a visit thumbnail to view the photo larger.

Visit outcomes are Successful, Customer Unavailable, Follow-up Required, and Not Interested.

## Tech stack

- Kotlin
- Jetpack Compose and Material 3
- MVVM with a `VisitViewModel` and `VisitRepository`
- Room for local visit storage
- Kotlin Coroutines and Flow for asynchronous work and live list updates
- WorkManager for connectivity-constrained background synchronization with exponential backoff
- Hilt for dependency injection, including the WorkManager Worker factory
- Android Activity Result APIs and FileProvider for camera capture

## Architecture

```text
Compose screens
      ↓
VisitViewModel
      ↓
VisitRepository ───────→ WorkManager ───────→ FakeVisitApi
      ↓                                         ↑
Room database ←──────── VisitSyncWorker ───────┘
      ↓
Today's visits Flow
```

The Room database is the source of truth. Each visit stores a UUID, shop name, outcome, note, timestamp, sync status, and optional local photo path. The photo path is nullable to support records created before photos were added; new visits require a photo in the form.

There is no login or agent profile in the current app, so visits are not associated with a named agent. The app records shop and visit details only.

## Offline-first behavior

When a visit is saved, the repository inserts it into Room as Pending and then enqueues a unique WorkManager job for that visit. Saving does not wait for synchronization. Room Flow updates the Today screen when the visit is inserted or its status changes.

Each job requires a connected network according to WorkManager. While disconnected, the visit remains in Room as Pending and the job waits. WorkManager uses exponential backoff starting at 30 seconds for retryable failures. After the configured attempts are exhausted, the Worker marks the visit Failed; the user can retry it from its card.

## Photo capture and storage

The camera writes to a temporary app cache file exposed through FileProvider. The app checks that the result is a readable image and copies it into its private `files/shop-photos` directory before saving the visit. Room stores the resulting local file path. The app does not request broad storage permissions or retain a temporary camera URI.

The local photo is kept after synchronization as well as before it, so thumbnails and full-size previews remain available. The list and preview decode downsampled bitmaps to limit memory use.

The Room database is version 2. A migration from version 1 adds the nullable `photoPath` column without deleting existing visit records.

## Synchronization flow

1. The Worker loads the visit and its local image file from Room.
2. It changes the visit status to Syncing.
3. The fake API simulates sending visit details and uploading the photo as separate operations.
4. Each operation receives a UUID-derived idempotency key. The fake API records accepted keys in app preferences so retries, including after an app restart, can skip operations it has already accepted.
5. The visit becomes Synced only when both operations succeed. A retryable failure returns the visit to Pending; after the retry limit it becomes Failed.

The shop-front image is not removed after a successful upload in this implementation.

## Setup and run

1. Open the project in Android Studio.
2. Use the Gradle wrapper and a JDK supported by the configured Android Gradle Plugin (JDK 17 or newer is recommended).
3. Allow Gradle sync to download the configured dependencies and Android SDK components. The project targets SDK 37; install that SDK platform if Android Studio requests it.
4. Run the `app` configuration on an emulator or Android device. Use an emulator with a camera or a physical device to capture shop-front photos.

The project currently uses Android Gradle Plugin 9.4.1, Gradle 9.6.0, and Kotlin Compose plugin 2.2.10. No API credentials are required.

## Tests

Run the unit tests with:

```bash
./gradlew test
```

Or run the app's debug unit tests specifically:

```bash
./gradlew testDebugUnitTest
```

Unit tests cover visit creation defaults and required form values, retry boundaries, sync success/failure decisions, missing photos, and stable idempotency keys across attempts. Instrumented tests cover Room data and photo-path persistence after closing and reopening the database, plus the Add Visit form's required fields and available outcomes.

Run instrumented tests on a connected emulator or device with:

```bash
./gradlew connectedDebugAndroidTest
```

Camera capture itself, the Room migration from version 1, and a full WorkManager run through network loss/recovery still need integration coverage. Agent profiles and agent attribution are not implemented, so there is no agent-detail behavior to test yet.

## Current limitations

- `FakeVisitApi` is an in-process simulation. It does not contact a backend, transmit visit data, or upload image bytes to a server. It adds short delays and simulates one transient failure for selected UUIDs.
- Its idempotency records are stored locally in app preferences for the simulation. A production service must enforce idempotency on the server and authenticate requests.
- WorkManager waits for a connected network even though the fake API itself does not use the network.
- Agent accounts, agent attribution, visit editing, deletion, and historical visit browsing are not implemented.
- Failed visits can be retried manually, but the app has no detailed error explanation or sync diagnostics.
- Camera image orientation, image compression, photo retention controls, and storage cleanup are not implemented.
- The automated test suite is small and does not cover database migration or background-work integration.

## Possible future improvements

- Replace the fake API with an authenticated backend that accepts an idempotency key for visit details and photo uploads.
- Add tests for Room migrations, repository behavior, Worker retry states, and the offline-to-online workflow.
- Add agent sign-in and associate each visit with the active agent.
- Add visit history, editing, deletion, and useful synchronization error details.
- Resize and compress camera images, handle orientation consistently, and provide photo storage management.
- Add accessibility and localization checks for different screen sizes, font scaling, and languages.


## Recoding
https://drive.google.com/file/d/1YGwwuUeJm38A1KrmgLTliqwCLFpZAzrr/view?usp=sharing
