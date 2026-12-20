<div align="center">

# 🛡️ RAKSHATRACE
### *Next-Gen AI-Powered Mobile Security & Digital Privacy Shield*

[![Android SDK](https://img.shields.io/badge/Android%20SDK-37-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-2026.02-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Material%203-Latest-757575?style=for-the-badge&logo=materialdesign&logoColor=white)](https://m3.material.io)
[![Google Gemini AI](https://img.shields.io/badge/Google%20Gemini-3.5%20Flash-8E7CC3?style=for-the-badge&logo=google&logoColor=white)](https://deepmind.google/technologies/gemini)
[![Supabase Auth](https://img.shields.io/badge/Supabase-Auth%20%26%20Edge-3ECF8E?style=for-the-badge&logo=supabase&logoColor=white)](https://supabase.com)

<p align="center">
  <b>RakshaTrace</b> is a production-grade, privacy-first Android security application engineered to defend smartphone users against modern mobile threats — including phishing links, Hinglish financial scams, stalkerware, Wi-Fi eavesdroppers, and background privacy intrusions.
</p>

[Key Features](#-key-security-modules) • [Architecture](#-system-architecture) • [Getting Started](#-getting-started) • [Tech Stack](#-technologies--libraries) • [License](#-license)

</div>

---

## 📌 Executive Overview

In an era of rising mobile cybercrime, traditional antivirus applications often rely on static signature files or present confusing technical jargon. **RakshaTrace** bridges the gap by combining **hardware-level Android APIs**, **real-time network heuristics**, and a **RAG-powered AI Assistant** that translates complex security threats into simple, actionable guidance.

```
                  +-------------------------------------------------+
                  |                RAKSHATRACE APP                  |
                  +-------------------------------------------------+
                                           |
         +---------------------------------+---------------------------------+
         |                                 |                                 |
+------------------+             +-------------------+             +-------------------+
| HYBRID URL TIER  |             |  HINGLISH SCAM    |             |  SUBNET RADAR     |
| - SafeBrowsing v4|             |  - SMS Fraud      |             |  - 254 Local IPs  |
| - RDAP Registry  |             |  - Spoofing Guard |             |  - MAC Vendors    |
| - Levenshtein    |             |  - 0 False Positive|            |  - Port Probing   |
+------------------+             +-------------------+             +-------------------+
         |                                 |                                 |
         +---------------------------------+---------------------------------+
                                           |
                  +-------------------------------------------------+
                  |      RAKSHATRACE AI ENGINE (RAG + GEMINI)      |
                  +-------------------------------------------------+
```

---

## 🚀 Key Security Modules

### 🌐 1. Hybrid Multi-Tier URL & Phishing Defense
* **Tier 1 (Google Safe Browsing API v4):** HTTPS cloud threat lookup querying Google's global malware and social engineering database.
* **Tier 2 (RakshaTrace On-Device Engine):**
  * **Levenshtein Distance Edit Distance:** Identifies typosquatting domains (`paypa1.com`, `g00gle.com`).
  * **Punycode IDN Homograph Detector:** Catches Unicode spoofing (`xn--...`).
  * **RDAP Domain Registry Fetcher:** Queries ICANN registry servers (`rdap.org`) for exact domain creation date & registrar details (flags domains < 1 year old).
  * **Shannon Entropy & DNS Resolution:** Identifies random DGA subdomains and resolves IPv4/IPv6 server IP assets.
* **Website Security Dossier (Kundali UI):** Technical breakdown card displaying Favicon Logo, Domain Registrar, Creation Date, Server IPs, SSL status, and threat checklist.

### 📩 2. SMS Fraud & Regional Scam Protection
* **Inbox Scanner:** Audits incoming messages via Android `content://sms/inbox` ContentResolver.
* **Spoofing Guard:** Penalizes private 10-digit numbers claiming to be official entities (SBI, Jio, HDFC) with an instant +60 DANGER score.
* **Hinglish Scam Heuristics (`auditHinglishScamPatterns`):** Catches real Indian scam patterns:
  * Electricity Bill Disconnect Scams (*"Aaj raat bijli line kat di jayegi"*)
  * Fake Work-From-Home Task Scams (*"Daily earn 2000-5000"*)
  * QR Code PIN Payment Fraud (*"Paise lene ke liye PIN daalein"*)
  * KBC Lottery & Reward Phishing (*"25 Lakh KBC lottery winner"*)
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

---

## 🛠️ Technologies & Libraries

```
+------------------+-------------------------------------------------------+
| Category         | Technologies Used                                     |
+------------------+-------------------------------------------------------+
| Language & SDK   | Kotlin 2.2.10, Android SDK 37 (Min SDK 24)           |
| UI Architecture  | Jetpack Compose 2026.02.01 BOM, Material 3, Custom Canvas|
| Asynchronous     | Kotlin Coroutines, StateFlow, SharedFlow, Dispatchers |
| Cloud & Auth     | Google Credential Manager API, SHA-256 Nonce, Supabase|
| AI Intelligence  | Google Gemini 3.5 Flash REST API, RAG Engine          |
| Machine Vision   | CameraX 1.4.1, Google ML Kit Barcode Scanning 17.3.0   |
| Networking & REST| Ktor Client 3.1.1, Google Safe Browsing API v4        |
| Local Database   | Room SQLite 2.8.4, Preferences DataStore 1.1.3        |
| Image Processing | Coil Compose 2.6.0                                    |
+------------------+-------------------------------------------------------+
```

---

## 📁 Repository Directory Map

```text
com.rakshatrace.secure
├── ai/                      # RAG Engine & Gemini AI Integration
│   ├── RakshaAIContext.kt    # RAG Context Extractor
│   ├── RakshaAIEngine.kt     # Gemini REST Client
│   └── RakshaChatScreen.kt   # Chat UI Component
├── core/                    # Supabase Client Core
├── data/                    # Database & DataStore Layer
│   ├── database/            # Room SQLite Entities & DAOs
│   └── datastore/           # Encrypted Preferences DataStore
├── domain/model/            # Data Models & Enums
├── features/                # Feature Modules
│   ├── home/                # Home Security Meter & AI Briefing
│   ├── protect/             # Wi-Fi Radar, AppWatch, Device Security
│   ├── scan/                # Full Smart Scan Engine
│   ├── scanner/             # URL Dossier, Privacy Dashboard, Storage
│   └── tools/               # App Lock, Vault, Speed Test, Emergency
├── security/                # Security Engine Core Scanner
├── service/                 # App Lock & Real-Time Guard Services
└── ui/                      # Main Activity, Navigation, & Theme
```

---

## 🏁 Getting Started

### Prerequisites
* Android Studio Ladybug (2024.2.1) or newer.
* JDK 17.
* Android Device or Emulator running Android 7.0 (API Level 24) or higher.

### Build Commands

```bash
# Clone the repository
git clone https://github.com/CyberNiteshHub/rakshatrace.git
cd rakshatrace

# Build Debug APK
./gradlew :app:assembleDebug
```

> **APK Output Path:** `app/build/outputs/apk/debug/app-debug.apk`

---

## 🔒 Security & Privacy Commitments

* **On-Device First:** Storage traversal, permission audits, SMS scam heuristics, and Wi-Fi scanning run 100% locally on the device.
* **Zero Tracking:** RakshaTrace does not harvest, sell, or collect user contacts or private messages.
* **Data Transparency:** All requested permissions are justified in the App Data Transparency screen.

---

## 👤 Author & License

* **Developer:** [CyberNiteshHub](https://github.com/CyberNiteshHub)
* **Project Name:** RakshaTrace - Secure Digital Identity & Privacy Shield
* **License:** Open Source for Educational & Portfolio Purposes.
