# Privacy Policy — SMFTA Voice

**Effective Date:** December 2026  
**Developer:** Saymon Hasan  
**Application:** SMFTA Voice (`com.saymon.smftavoice`)

## 1. Overview
SMFTA Voice is a personal, user-controlled Android voice assistant supporting Bangla, Banglish, and English. We do not operate any central analytics server, ad network, or third-party data broker.

## 2. Data Stored Locally on Your Device
All personal app data stays strictly inside your device's private application storage (`SharedPreferences` and app-private `filesDir`):
- **Settings & Preferences:** Selected language, persona name, AI provider URL/model names, TTS preferences.
- **API Key (BYO Key):** Your own AI provider API key is encrypted locally using **Android Keystore (`AES/GCM/NoPadding`)**. It is never transmitted to the developer, never logged, and automatically erased if you uninstall the app.
- **Chat History & Local Memory:** Stored only in app-private storage. You can view, edit, export, or permanently delete all chat history and memories at any time inside **Settings**.
- **Offline Wake Word Model:** If you opt into offline `"Hey SMFTA"` detection, the open-source Vosk small acoustic data model is downloaded once to private app storage and can be deleted at any time from **Settings**.

## 3. Audio & Microphone Usage
- **Push-to-Talk:** Microphone audio is processed via Android's system `SpeechRecognizer` only when you explicitly tap Listen, tap the Floating HUD, or trigger the offline wake word.
- **Offline Wake Word (`WakeWordService`):** Audio is processed 100% locally on-device by Vosk to detect `"Hey SMFTA"`. **No audio is sent to any cloud server prior to wake-word detection.** A persistent foreground notification with a one-tap **Stop** action is always displayed whenever the microphone service is active.

## 4. Screen Vision (`MediaProjection`)
- Screen capture only runs when you explicitly tap **Screen Vision** and approve Android's system screen-capture consent dialog for that single session.
- SMFTA Voice captures one still frame, immediately terminates `MediaProjection`, and sends that image only to the **user-configured AI provider endpoint** (`visionModel`) using the user's own API key.
- Screen capture is automatically blocked if Accessibility detects a password, OTP, PIN, or financial/payment screen.

## 5. Accessibility Service (`VoiceAccessibilityService`)
- Used strictly at the user's explicit voice/agent command to perform system navigation (`Back`, `Home`, `Recents`, `Notifications`), visible text click, non-sensitive text typing, and scrolling.
- **Hard Safety Prohibitions:** SMFTA Voice never reads or types into password, OTP, PIN, or CVV fields, never auto-sends messages, never deletes user files/messages/contacts, never performs payments/transfers, never interacts with biometrics, never publishes posts, and never places direct phone calls (only opens the dialer via `ACTION_DIAL`).

## 6. Third-Party AI Providers (BYO Key)
When you send an AI chat message, Screen Vision query, or Agent planning request, the prompt (and optional single screenshot for Vision) is sent directly from your phone to the OpenAI-compatible API endpoint you configured in **Settings** (such as Groq, Gemini, or your own custom server). Their respective privacy policies govern API processing.

## 7. Contact
For privacy questions or data deletion support, contact Saymon Hasan via the developer contact email listed on the Google Play Store listing.
