# CylinderLog

CylinderLog is an Android application designed to track and manage cylinder transactions. It provides a simple and efficient way to log entries, view dashboards, and manage data securely using Firebase.

## Features

- **User Authentication**: Secure login using Firebase Authentication.
- **Entry Management**: Add and manage cylinder log entries with ease.
- **Dashboard**: Visualize and track your data through a dedicated dashboard.
- **Real-time Data**: Powered by Firebase Firestore for real-time data synchronization.
- **Modern UI**: Built with Jetpack Compose and Material 3 for a smooth and modern user experience.

## Tech Stack

- **Language**: [Kotlin](https://kotlinlang.org/)
- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose)
- **Backend**: [Firebase](https://firebase.google.com/) (Firestore & Authentication)
- **Architecture**: MVVM (Model-View-ViewModel)
- **Navigation**: Jetpack Compose Navigation
- **Asynchronous Programming**: Kotlin Coroutines

## Project Structure

- `appui/screens`: Contains the Compose screens (Login, Home, Add Entry, Dashboard).
- `data`: Handles data models and repository logic.
- `navigation`: Defines the app's navigation graph.
- `utils`: Utility classes and helper functions (e.g., DateUtils).

## Getting Started

### Prerequisites

- Android Studio Ladybug or newer.
- A Firebase project configured with:
    - Google Analytics (optional)
    - Firestore Database
    - Authentication (Email/Password or other providers as configured)

### Setup

1.  Clone the repository.
2.  Add your `google-services.json` file to the `app/` directory.
3.  Sync the project with Gradle files.
4.  Build and run the application on an emulator or a physical device.

## Versions

- **Current Version**: 2.0
- **Min SDK**: 24
- **Target SDK**: 35
- **Compile SDK**: 36
