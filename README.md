# 🛡️ RakshaTrace - Next-Gen AI-Powered Mobile Security & Privacy Suite

![Android SDK](https://img.shields.io/badge/Android%20SDK-37-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-2026.02-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-Latest-757575?style=for-the-badge&logo=materialdesign&logoColor=white)
![Gemini AI](https://img.shields.io/badge/Google%20Gemini-3.5%20Flash-8E7CC3?style=for-the-badge&logo=google&logoColor=white)
![Supabase](https://img.shields.io/badge/Supabase-Auth%20%26%20Edge-3ECF8E?style=for-the-badge&logo=supabase&logoColor=white)

**RakshaTrace** is a comprehensive, production-grade Android security and privacy application engineered to protect mobile users against modern cyber threats. Built with 100% declarative **Jetpack Compose** and **Material 3**, RakshaTrace integrates real-time hardware monitoring, heuristic threat detection, regional Hinglish scam protection, and a RAG-powered AI Assistant into an all-in-one privacy shield.

---

## 🌟 Key Modules & Feature Overview

### 🌐 1. Hybrid Multi-Tier URL & Phishing Defense
* **Tier 1 (Google Safe Browsing API v4):** Queries Google Cloud Threat Intelligence over HTTPS to catch known `MALWARE`, `SOCIAL_ENGINEERING` (Phishing), and `UNWANTED_SOFTWARE`.
* **Tier 2 (RakshaTrace On-Device Engine):**
  * **Levenshtein Distance Edit Distance:** Detects brand typosquatting (`paypa1.com`, `g00gle.com`).
  * **Punycode IDN Homograph Detector:** Catches Unicode spoofing (`xn--...`).
  * **RDAP Domain Registry Fetcher:** Queries ICANN registry servers (`rdap.org`) for exact domain creation date & registrar details (flags domains < 1 year old).
  * **Shannon Entropy & DNS Resolution:** Identifies random DGA subdomains and resolves IPv4/IPv6 server IP assets.
* **Website Security Dossier (Kundali UI):** Complete technical breakdown card displaying Favicon Logo, Domain Registrar, Creation Date, Server IPs, SSL status, and threat checklist.

### 📩 2. SMS Fraud & Regional Scam Protection
* **Inbox Scanner:** Audits incoming messages via Android `content://sms/inbox` ContentResolver.
* **Spoofing Guard:** Penalizes private 10-digit numbers claiming to be official entities (SBI, Jio, HDFC) with an instant +60 DANGER score.
* **Shortlink Penalty:** Flags shortened links (`bit.ly`, `tinyurl`) with a +50 score penalty.
* **Hinglish & Regional Scam Heuristics (`auditHinglishScamPatterns`):** Catches real Indian scam patterns:
  * Electricity Bill Disconnect Scams (*"Aaj raat bijli line kat di jayegi"*)
  * Fake Work-From-Home Task Scams (*"Daily earn 2000-5000"*)
  * QR Code PIN Payment Fraud (*"Paise lene ke liye PIN daalein"*)
  * KBC Lottery & Reward Phishing (*"25 Lakh KBC lottery winner"*)
  * Banking / KYC Block Threats (*"SBI account block hone wala hai"*)
* **Zero False Positives:** Casual Hinglish conversations (*"Bhai shaam ko milte hain"*) remain 100% SAFE.

### 📡 3. Wi-Fi Subnet Intruder Radar & Vendor Lookup
* **High-Concurrency Subnet Ping:** Scans all 254 IP addresses (`192.168.x.1-254`) on local Wi-Fi using 32 parallel coroutine threads.
* **Multi-Port Probing:** Probes ports 135, 445, 80, 8008, 62078, 9100, 554, 22 to identify connected host types.
* **MAC Vendor Resolution:** Resolves brand signatures (**Apple Inc., Samsung, Xiaomi, OnePlus, Google Pixel, Sony Bravia, TP-Link, Windows PC, HP Printer**, etc.).

### 🛡️ 4. App Audit, Privacy & Permission Manager
* **Quantum Privacy Ring & Active Usage Dashboard:** Uses `AppOpsManager` and `UsageStatsManager` to audit active Camera, Microphone, Location, Files, SMS, Contacts, Call Logs, Phone, Calendar usage over 24h & 7d windows.
* **1-Tap System Permission Revoke:** Displays real app icons (`app.icon`) and provides a 1-tap Settings button (⚙️) launching Android System App Info (`Settings.ACTION_APPLICATION_DETAILS_SETTINGS`) directly.
* **`ON_RESUME` Lifecycle Auto-Refresh:** Automatically re-scans and updates screens as soon as the user returns from Android Settings.
* **Hidden Spyware Scanner:** Detects stealth stalkerware apps lacking a launcher icon (`launchIntent == null`) while holding sensitive permissions.

### 💾 5. Deep Storage Audit & File Scanner
* **System Directory Traversal:** Audits storage (`MANAGE_EXTERNAL_STORAGE`) for hidden APKs, large files (>100MB), tracking junk/cache, and spoofed file extensions (`.pdf.apk`).

### 🤖 6. Raksha AI Security Assistant & RAG Engine
* **RAG Architecture (`RakshaAIContext`):** Extracts hidden URL & permission diagnostic context from chat messages and feeds real live data into Gemini AI prompts.
* **Natural Dual Language:** Responds in clean English or Hinglish based on user input.
* **Concise 1-2 Line Home Briefing:** Daily security status card with numeric digits (`92%`) and zero emojis.

### 🧰 7. Security Tools Suite
* **App Lock & Encrypted Vault:** BiometricPrompt/PIN verification for local media encryption + Foreground service monitoring app switches with **Instant Top Sorting** for locked apps.
* **CameraX & ML Kit QR Scanner:** Live camera preview + barcode vision API with Favicon lookup and Gallery screenshot picker.
* **Network Speed Test Engine:** Real-time Mbps measurement using Ktor REST calls and Android hardware `TrafficStats`.
* **Emergency SOS Suite:** Direct dial intents for 112 (Emergency), 1930 (Cyber Fraud Hotline), `*#21#` / `##002#` (Call Forwarding Audit), and Find My Device.
* **Google Authentication:** 100% Secure Google Credential Manager + SHA-256 Hashed Nonce + Supabase IDToken Auth with encrypted local session backup.

---

## 🛠️ Technology Stack & Dependencies

| Layer | Component / Library |
| :--- | :--- |
| **Language & SDK** | Kotlin 2.2.10, Android SDK 37 (Min SDK 24) |
| **UI Framework** | Jetpack Compose 2026.02.01 BOM, Material 3, Custom Canvas Meters |
| **Asynchronous Engine** | Kotlin Coroutines, StateFlow, SharedFlow, Dispatchers.IO |
| **Authentication & Cloud** | Google Credential Manager API, SHA-256 Nonce, Supabase Auth & Postgrest |
| **Artificial Intelligence** | Google Gemini `gemini-3.5-flash-lite` REST API, RAG Architecture |
| **Machine Vision & Camera** | CameraX 1.4.1, Google ML Kit Barcode Scanning 17.3.0 |
| **Networking & HTTP** | Ktor Client 3.1.1, `HttpURLConnection`, Ktor Android Engine |
| **Local Database & Storage** | Room SQLite 2.8.4, Preferences DataStore 1.1.3 |
| **Image Loading** | Coil Compose 2.6.0 |

---

## 🚀 How to Build and Run Locally

1. **Clone the Repository:**
   ```bash
   git clone https://github.com/CyberNiteshHub/rakshatrace.git
   cd rakshatrace
   ```

2. **Open in Android Studio:**
   * Open Android Studio Ladybug (2024.2.1+) or newer.
   * Allow Gradle to sync dependencies automatically.

3. **Build Debug APK:**
   ```bash
   ./gradlew :app:assembleDebug
   ```
   * Generated APK path: `app/build/outputs/apk/debug/app-debug.apk`

4. **Deploy to Device / Emulator:**
   * Select a device or Google Play-enabled emulator and press `Shift + F10` (Run).

---

## 🔒 Security & Privacy Commitments

* **On-Device First Processing:** Permission auditing, SMS scam heuristics, storage traversal, and Wi-Fi scanning run 100% locally on the device.
* **Zero Data Harvesting:** RakshaTrace does not harvest, sell, or track user contacts or private messages.
* **Transparent Permissions:** Every requested permission is documented and justified in the App Data Transparency module.

---

## 👤 Author & Credits

* **Developer:** [CyberNiteshHub](https://github.com/CyberNiteshHub)
* **Project Name:** RakshaTrace - Secure Digital Identity & Privacy Shield
* **License:** Open Source for Educational & Portfolio Purposes.
