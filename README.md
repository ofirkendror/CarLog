# CarLog 🚗

An Android app for managing your vehicles in one place — fuel tracking, maintenance reminders, and expense monitoring.

Built as a final project, CarLog helps drivers keep a clear record of everything related to their car instead of scattering it across notes and receipts.

## Screenshots

<p align="center">
  <img src="docs/screenshots/expenses.png" width="410" alt="Expenses list and breakdown chart">
  <img src="docs/screenshots/fuel.png" width="410" alt="Fuel log and consumption chart">
</p>

<p align="center">
  <img src="docs/screenshots/add-car.png" width="220" alt="Add a new car">
</p>

## Features

- **Vehicle management** — add and manage multiple cars, with details fetched from a vehicle data API by license plate
- **Fuel tracking** — log every fueling and follow consumption over time
- **Maintenance reminders** — treatments and service history with alarm notifications
- **Expense monitoring** — track car-related expenses with charts
- **User accounts** — registration and login with Firebase Authentication, data synced in Firebase Realtime Database
- **Car brand logos** — automatic logo matching for hundreds of manufacturers

## Tech Stack

- **Language:** Java
- **Platform:** Android (min SDK 27, target SDK 36)
- **Backend:** Firebase Authentication, Firebase Realtime Database
- **Networking:** OkHttp, Gson
- **UI:** Material Components, Glide, MPAndroidChart

## Getting Started

1. Clone the repository and open it in Android Studio.
2. Create a Firebase project, register the Android app (`com.example.carlog`), and place your own `google-services.json` in the `app/` folder. This file is intentionally not included in the repository.
3. Build and run on an emulator or a physical device.

## Author

**Ofir Ken-Dror** — [github.com/ofirkendror](https://github.com/ofirkendror)
