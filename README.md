# Garud Kavach — Android

![Security Platform](https://img.shields.io/badge/Security-Platform-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Hilt](https://img.shields.io/badge/DI-Hilt-yellow)
![OSM](https://img.shields.io/badge/Maps-OpenStreetMap-7EBC6F?logo=openstreetmap&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-yellow.svg)

## 📋 Overview

**Garud Kavach** for Android is the native companion to the [Garud Kavach](https://github.com/ayushsingh-22/Garud-Kavach) web platform — a comprehensive security services management system. It ports the same role-based experience (Customer, Guard, HR, Manager, Super Admin, Finance) to a multi-module Jetpack Compose app: service booking with live status tracking, guard duty/SOS controls with background location tracking, live guard maps, payroll and invoicing, audit logs, and an LLM-powered chatbot — all sharing one Kotlin codebase against the same Go backend ([`Garud-Kavach-Server`](https://github.com/ayushsingh-22/Garud-Kavach-Server)).

### ▶️ Live Demo — try it in your browser

<p align="center">
  <a href="https://ayushsingh-22.github.io/Garud-Kavach-Android/">
    <img src="https://img.shields.io/badge/▶%20Open%20the%20interactive%20demo-GitHub%20Pages-EA580C?style=for-the-badge" alt="Open the interactive demo"/>
  </a>
</p>

The link opens an interactive browser version of the app's **demo mode**, with nothing to install and no sign-up. It mirrors the native screens, sample data and flows, so you can explore the app as **Super Admin, Manager, HR, Finance or Customer**:

- Live guard map with moving guards and an active SOS to acknowledge
- Request approval and auto/manual guard assignment
- Shift scheduling, leave approvals, and payroll that HR finalizes and Finance pays
- Revenue/P&L trend chart, invoices and expenses
- The customer's 3-step booking flow, booking tracking and the AI assistant
- Light and dark themes, notifications, and an audit log that records every action you take

Jump straight to a screen with links like [`#/superadmin/map`](https://ayushsingh-22.github.io/Garud-Kavach-Android/#/superadmin/map), [`#/hr/payroll`](https://ayushsingh-22.github.io/Garud-Kavach-Android/#/hr/payroll) or [`#/customer/book`](https://ayushsingh-22.github.io/Garud-Kavach-Android/#/customer/book). Everything runs in the browser, and changes reset when you tap **Exit demo**. The source is in [`web-demo/`](./web-demo) (React + Vite + Leaflet) and deploys with [`.github/workflows/web-demo.yml`](./.github/workflows/web-demo.yml).

**In the native app**, the same demo is built in: tap **Try the demo** on the login screen, or open the deep link `garudkavach://demo` (role picker) or `garudkavach://demo/<superadmin|manager|hr|finance|customer>`. It runs entirely on the device with no backend calls, and you can switch roles from the **Viewing as ▾** menu in the demo banner.

### 📱 App Screens

<table align="center">
  <tr>
    <td align="center" width="33%"><img src="./screenshots/01-superadmin-overview.png" width="100%" alt="Super Admin overview"/><br/><sub><b>Super Admin · Overview</b></sub></td>
    <td align="center" width="33%"><img src="./screenshots/02-superadmin-live-map.png" width="100%" alt="Super Admin live guard map"/><br/><sub><b>Super Admin · Live Map</b></sub></td>
    <td align="center" width="33%"><img src="./screenshots/03-manager-overview.png" width="100%" alt="Manager operations overview"/><br/><sub><b>Manager · Operations Overview</b></sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="./screenshots/04-manager-audit-logs.png" width="100%" alt="Manager audit logs"/><br/><sub><b>Manager · Audit Logs</b></sub></td>
    <td align="center" width="33%"><img src="./screenshots/05-hr-guard-directory.png" width="100%" alt="HR guard directory"/><br/><sub><b>HR · Guard Directory</b></sub></td>
    <td align="center" width="33%"><img src="./screenshots/06-hr-payroll.png" width="100%" alt="HR payroll"/><br/><sub><b>HR · Payroll</b></sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="./screenshots/07-finance-dashboard.png" width="100%" alt="Finance dashboard with revenue and P&amp;L charts"/><br/><sub><b>Finance · Dashboard</b></sub></td>
    <td align="center" width="33%"><img src="./screenshots/08-customer-new-booking.png" width="100%" alt="Customer service booking"/><br/><sub><b>Customer · Book a Service</b></sub></td>
    <td align="center" width="33%"><img src="./screenshots/09-customer-my-bookings.png" width="100%" alt="Customer bookings list"/><br/><sub><b>Customer · My Bookings</b></sub></td>
  </tr>
</table>

> Guard-role screens are showcased in the [`Garud-Kavach-Guard`](https://github.com/ayushsingh-22/Garud-Kavach-Guard) README.

## ✨ Features

### 👤 Role-Based Experience (RBAC)
- **Super Admin:** System-wide oversight, live guard map, staff management, audit logs, analytics.
- **Customer:** Book services, track bookings with detailed status views, manage profile, raise queries.
- **HR:** Guard directory, shift scheduling, leave approvals, payroll processing.
- **Finance:** Invoicing, expense tracking, revenue/P&L trend charts.
- **Manager:** Operations overview, guard assignment, day-to-day oversight.
- **Guard:** Clock in/out, live shift schedule, one-tap SOS, incident reporting with camera capture, background location tracking.

### 🛡️ Guard & Operations Management
- **Live Tracking:** Real-time guard locations on an interactive map, powered by [osmdroid](https://github.com/osmdroid/osmdroid) + OpenStreetMap tiles — no API key required.
- **Duty Controls:** Clock in/out, connection status, and a double-tap-confirm SOS flow that mirrors the Guard PWA's safety UX.
- **Incident Reporting:** In-app camera capture, severity tagging, and offline queueing (Room + WorkManager) so reports sync once connectivity returns.
- **Guard Directory & Shifts:** Document expiry alerts, assignment status, shift rosters, and leave management.

### 💼 Client Services
- **Service Booking:** Book guards, transport security, CCTV, etc., with instant cost estimation and add-ons.
- **Booking Detail View:** Tap any booking to see full status history and details in a bottom sheet.
- **AI Chatbot:** Markdown-rendered, LLM-powered assistant for guided bookings and support, with session-aware chat history that resets on logout.

### 📊 Analytics & Reporting
- **Finance Dashboards:** Revenue/expense trend charts (Vico) and P&L summaries.
- **Audit Logs:** Structured, readable views of every tracked system event across Super Admin, Admin, and Manager roles.
- **Live Notifications:** FCM push notifications with an in-app notification center.

### 🎨 Design
- Material 3 theming with full light/dark mode support.
- Two brand palettes matching the web apps exactly: orange for admin-facing roles (Super Admin, Manager, HR, Finance, Customer), blue for the Guard role — mirroring the separate `Garud-Kavach` and `Garud-Kavach-Guard` web palettes.

## 🧰 Technology Stack

- **UI:** Jetpack Compose, Material 3, Navigation Compose
- **DI:** Hilt
- **Networking:** Retrofit, OkHttp, kotlinx.serialization, WebSockets (live tracking, admin events)
- **Persistence:** Room (offline incident/location queues), DataStore, EncryptedSharedPreferences (JWT storage)
- **Background work:** WorkManager (offline sync), foreground service (guard location tracking)
- **Maps:** osmdroid (OpenStreetMap) — no API key required
- **Media:** CameraX, Coil
- **Charts:** Vico (Compose-native)
- **Push:** Firebase Cloud Messaging
- **Backend:** Go (Golang), PostgreSQL, Redis, WebSockets — see [`Garud-Kavach-Server`](https://github.com/ayushsingh-22/Garud-Kavach-Server)

## 🚀 Installation

```bash
# Clone the Android app
git clone https://github.com/ayushsingh-22/Garud-Kavach-Android.git
cd Garud-Kavach-Android
```

1. Open the cloned folder directly in Android Studio (Koala+ recommended). The Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`) is committed, so Gradle sync works immediately — no separate wrapper generation step needed.
2. Create `local.properties` (gitignored) pointing at your Android SDK:
   ```properties
   sdk.dir=/path/to/Android/sdk
   ```
3. The app uses the deployed Render backend by default:
   `https://garud-kavach-server.onrender.com/`

   To point at a locally running [`Garud-Kavach-Server`](https://github.com/ayushsingh-22/Garud-Kavach-Server) from an emulator, add to `local.properties`:
   ```properties
   GARUD_BACKEND=local
   ```
   This selects `http://10.0.2.2:8080/`. Set `GARUD_BACKEND=render` (or remove the property) to go back to Render. For a physical device or custom host, `API_BASE_URL` takes highest precedence:
   ```properties
   API_BASE_URL=http://192.168.1.10:8080/
   ```
4. For push notifications, add your own `google-services.json` (Firebase config) to `app/` — gitignored, optional for local development.
5. Sync Gradle, then run the `app` configuration on a device/emulator running API 26+.

No Google Maps API key is required — live tracking runs entirely on osmdroid/OpenStreetMap.

## 📁 Project Structure

```
android/
├── app/                      # Application shell, navigation graph, theming entry point
├── core/
│   ├── common/               # Dispatchers, Result wrappers
│   ├── network/              # Retrofit APIs, models, auth interceptor/authenticator, WebSocket clients
│   ├── auth/                 # SessionManager, SessionState, AuthRepository
│   ├── database/             # Room (offline incident/location queues), sync workers
│   ├── designsystem/         # Theme, typography, motion, shared components (GkCard, scaffolds, states)
│   └── notifications/        # FCM token registration, notification center
├── feature/
│   ├── auth/                 # Login, signup, guard login
│   ├── customer/             # Booking, profile, booking detail
│   ├── guard/                # Duty controls, SOS, incident reporting, shift schedule
│   ├── hr/                   # Shifts, payroll, leave management
│   ├── finance/              # Invoicing, expenses, dashboards
│   ├── manager/              # Operations navigation
│   └── superadmin/           # Staff management, system navigation
├── shared/
│   ├── chat/                 # LLM chatbot widget + view model
│   ├── tracking/             # Guard location tracking service, duty/SOS state
│   ├── guards/                # Guard directory, live map (osmdroid)
│   ├── queries/               # Client query management
│   ├── finance/               # Shared finance data/presentation
│   ├── audit/                 # Audit log viewer
│   └── overview/              # Cross-role operations overview
└── gradle/libs.versions.toml # Centralized version catalog
```

## 🔒 Security & Authentication

- **JWT with auto-refresh:** OkHttp `Authenticator` transparently refreshes access tokens on 401; the session is only cleared on a genuine invalid-refresh-token response (401/403) — transient network errors never force a logout.
- **Encrypted token storage:** Tokens are stored via `EncryptedSharedPreferences`.
- **RBAC:** Navigation graph and API access are scoped per role (`Role.CUSTOMER`, `Role.GUARD`, `Role.HR`, `Role.FINANCE`, `Role.MANAGER`, `Role.SUPERADMIN`).
- **Audit Trails:** All significant admin/manager actions are visible in-app via the Audit Log screens.

## 🔜 Related Repositories

- [`Garud-Kavach`](https://github.com/ayushsingh-22/Garud-Kavach) — Admin/customer web dashboard (React)
- [`Garud-Kavach-Guard`](https://github.com/ayushsingh-22/Garud-Kavach-Guard) — Guard PWA (React)
- [`Garud-Kavach-Server`](https://github.com/ayushsingh-22/Garud-Kavach-Server) — Shared Go backend

## 📝 License

This project is licensed under the MIT License - see the LICENSE file for details.
