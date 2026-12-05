# RuleUp – Civic Issue Reporting & Management App

**RuleUp** is an Android application designed to simplify civic issue reporting by connecting citizens with a digital platform to report and track problems in their local communities.

From potholes and overflowing garbage to damaged streetlights and water leakage, RuleUp allows users to submit complaints, attach images, and monitor the progress of reported issues.

## 🚀 Features

- **User Authentication:** Secure user registration and login using Firebase Authentication.
- **Report Civic Issues:** Submit complaints with descriptions and relevant categories.
- **Image Upload:** Capture images using the camera or select them from the gallery.
- **Issue Tracking:** Monitor complaint statuses from submission to resolution.
- **My Complaints:** View previously submitted complaints and their details.
- **Cloud Database:** Store and retrieve complaint information using Firebase Realtime Database.
- **Session Management:** Maintain local user session information using SharedPreferences.
- **Location-Based Reporting:** Associate reported issues with geographic locations.

## 🛠️ Tech Stack

| Technology | Purpose |
|---|---|
| Java | Application development |
| XML | UI design and layouts |
| Android SDK | Android application framework |
| Android Studio | Development environment |
| Firebase Authentication | User authentication |
| Firebase Realtime Database | Cloud data storage |
| Google Maps | Geographic location integration |
| SharedPreferences | Local session management |
| Git & GitHub | Version control |

## 📱 Application Modules

1. **Splash Screen** – Application introduction and initialization.
2. **Login & Registration** – User authentication.
3. **Dashboard** – Main interface for accessing application features.
4. **Report Complaint** – Submit civic issues with descriptions, categories, images, and location details.
5. **My Complaints** – Access previously submitted complaints.
6. **Complaint Details** – View individual complaint information and status.
7. **Profile** – Manage user-related information.

## 🔄 Complaint Status Workflow

A complaint can progress through the following stages:

`Submitted → Pending → Under Review → In Progress → Resolved`

This workflow helps users understand the progress of their reported civic issues.

## ⚙️ Getting Started

### Prerequisites

- Android Studio
- Android SDK
- Java Development Kit (JDK)
- Firebase account
- Google Maps API key (for map integration)

### Installation

1. Clone the repository:

   ```bash
   git clone <YOUR_REPOSITORY_URL>
   ```

2. Open the project in Android Studio.

3. Configure your Firebase project:
   - Create a project in the [Firebase Console](https://console.firebase.google.com/).
   - Register your Android application.
   - Download `google-services.json`.
   - Place it inside the app module directory.

4. Configure your Google Maps API key if required.

5. Sync the Gradle project.

6. Run the application on an Android emulator or physical device.

## 🎯 Project Objective

The objective of RuleUp is to make civic issue reporting more accessible, organized, and transparent. By providing a centralized platform for reporting and tracking public infrastructure problems, the application aims to encourage citizen participation and improve community-level problem reporting.

## 👩‍💻 Developer

**Developed by:** Sanika Parkhe

**Project Type:** Individual Android Development Project

**Domain:** Mobile Application Development

---

*RuleUp – Report Issues. Track Progress. Improve Communities.*
