# AttendEase – Full-Stack Android Attendance Management System

AttendEase is a multi-user personal attendance management application for college students, built with a **Kotlin + XML + MVVM** Android frontend and a **Node.js + Express + MongoDB Atlas** REST API backend.

---

## Architecture

```text
Android App (Kotlin + XML + Material 3 + Retrofit + EncryptedSharedPreferences)
        │
        │  HTTPS / JSON REST API (JWT Bearer Auth)
        ▼
Node.js + Express Backend (attendease-backend)
        │
        │  Mongoose ODM
        ▼
MongoDB Atlas Cloud Database
```

All data ownership is derived strictly from the verified JWT on the backend; the Android app never connects directly to MongoDB.

---

## Project Structure

```text
AttendEase/
├── attendease-backend/               # Node.js + Express + Mongoose REST API
│   ├── server.js
│   ├── package.json
│   ├── .env.example
│   ├── postman/
│   │   └── AttendEase.postman_collection.json
│   ├── src/
│   │   ├── config/                   # env.js, db.js
│   │   ├── models/                   # User.js, Semester.js, Subject.js, Attendance.js
│   │   ├── controllers/              # auth, user, semester, subject, attendance, dashboard
│   │   ├── routes/                   # Express route definitions + express-validator
│   │   ├── middleware/               # authMiddleware, validateMiddleware, errorMiddleware
│   │   ├── services/                 # attendanceCalculationService.js
│   │   └── utils/                    # apiResponse.js, appError.js, jwt.js
│   └── tests/                        # Node test runner + Supertest integration tests
│
└── AttendEase-Android/               # Kotlin + XML Android Studio project (minSdk 26)
    ├── build.gradle.kts
    ├── settings.gradle.kts
    ├── gradle.properties             # ATTENDEASE_API_BASE_URL configuration
    └── app/src/main/
        ├── AndroidManifest.xml
        ├── java/com/attendease/
        │   ├── AttendEaseApp.kt
        │   ├── data/api/             # ApiService, AuthInterceptor, RetrofitClient
        │   ├── data/models/          # Request/Response DTOs
        │   ├── data/repository/      # Auth, Semester, Subject, Attendance, Dashboard
        │   ├── viewmodel/            # MVVM ViewModels + ViewModelFactory
        │   ├── ui/                   # MainActivity + 10 XML-backed Fragments & Adapters
        │   └── utils/                # SessionManager (EncryptedSharedPreferences), ThemeManager, DateUtils, AttendanceCalculatorHelper
        └── res/                      # XML layouts, Material 3 Day/Night themes, nav_graph, drawables
```

---

## 1. Backend Setup (`attendease-backend`)

### Prerequisites
- Node.js 20+ (tested on Node v22.19.0)
- A **MongoDB Atlas** cluster with a database user (`readWrite`) and IP access configured under **Network Access**.

### Configure Environment Variables
1. Copy `attendease-backend/.env.example` to `attendease-backend/.env`:
   ```bash
   cd attendease-backend
   cp .env.example .env
   ```
2. Edit `attendease-backend/.env`:
   - `MONGODB_URI`: Your MongoDB Atlas connection string (`mongodb+srv://<username>:<password>@<cluster-url>/attendease?retryWrites=true&w=majority&appName=AttendEase`).
   - `JWT_SECRET`: A strong random string (at least 32 characters). Generate one with:
     ```bash
     node -e "console.log(require('crypto').randomBytes(64).toString('hex'))"
     ```
   - `PORT`: Defaults to `5000`.

### Install & Run
```bash
cd attendease-backend
npm install
npm run dev       # Development with auto-reload
# or
npm start         # Production
```

Verify the server is live:
```bash
curl http://localhost:5000/api/health
```

### Run Backend Tests
```bash
cd attendease-backend
npm test
```
*(Ensure your current IP address is whitelisted in MongoDB Atlas → Network Access before running DB integration tests.)*

---

## 2. Backend Deployment (Render)

1. Push your repository to GitHub (`.env` is ignored by `.gitignore`; never commit real credentials).
2. In **Render**, create a new **Web Service** connected to your repository:
   - **Root Directory:** `attendease-backend`
   - **Build Command:** `npm install`
   - **Start Command:** `npm start`
3. Add **Environment Variables** in Render:
   - `NODE_ENV=production`
   - `MONGODB_URI=<your-atlas-uri>`
   - `JWT_SECRET=<your-64-char-secret>`
   - `JWT_EXPIRES_IN=7d`
   - `CORS_ORIGIN=*`
4. In MongoDB Atlas **Network Access**, allow Render outbound IPs (or `0.0.0.0/0` with strong database user credentials).
5. Note on Render Free Tier: free instances sleep after ~15 minutes of inactivity and take ~30–50 seconds on the first cold request. If targeting Render Free Tier, increase OkHttp timeouts in `RetrofitClient.kt` to `60` seconds.

---

## 3. Android App Setup & APK Build (`AttendEase-Android`)

### Configure Backend URL
Edit `AttendEase-Android/gradle.properties`:
- **Android Emulator** talking to local backend:
  ```properties
  ATTENDEASE_API_BASE_URL=http://10.0.2.2:5000/
  ```
- **Production / Render HTTPS backend**:
  ```properties
  ATTENDEASE_API_BASE_URL=https://your-service.onrender.com/
  ```
  *(Note: `network_security_config.xml` enforces HTTPS for all non-local domains.)*

### Build Debug APK (Command Line)
```powershell
cd AttendEase-Android
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat testDebugUnitTest assembleDebug "-Pkotlin.compiler.execution.strategy=in-process"
```
Generated installable APK:
`AttendEase-Android/app/build/outputs/apk/debug/app-debug.apk`

Install onto a connected device or running emulator:
```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### Build Signed Release APK (Android Studio)
1. Open `AttendEase-Android` in **Android Studio**.
2. Go to **Build → Generate Signed Bundle / APK → APK**.
3. Create or select your release `.jks` keystore (excluded from Git via `.gitignore`).
4. Select the **release** build variant and build.

---

## 4. REST API Endpoints & Testing Collection

Import `attendease-backend/postman/AttendEase.postman_collection.json` into Postman or Insomnia.

| Area | Method | Endpoint | Auth |
| :--- | :--- | :--- | :--- |
| Health | `GET` | `/api/health` | Public |
| Auth | `POST` | `/api/auth/register` | Public |
| Auth | `POST` | `/api/auth/login` | Public |
| Auth | `GET` | `/api/auth/me` | Bearer JWT |
| User | `GET` | `/api/users/profile` | Bearer JWT |
| User | `PUT` | `/api/users/profile` | Bearer JWT |
| Semesters | `GET` | `/api/semesters` | Bearer JWT |
| Semesters | `POST` | `/api/semesters` | Bearer JWT |
| Semesters | `PUT` | `/api/semesters/:id` | Bearer JWT |
| Semesters | `PATCH` | `/api/semesters/:id/activate` | Bearer JWT |
| Semesters | `DELETE` | `/api/semesters/:id` | Bearer JWT |
| Subjects | `GET` | `/api/subjects` | Bearer JWT |
| Subjects | `POST` | `/api/subjects` | Bearer JWT |
| Subjects | `PUT` | `/api/subjects/:id` | Bearer JWT |
| Subjects | `DELETE` | `/api/subjects/:id` | Bearer JWT |
| Attendance | `GET` | `/api/attendance` | Bearer JWT |
| Attendance | `POST` | `/api/attendance` | Bearer JWT |
| Attendance | `PUT` | `/api/attendance/:id` | Bearer JWT |
| Attendance | `DELETE` | `/api/attendance/:id` | Bearer JWT |
| Dashboard | `GET` | `/api/dashboard` | Bearer JWT |
| Dashboard | `GET` | `/api/dashboard/subjects/:subjectId` | Bearer JWT |

### Attendance Calculation Rules
- **Subject Percentage:** `(Present / Total) × 100` (returns `null` / `"No classes yet"` when `Total = 0`).
- **Weighted Overall Percentage:** `(Sum of Present / Sum of Total) × 100` (never averaged across subject percentages).
- **Smart Calculator:** `x = ceil((R × T - P) / (1 - R))` when below target `R`; `floor((P - R × T) / R)` for maximum missable classes when at or above `R`; handles `T = 0` and `R = 100%` edge cases explicitly.
