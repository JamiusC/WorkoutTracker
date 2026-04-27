# Workout Tracker App

## Overview

Workout Tracker is an Android application designed to help users track their workouts, create custom routines, and monitor their fitness progress over time. Inspired by apps like Hevy, this project focuses on providing a clean, intuitive interface combined with reliable data persistence.

---

## Features

### Workout Tracking

* Start and complete workout sessions
* Tracks **start time, end time, and total duration**
* Real-time workout timer
* Mark exercises as completed during a workout

### Routine Management

* Preloaded routines (Push, Pull, Legs)
* Create **custom routines**
* Add exercises with **sets and reps**
* Custom routines are **saved and persist across app restarts**

### Workout History

* Displays a list of all completed workouts
* Shows:

  * Routine name
  * Duration
  * Exercises completed
  * Start time
* Stored using **Room Database**

### Stats Screen

* Total workouts completed
* Total time spent working out
* Average workout duration

### UI/UX

* Clean, modern interface using **Jetpack Compose**
* Dark mode styling
* Card-based layout for readability
* Smooth navigation between screens

---

## Technologies Used

* **Kotlin**
* **Jetpack Compose**
* **Android Navigation Component**
* **ViewModel + StateFlow**
* **Room Database (SQLite)**
* **Coroutines**

---

## Architecture

The app follows a **modern Android architecture**:

* **ViewModel**

  * Handles UI logic and state
  * Manages workout timer and user interactions

* **StateFlow**

  * Reactive UI updates
  * Ensures smooth state management across screens

* **Room Database**

  * Stores workout history
  * Stores custom routines
---

## How to Run

1. Clone the repository
2. Open in Android Studio
3. Sync Gradle
4. Run on an emulator or physical device

---

## Project Requirements Met

* ✅ Multiple screens (Home, Routines, Workout, History, Stats)
* ✅ Users can input custom workouts and exercises
* ✅ Tracks workout start and end times
* ✅ Users can check off exercises during workouts
* ✅ Workout logs saved using Room
* ✅ Displays past workouts and statistics
* ✅ Uses ViewModel for UI logic
* ✅ Handles lifecycle events (timer + state)

---

## Authors

* Jamius Cheatham
* Lance Kimani
* Matthew Radin

---

## 📌 Notes

This project was developed as part of a course assignment and demonstrates key Android development concepts including state management, persistence, and UI design.
