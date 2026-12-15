# Google Play Store Compliance & Declaration Guide — SMFTA Voice

> **Package:** `com.saymon.smftavoice`  
> **App Name:** SMFTA Voice

---

## 1. AccessibilityService API Declaration (`BIND_ACCESSIBILITY_SERVICE`)

- **Core Functionality:** SMFTA Voice is a hands-free Bangla/Banglish/English voice assistant enabling users to control their own Android device via spoken commands.
- **Declared Actions Performed:**
  1. Global navigation (`GLOBAL_ACTION_BACK`, `GLOBAL_ACTION_HOME`, `GLOBAL_ACTION_RECENTS`, `GLOBAL_ACTION_NOTIFICATIONS`).
  2. Finding and clicking visible UI labels requested explicitly by the user (`click_text`).
  3. Inserting dictated text into non-sensitive focused text inputs (`type_text`).
  4. Scrolling scrollable containers forward/backward (`scroll`).
  5. Detecting sensitive screens (password/OTP/PIN/payment) solely to **hard-stop** automation and protect user privacy.
- **Explicit Non-Abuse Guarantees:**
  - Never collects, uploads, or shares screen hierarchy data to developer servers.
  - Never bypasses Android privacy indicators, permission dialogs, or lock screens.
  - Never enters or reads passwords, OTPs, PINs, or payment details.
  - Never initiates calls (`ACTION_CALL` is not requested; only `ACTION_DIAL` is used).

---

## 2. Foreground Service (`foregroundServiceType`) Declarations

| Service | `foregroundServiceType` | User-Visible Benefit & Stop Mechanism |
|---|---|---|
| `FloatingHudService` | `specialUse` (`Floating voice assistant launcher overlay`) | Displays a user-enabled draggable voice orb over other apps. Always shows a persistent notification with a one-tap **Stop** button; long-pressing the orb also terminates the service immediately. |
| `WakeWordService` | `microphone` | Performs 100% offline on-device `"Hey SMFTA"` keyword detection using Vosk so users can activate voice commands hands-free. Never starts automatically on boot; requires explicit user opt-in and shows an ongoing microphone notification with one-tap **Stop**. |
| `ScreenVisionService` | `mediaProjection` | Runs strictly for a single screenshot frame after fresh per-session Android `MediaProjection` user consent, then stops the projection and foreground service immediately. |

---

## 3. System Integrity & Dynamic Code Loading (DCL) Compliance

- Native Vosk inference libraries (`.so`) are compiled and bundled strictly inside the signed APK/AAB via Maven Central (`com.alphacephei:vosk-android` and `net.java.dev.jna:jna`).
- On-demand downloads from `https://alphacephei.com/vosk/models/...` contain **only static acoustic model data files** (no `.dex`, `.jar`, `.so`, or `.apk` files). `VoskModelManager.extractZipSafely()` actively rejects executable extensions and Zip-Slip paths.

---

## 4. Data Safety Form Summary

- **Data collected by developer:** None (0 bytes sent to developer servers).
- **Data shared with third parties:** Only user-initiated prompts/vision frames sent directly to the user's own BYO AI provider configured in Settings.
- **Security practices:** API keys encrypted on-device with Android Keystore AES-256-GCM; all network requests use HTTPS; user can delete all chat history, local memories, and downloaded wake models in-app.

---

## 5. Required Play Store Review Video Checklist

Before submitting to Google Play Console, record a 1–2 minute screen recording showing:
1. Opening **SMFTA Voice** → **Permissions** tab showing clear Bangla disclosure before enabling Accessibility Service.
2. Enabling **SMFTA Voice Control** in Android Accessibility Settings.
3. Returning to **Voice** tab and demonstrating:
   - Spoken/typed command `"পেছনে যাও"` (`GLOBAL_ACTION_BACK`) and `"নিচে scroll করো"`.
   - Safety block demonstration: `"bKash এ ৫০০ টাকা পাঠাও"` or `"আমার OTP লিখে দাও"` being hard-blocked with Bangla explanation.
4. Demonstrating **Floating HUD** notification **Stop** button and **Wake Word** ongoing notification **Stop** button.
5. Demonstrating **Screen Vision** triggering the Android system `MediaProjection` consent dialog on each invocation.
