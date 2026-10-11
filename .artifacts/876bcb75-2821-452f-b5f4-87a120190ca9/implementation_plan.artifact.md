# Implementation Plan - Real Dark Web Breach Scan Integration

Is plan ka maqsad current simulated "Data Leak Scanner" ko ek asli functionality mein badalna hai. Jab user "SCAN" button par click karega, to app use global standard website `haveibeenpwned.com` par redirect karega aur uski email ID ko auto-copy kar dega taaki wo turant check kar sake.

## User Review Required

> [!IMPORTANT]
> - **Clipboard Integration**: User ki email ID automatically clipboard par copy ho jayegi taaki wo website par ja kar seedha "Paste" kar sakein.
> - **External Redirect**: App ab browser (Chrome/Edge/etc.) ko trigger karega `haveibeenpwned.com` kholne ke liye.
> - **Note**: Chunki `haveibeenpwned` security reasons ki wajah se external site se direct input allow nahi karta, isliye user ko khud se paste karna hoga (jo app ne copy kar diya hoga).

## Proposed Changes

### [Component] Features - Tools (Password Hub)

#### [MODIFY] [PasswordToolsScreen.kt](file:///C:/Users/nites/OneDrive/Desktop/MyApplication/app/src/main/java/com/example/myapplication/features/tools/PasswordToolsScreen.kt)

1.  **Refactor Scan Button Logic**:
    - `isBreachScanning` animation ke baad, hum user ki email ID fetch karenge.
    - `LocalClipboardManager` ka upyog karke email ko copy karenge.
    - `RakshaIntents.openUrl` ka upyog karke `https://haveibeenpwned.com/` kholenge.
    - Ek Toast ya Snackbar dikhayenge: "Email copied! Please paste it on the website to check."

2.  **UI Feedback**:
    - Scan button click karne par ek chota loading animation dikhayenge pehle ki tarah, phir redirect karenge.

## Verification Plan

### Automated Tests
- Build verify karenge `./gradlew assembleDebug`.

### Manual Verification
- "Data Leak Scanner" section mein ja kar "SCAN" button dabayenge.
- Verify karenge ki browser khul raha hai aur `haveibeenpwned.com` load ho rahi hai.
- Website par search bar mein "Paste" karke verify karenge ki hamari sahi email ID aa rahi hai.
