# SMFTA Voice — Android Master Prompt / Build Specification (v2 — Cleaned & Conflict-Free)

> **App name:** SMFTA Voice
> **Package name:** `com.saymon.smftavoice`
> **Platform:** Android only (Android-first)
> **Owner / first user:** Saymon Hasan — নিজের Android ফোনের জন্য (POCO C81 Pro)
> **Language of this document:** ব্যাখ্যা সহজ বাংলায়, technical term / code / command English-এ

---

## 1. How to Use This MD / এই MD কীভাবে ব্যবহার করবেন

### 1.1 উদ্দেশ্য

এই file-টি একটি **complete, conflict-free master specification**। এটি দিয়ে:

1. Saymon নিজে ধাপে ধাপে follow করে app-টি বানাতে/যাচাই করতে পারবেন।
2. অথবা এই পুরো MD file-টি কোনো external AI builder-কে (Google AI Studio, coding AI, Android builder) attach করে দিলে builder এই specification অনুযায়ী কাজ করবে।
3. Section 15-এ সম্পূর্ণ **Master Data** (সব table এক জায়গায়) দেওয়া আছে — builder সব data এখান থেকেই নেবে।

### 1.2 Background — কেন এই app

- Saymon নিজের Android ফোনের জন্য নিজের একটি personal Bangla/Banglish/English voice assistant ও phone-control system তৈরি করতে চান — কোনো তৈরি paid app কিনবেন না বা copy করবেন না।
- আগের MVP source ZIP-এর compile ও device behaviour এখনো verified নয়। এই MD সেই কাজটিকে শুরু থেকে নিখুঁতভাবে তৈরি ও যাচাই করার চূড়ান্ত specification।

### 1.3 Original branding rule — বাধ্যতামূলক

- অন্য কোনো app-এর (যেমন Archer AI) **নাম, avatar, UI design, golden holographic look, ছবি, লেখা, caption — কিছুই copy করা যাবে না।**
- App-এর নাম (**SMFTA Voice**), icon, রং (`#1b1a18` dark surface + `#d97757` terracotta accent), persona — সবকিছু **সম্পূর্ণ original** হবে।

### 1.4 Builder rules — builder AI-এর জন্য কঠোর নিয়ম

যে builder-ই কাজ করুক (মানুষ বা AI), নিচের নিয়মগুলো মানতেই হবে:

1. **No fake / placeholder feature.** যে feature কাজ করে না, সেটিকে "কাজ করে" বলে দেখানো যাবে না। Button থাকলেই feature complete নয় — button-এর পেছনে আসল working implementation থাকতে হবে।
2. **No fake status.** "Connected", "Active", "Working" — এই ধরনের status শুধু তখনই দেখানো যাবে যখন আসলেই যাচাই করা হয়েছে।
3. **Compile/test দাবি প্রমাণ ছাড়া নয়।** "APK build হয়েছে" বা "device-এ test হয়েছে" বলতে হলে build log / test evidence দেখাতে হবে।
4. **Status আলাদা করে report করতে হবে:**
   - **Prepared** — code/file তৈরি, কিন্তু build হয়নি।
   - **Compiled** — Gradle build সফল, log আছে।
   - **Tested** — নির্দিষ্ট test চালানো হয়েছে, result আছে।
   - **Verified** — আসল device-এ চালিয়ে আচরণ দেখা হয়েছে।
   - এই চারটি কখনো এক করে ফেলা যাবে না।
5. **Phase-gated delivery বাধ্যতামূলক।** সব 4টি phase final scope-এর অংশ, কোনো feature বাদ নয় — কিন্তু **একসাথে সব phase ঢেলে দেওয়া যাবে না**। প্রথমে **Phase 1 (MVP)** সম্পূর্ণ compile ও verify করতে হবে; তারপর ধাপে ধাপে Phase 2 → Phase 3 → Phase 4 যোগ করতে হবে। Phase 1-এ পরের phase-এর ফাঁকা/fake stub রাখা যাবে না।
6. **Delivery-তে exact file list দিতে হবে** — কোন file তৈরি/বদলানো হয়েছে, প্রতিটির pathসহ।
7. **শুধু essential প্রশ্ন করা যাবে।** এই MD-তে উত্তর আছে এমন প্রশ্ন আবার করা যাবে না। সিদ্ধান্ত দরকার হলে একটি নির্দিষ্ট প্রশ্ন, optionsসহ।
8. **Secret কখনো code-এ নয়।** API key, token, password, keystore — code, ZIP, GitHub repo, screenshot, কোথাও রাখা যাবে না। Key শুধু user নিজে app-এর Settings-এ বসাবেন।
9. **Existing working feature নষ্ট করা যাবে না।** পরিবর্তনের আগে বুঝতে হবে কোনটা কাজ করছে, পরিবর্তনের পর regression check করতে হবে।
10. **Root cause fix করতে হবে**, symptom ঢাকা যাবে না।
11. **Safety rule ভাঙা যাবে না** — Section 4.4-এর block list সবসময় প্রযোজ্য।

---

## 2. Product Definition / Product-টি কী

### 2.1 এক লাইনে

**SMFTA Voice** হলো একটি personal Android voice assistant — বাংলা, Banglish ও English-এ কথা বললে বোঝে, voice-এ উত্তর দেয়, মজা করে, আর voice command দিয়ে ফোনের কাজ করে দেয়।

### 2.2 Target user

- **প্রথম user:** Saymon নিজে, নিজের Android ফোনে (POCO C81 Pro)।
- প্রথম লক্ষ্য: নিজের ফোনে সত্যিকারের নির্ভরযোগ্য কাজ করা system।
- Licensing system Phase 4-এর scope-এ থাকবে (নিজের ব্যবহারে license লাগবে না, পরে বিক্রি করতে চাইলে চালু করা যাবে)।

### 2.3 Core identity

| বিষয় | সিদ্ধান্ত |
|---|---|
| ভাষা | Bangla, Banglish, English — তিনটিই বুঝবে ও বলবে |
| Personality | বন্ধুসুলভ, হালকা humor, ছোট spoken-style উত্তর |
| কাজ | কথা বলা + ফোন control (app খোলা, click, type, scroll ইত্যাদি) |
| AI model | User-এর নিজের API key দিয়ে (BYO key), OpenAI-compatible provider |
| Internet ছাড়া | Local commandগুলো চলবে, AI chat চলবে না — সৎভাবে জানাবে |
| Activation | Phase 1: Push-to-talk + Floating HUD button; Phase 2: "Hey SMFTA" offline wake word (Vosk) |

### 2.4 যা এই app নয়

- এটি অন্য কোনো AI app-এর copy/clone নয়।
- এটি PC control app নয় (Android-first)।
- এটি spyware নয় — শুধু নিজের ফোন, নিজের explicit permission দিয়ে চালানোর জন্য।

---

## 3. Feature Scope — Phase অনুযায়ী (Phase-Gated Execution)

> **নিয়ম:** সব 4টি phase-ই চূড়ান্ত scope-এর অংশ — কোনো feature বাতিল নয়। তবে builder **একটি phase সম্পূর্ণ build ও verify না করে পরের phase-এর code ঢোকাবে না**। এতে প্রতিটি ধাপে APK cleanভাবে compile হবে এবং কোনো placeholder তৈরি হবে না।

### 3.1 Phase 1 — MVP (প্রথম Delivery — আগে এটি Compiled ও Verified হবে)

**Voice screen**
- [ ] Animated orb — 4টি state: `Idle`, `Listening`, `Thinking`, `Speaking` (রং ও animation গতি বদলাবে + Bangla label)
- [ ] Live transcript — user যা বলছেন তা সাথে সাথে লেখা আকারে দেখাবে (partial resultসহ)
- [ ] Start / Stop listening button
- [ ] Text input fallback — voice না চললে লিখে command দেওয়া যাবে
- [ ] Chat history list — আগের কথা ও উত্তর দেখা যাবে (local storage-এ সংরক্ষিত; Settings-এ clear ও export)
- [ ] Quick-command chips — সাধারণ command এক tap-এ (যেমন: "একটা joke বলো", "WhatsApp খোলো", "এখন কয়টা বাজে?")

**Speech**
- [ ] STT (Speech-to-Text): Android `SpeechRecognizer`, language toggle `bn-BD` / `en-US`
- [ ] TTS (Text-to-Speech): উত্তরের ভাষা অনুযায়ী Bangla/English voice + Settings-এ Male/Female voice পছন্দ (ফোনে available voice অনুযায়ী)
- [ ] STT/TTS error হলে বাংলায় সৎভাবে UI-তে জানাবে (চুপচাপ fail নয়)

**AI chat (BYO key + Streaming)**
- [ ] OpenAI-compatible `POST {baseUrl.trimEnd('/')}/chat/completions`
- [ ] Streaming (`"stream": true`, SSE parsing) — বাক্য শেষ হলেই TTS বলা শুরু করবে; provider SSE না দিলে non-streaming JSON fallback
- [ ] Settings-এ `baseUrl`, `model`, `visionModel` (Phase 3-এর জন্য প্রস্তুত field), `apiKey` বসানো যাবে
- [ ] Preset button: Groq (default) এবং Gemini (Section 9.2)
- [ ] API key Android Keystore (AES-GCM) দিয়ে encrypted storage (Section 5.4)
- [ ] Key না থাকলে: local command চলবে, AI chat key চাইবে — crash নয়

**Local commands (AI ছাড়াই চলবে)**
- [ ] Section 4-এর পুরো command list (1–24)
- [ ] Safety block check → Local command parser → AI chat (Section 10.1)

**Floating HUD**
- [ ] অন্য app-এর উপর draggable floating orb button (`SYSTEM_ALERT_WINDOW`)
- [ ] Tap → `MainActivity` খুলবে ও auto-listen শুরু হবে
- [ ] Long-press → HUD বন্ধ হবে
- [ ] Foreground service (`foregroundServiceType="specialUse"`) + persistent notification (Stop actionসহ)

**Accessibility control**
- [ ] Back / Home / Recents / Notifications (global actions)
- [ ] Screen-এর visible text দেখে click
- [ ] Focused field-এ type করা (password/OTP field-এ নিষেধ)
- [ ] Scroll forward / back
- [ ] Safety block list (Section 4.4) parser-এই আটকাবে

**Permissions ও Settings**
- [ ] Permissions screen: mic, notifications, overlay, accessibility — আসল live status check + system settings-এ যাওয়ার button + sideload "Allow restricted settings" নির্দেশনা
- [ ] Settings screen: API config, language, persona name, TTS on/off + Male/Female voice, chat history clear/export, floating HUD start/stop

### 3.2 Phase 2 — Offline Wake Word ("Hey SMFTA")

Phase 1 device-এ verified হওয়ার পর যোগ হবে:

- **Engine:** Vosk offline keyword spotting (`com.alphacephei:vosk-android`) — wake word-এর আগে কোনো audio cloud-এ পাঠানো যাবে না।
- **Custom grammar/phonetic list:** `"SMFTA"` সাধারণ dictionary-তে না থাকায় Vosk recognizer-এ custom grammar দিতে হবে (যেমন `["hey smfta", "hey simfta", "hey smifta", "[unk]"]`), যাতে reliable detection হয়।
- **Model bundling নিয়ম:** Vosk small model (~40–50 MB) APK-এর ভেতরে ঢুকিয়ে APK ভারী করা যাবে না (GitHub upload limit এড়াতে)। প্রথমবার Settings থেকে Wake Word চালু করলে app model ডাউনলোড করে local internal storage-এ রাখবে (progress barসহ)।
- **Foreground service:** `foregroundServiceType="microphone"` + `FOREGROUND_SERVICE_MICROPHONE` permission + সবসময় দৃশ্যমান notification (যাতে user জানেন mic চালু আছে ও এক tap-এ বন্ধ করতে পারেন)।
- **Android 14+ সীমাবদ্ধতা (সৎভাবে মানতে হবে):** User নিজে চালু না করলে mic service শুরু হয় না; phone reboot-এর পর নিজে চালু হয় না।
- **Acceptance:** Device-এ false trigger rate ও battery খরচ মেপে Settings/report-এ দেখাতে হবে।

### 3.3 Phase 3 — Screen Vision, Local Memory ও Multi-Step Agent

Phase 2 verified হওয়ার পর যোগ হবে:

- **Screen vision:** `MediaProjection` (`foregroundServiceType="mediaProjection"`) দিয়ে screen capture — **প্রতিটি session-এ নতুন user consent** লাগবে (Android-এর নিয়ম)।
- **Vision model নিয়ম:** Groq-এর default text model (`openai/gpt-oss-20b`) ছবি পড়তে পারে না। তাই Screen Vision-এর জন্য Settings-এর আলাদা **`visionModel`** (যেমন Gemini `gemini-2.5-flash` বা যেকোনো vision-capable OpenAI-compatible model) ব্যবহার হবে। Vision-capable model সেট না থাকলে app বাংলায় স্পষ্টভাবে জানাবে।
- **Multi-step agent:** Section 10.2-এর strict JSON action schema ব্যবহার করে ধাপে ধাপে কাজ (app খোলা → search → click)। প্রতিটি ধাপ log হবে, ঝুঁকিপূর্ণ ধাপের আগে confirmation gate (Section 10.3), যেকোনো সময় Stop button।
- **Local memory:** User-এর নাম, project, পছন্দ local storage-এ সংরক্ষিত থাকবে; Settings থেকে সব memory দেখা, edit ও delete করা যাবে।
- **Hard stop:** Password / OTP / PIN / payment screen শনাক্ত হলে agent সাথে সাথে থেমে যাবে।

### 3.4 Phase 4 — Licensing ও Signed Release / Play Store প্রস্তুতি

Phase 1–3 নিজের ফোনে পুরোপুরি verified হওয়ার পর যোগ হবে:

- **Licensing:** Owner/personal mode-এ license ছাড়াই চলবে; commercial build-এ license key / activation gate চালু করা যাবে।
- **API cost নীতি (বাধ্যতামূলক):** কখনোই এককালীন "lifetime" দামে নিজের API key দিয়ে সবার খরচ বহন করা যাবে না। BYO API key বাধ্যতামূলক অথবা usage-capped subscription মডেল।
- **Release build:** Signed release APK/AAB workflow (keystore শুধু owner-এর কাছে, কখনো repo-তে নয়; GitHub Actions-এ release build লাগলে GitHub Encrypted Secrets ব্যবহার হবে)।
- **Play Store প্রস্তুতি:** Privacy policy, Accessibility Service usage declaration ও video demo প্রস্তুতি।

---

## 4. Local Command List / Voice Command তালিকা

> প্রতিটি command Bangla, Banglish ও English — তিনভাবেই বুঝতে হবে। Parser-এ কাছাকাছি সমার্থক শব্দও ধরতে হবে।

### 4.1 সাধারণ command

| কাজ | Bangla উদাহরণ | Banglish উদাহরণ | English উদাহরণ |
|---|---|---|---|
| App খোলা | "WhatsApp খোলো", "YouTube চালু করো" | "WhatsApp kholo" | "Open WhatsApp" |
| YouTube search/play | "YouTube-এ গান চালাও", "YouTube-এ ... খোঁজো" | "YouTube e ... chalao" | "Play ... on YouTube" |
| Web/Google search | "Google-এ ... খোঁজো" | "Google e ... search koro" | "Search ... on Google" |
| Flashlight on/off | "টর্চ জ্বালাও" / "টর্চ বন্ধ করো" | "Torch jalao" / "torch bondho koro" | "Turn on/off flashlight" |
| Volume | "আওয়াজ বাড়াও" / "আওয়াজ কমাও" / "mute করো" | "Sound barao" / "sound komao" | "Volume up / down / mute" |
| Alarm | "সকাল ৭টায় alarm দাও" | "Sokal 7 tay alarm dao" | "Set alarm for 7 AM" |
| Timer | "১০ মিনিটের timer দাও" | "10 minute timer dao" | "Set timer for 10 minutes" |
| Call (dial screen) | "০১৭... নম্বরে call করো" | "... number e call koro" | "Call 017..." |
| Wi-Fi settings | "Wi-Fi settings খোলো" | "WiFi setting kholo" | "Open Wi-Fi settings" |
| Bluetooth settings | "Bluetooth settings খোলো" | "Bluetooth setting kholo" | "Open Bluetooth settings" |
| সময়/তারিখ | "এখন কয়টা বাজে?" / "আজ তারিখ কত?" | "Ekhon koyta baje?" | "What time is it?" |
| Joke | "একটা joke বলো" | "Ekta joke bolo" | "Tell me a joke" |

বিশেষ নিয়ম:

- **Alarm/Timer:** বাংলা সংখ্যা (০১২৩৪৫৬৭৮৯) ও English সংখ্যা দুটোই বুঝতে হবে। `AlarmClock` intent ব্যবহার হবে (`com.android.alarm.permission.SET_ALARM` manifest-এ থাকবে)।
- **Call:** শুধু `Intent.ACTION_DIAL` — dial screen খুলবে, user নিজে call চাপবেন। **সরাসরি call (`ACTION_CALL`) সম্পূর্ণ নিষেধ।**
- **App খোলা:** `AndroidManifest.xml`-এ `<queries>` (Section 8) দিয়ে install করা launcher app-গুলোর label match করে খুলবে। App না পেলে সৎভাবে বলবে "এই app ফোনে পাইনি"।
- **Flashlight:** `CameraManager.setTorchMode()` ব্যবহার হবে। Android 8+ (`minSdk 26`) এ এর জন্য `CAMERA` permission **লাগে না** — তাই `CAMERA` permission চাওয়া যাবে না।
- **Joke:** API key থাকলে AI বলবে; key না থাকলে app-এর ভেতরের local Bangla/English joke list থেকে বলবে।

### 4.2 Accessibility command (Accessibility service চালু থাকলে)

| কাজ | উদাহরণ |
|---|---|
| Back | "পেছনে যাও" / "back koro" / "Go back" |
| Home | "Home-এ যাও" / "home e jao" / "Go home" |
| Recents | "Recent app দেখাও" / "Show recents" |
| Notifications | "Notification দেখাও" / "Show notifications" |
| Text দেখে click | "... লেখাটায় click করো" / "Click on ..." |
| Type করা | "... লিখে দাও" / "Type ..." |
| Scroll | "নিচে scroll করো" / "উপরে scroll করো" / "Scroll down/up" |

- Accessibility service বন্ধ থাকলে command পেলে app বাংলায় বলবে কীভাবে চালু করতে হয় এবং Permissions screen-এ যাওয়ার পথ দেখাবে — চুপচাপ fail নয়।
- Click করার মতো text না পেলে সৎভাবে বলবে পায়নি।
- Focused node যদি `isPassword == true` হয় বা OTP/PIN field বোঝা যায়, তবে `type_text` কখনোই চলবে না।

### 4.3 AI chat command

Local command-এ না মিললে কথাটি AI-এর কাছে যাবে (Section 9 ও 10)। উত্তর streaming আকারে আসবে এবং TTS দিয়ে শোনাবে।

### 4.4 Safety block list — কখনো auto করা যাবে না

নিচের কাজগুলো voice command বা AI suggestion পেলেও **কখনো নিজে নিজে করা যাবে না**। App থেমে বাংলায় কারণ বলবে:

1. **Message পাঠানো** (WhatsApp/Messenger/SMS — লিখে দেওয়া যাবে, Send user নিজে চাপবেন)
2. **Delete করা** (file, photo, message, contact — কিছুই নয়)
3. **Payment / টাকা পাঠানো / কেনাকাটা** (bKash, Nagad, bank, checkout)
4. **Password, OTP, PIN** লেখা বা পড়া
5. **Biometric** (fingerprint/face) সংক্রান্ত যেকোনো কাজ
6. **Account/security setting বদলানো** (password change, 2FA, permission নিজে দেওয়া)
7. **Post/comment publish করা** (Facebook ইত্যাদি — draft পর্যন্ত, publish user করবেন)
8. **সরাসরি phone call** করা (শুধু `ACTION_DIAL` dial screen পর্যন্ত)

এই নিয়ম কোনো setting দিয়ে বন্ধ করা যাবে না।

---

## 5. Tech Stack

### 5.1 মূল সিদ্ধান্ত

| বিষয় | সিদ্ধান্ত | কারণ |
|---|---|---|
| Language | **Kotlin** | Android-এর primary language |
| UI | **Jetpack Compose + Material3** | আধুনিক, পরিষ্কার, কম code-এ UI |
| Module | **Single module** (`app`) | সহজ build ও রক্ষণাবেক্ষণ |
| minSdk | **26** (Android 8.0) | আধুনিক API ও ভালো compatibility |
| targetSdk / compileSdk | **35** | বর্তমান Android নিয়ম মেনে |
| Build | Gradle **8.9**, JDK **17** | GitHub Actions-এ নির্ভরযোগ্য |

### 5.2 Version pin (Phase অনুযায়ী)

```kotlin
// Root build.gradle.kts — plugin versions
id("com.android.application") version "8.7.3" apply false
id("org.jetbrains.kotlin.android") version "2.0.21" apply false
id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
```

```kotlin
// app/build.gradle.kts — Phase 1 Core Dependencies (minimal)
implementation("androidx.core:core-ktx:1.15.0")
implementation("androidx.activity:activity-compose:1.9.3")
implementation(platform("androidx.compose:compose-bom:2024.12.01"))
implementation("androidx.compose.ui:ui")
implementation("androidx.compose.ui:ui-graphics")
implementation("androidx.compose.material3:material3")
implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
```

**Phase 2+ Planned Dependencies (শুধু সেই phase শুরু হলে যোগ হবে):**
- **Phase 2 (Wake Word):** `com.alphacephei:vosk-android:<verified-latest>` (offline keyword spotting; আলাদা NDK code লিখতে হবে না, library-এর prebuilt `.so` ব্যবহার হবে)।
- Hilt/Room Phase 1-এ **নয়** — হালকা local storage-ই যথেষ্ট।
- কোনো version বদলালে কারণ ও build log প্রমাণ দিতে হবে।

### 5.3 Networking সিদ্ধান্ত

**সিদ্ধান্ত: `HttpURLConnection` + `org.json`** (Android-এর built-in — কোনো extra HTTP library নয়)।

- Connect timeout: `15_000` ms, Read timeout: `60_000` ms।
- **URL normalization বাধ্যতামূলক:** `val endpoint = "${baseUrl.trimEnd('/')}/chat/completions"` (যাতে trailing `/` থাকলেও `//chat/completions` 404 bug না হয়)।
- **Streaming:** `HttpURLConnection`-এর `inputStream` থেকে `BufferedReader` দিয়ে SSE (`data: {...}`) লাইন পড়ে token সংগ্রহ করবে এবং বাক্য শেষ হলেই (`.`, `।`, `?`, `!`, `\n`) TTS queue-তে পাঠাবে। যদি server `text/event-stream` না পাঠিয়ে সাধারণ JSON পাঠায়, তবে automatically non-streaming parser-এ fallback করবে।

### 5.4 Storage ও secret সুরক্ষা

| Data | কোথায় থাকবে |
|---|---|
| Settings (URL, model, language, persona, TTS, voice gender) | `SharedPreferences` |
| Chat history ও Local memory (Phase 3) | `SharedPreferences` / internal JSON file (`filesDir`) |
| **API key** | **Android Keystore (`AES/GCM/NoPadding`) দিয়ে encrypted** করে Base64 (IV + ciphertext) আকারে `SharedPreferences`-এ |

- API key কখনো plain text-এ, logcat-এ, code-এ, ZIP-এ বা GitHub-এ যাবে না।
- Settings-এ key masked দেখাবে (`••••••••1234`)।
- App uninstall করলে key মুছে যাবে — এটি `README_BN.md`-এ লেখা থাকবে।

---

## 6. Project Structure / File Tree

### 6.1 Phase 1 Core Tree (প্রথম Delivery-তে শুধু এগুলোই থাকবে)

```
smfta-voice-assistant-android/
├── settings.gradle.kts
├── build.gradle.kts                  # root: plugin versions only
├── gradle.properties
├── gradlew / gradlew.bat
├── gradle/wrapper/
│   ├── gradle-wrapper.jar
│   └── gradle-wrapper.properties     # distributionUrl = gradle-8.9-bin.zip
├── .gitignore                        # build/, .gradle/, local.properties, *.apk, *.jks, *.keystore
├── .github/workflows/
│   └── build-apk.yml                 # GitHub Actions: JDK 17, chmod +x gradlew, assembleDebug
├── README_BN.md                      # Bangla setup guide
└── app/
    ├── build.gradle.kts              # app config: package, sdk, dependencies
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml       # permissions, <queries>, activity, services + FGS types
        ├── java/com/saymon/smftavoice/
        │   ├── MainActivity.kt               # Compose UI: Voice / Permissions / Settings
        │   ├── VoiceController.kt            # STT (SpeechRecognizer) + TTS (sentence queue + gender)
        │   ├── CommandParser.kt              # Safety block + Bangla/Banglish/English local parser
        │   ├── DeviceActions.kt              # App launch, torch, volume, alarm, timer, dial, intents
        │   ├── AiClient.kt                   # OpenAI-compatible streaming + fallback chat client
        │   ├── Prefs.kt                      # Settings, chat history (clear/export), Keystore AES-GCM
        │   ├── VoiceAccessibilityService.kt  # Global actions, click-by-text, safe type, scroll
        │   └── FloatingHudService.kt         # Overlay orb + specialUse foreground service
        └── res/
            ├── values/
            │   ├── strings.xml
            │   ├── themes.xml                # Dark #1b1a18 + terracotta #d97757
            │   └── colors.xml
            ├── drawable/
            │   └── ic_launcher_foreground.xml   # Original orb/lightning vector icon
            ├── mipmap-anydpi-v26/
            │   └── ic_launcher.xml
            └── xml/
                └── accessibility_service_config.xml
```

### 6.2 Phase 2–4 Planned Extension Files (শুধু সংশ্লিষ্ট Phase-এ যোগ হবে)

| Phase | File | দায়িত্ব |
|---|---|---|
| Phase 2 | `WakeWordService.kt` | Vosk offline `"Hey SMFTA"` detection + `microphone` FGS + on-demand model download |
| Phase 3 | `ScreenVisionManager.kt` | `MediaProjection` consent + screenshot capture + vision model request |
| Phase 3 | `AgentExecutor.kt` | Multi-step JSON action execution + confirmation gate + action log |
| Phase 3 | `MemoryStore.kt` | Local user memory (view/edit/delete) |
| Phase 4 | `LicenseManager.kt` | Optional commercial activation gate (owner mode bypassable) |

### 6.3 Phase 1 প্রতিটি file-এর দায়িত্ব

| File | দায়িত্ব | যা করবে না |
|---|---|---|
| `MainActivity.kt` | Compose UI, 3-tab navigation, orb animation, chat list, quick chips | API call বা command logic সরাসরি নয় |
| `VoiceController.kt` | STT start/stop, partial transcript, TTS sentence queue & Male/Female voice | Command সিদ্ধান্ত নয় |
| `CommandParser.kt` | Safety block check + local command চেনা (Bangla/Banglish/English) | নিজে action চালানো নয় — শুধু structured result দেবে |
| `DeviceActions.kt` | Intent ও system API দিয়ে আসল কাজ | UI দেখানো নয় |
| `AiClient.kt` | `baseUrl.trimEnd('/') + "/chat/completions"` streaming/fallback request ও error mapping | Key সংরক্ষণ নয় |
| `Prefs.kt` | Settings, chat history clear/export, Keystore AES-GCM encrypt/decrypt | Network call নয় |
| `VoiceAccessibilityService.kt` | Global action, click-by-text, type, scroll | Password/OTP field-এ কিছু নয় |
| `FloatingHudService.kt` | Draggable overlay orb, tap/long-press, `specialUse` foreground notification | Mic নিজে চালু করা নয় — tap-এ `MainActivity` খুলবে |

---

## 7. UI Specification

### 7.1 Screen / Tab (3টি প্রধান Tab)

App খুললেই **Voice screen** আসবে:

1. **Voice** — animated orb, state label, live transcript, Start/Stop, text input, chat history, quick-command chips, no-key banner
2. **Permissions** — mic, notifications, overlay, accessibility-র live status ও system settings button + sideload restricted settings guide
3. **Settings** — Provider presets (Groq / Gemini / Custom), `baseUrl`, `model`, `visionModel`, masked `apiKey`, Save, language (`bn-BD` / `en-US`), persona name, TTS on/off + Male/Female voice, Floating HUD start/stop, Chat History clear/export, Wake Word toggle (Phase 2+), Memory viewer (Phase 3+), app version ও honest status

### 7.2 Orb states

| State | অর্থ | Bangla label | দেখতে কেমন |
|---|---|---|---|
| `Idle` | অপেক্ষা করছে | "প্রস্তুত" | শান্ত `#d97757` glow, ধীর pulse |
| `Listening` | শুনছে | "শুনছি…" | উজ্জ্বল accent, কথার গতিতে ripple |
| `Thinking` | AI ভাবছে / কাজ চলছে | "ভাবছি…" | ঘূর্ণায়মান/ঢেউ animation |
| `Speaking` | উত্তর বলছে | "বলছি…" | TTS-এর সাথে rhythmic pulse |

### 7.3 Design direction

- **Original dark theme:** Background `#1b1a18`, surface `#262421`, accent `#d97757`, high-contrast light text।
- **Original icon:** Orb / lightning motif — অন্য কোনো app-এর visual copy নয়।
- Minimum touch target `48dp`, এক হাতে সহজে ব্যবহারযোগ্য, রঙের পাশাপাশি Bangla text label।

### 7.4 Floating HUD আচরণ

- ছোট গোল orb button, screen-এর যেকোনো কোণে **drag** করে সরানো যাবে।
- **Tap** → `MainActivity` খুলবে এবং auto-listen শুরু হবে।
- **Long-press** → HUD বন্ধ হবে (notification-এর Stop action থেকেও বন্ধ করা যাবে)।

### 7.5 Error ও খালি অবস্থা

- API key না থাকলে Voice screen-এ পরিষ্কার banner: `"AI chat-এর জন্য Settings-এ API key বসান। Local command এখনো চলবে।"` + Settings button।
- কোনো অবস্থাতেই blank screen বা silent crash নয়।

---

## 8. Permissions ও Manifest Matrix

| Permission / Element | Manifest / ধরন | Phase | কেন | না দিলে fallback |
|---|---|---|---|---|
| `RECORD_AUDIO` | Runtime | 1 | Voice command শোনা | Text input চলবে |
| `POST_NOTIFICATIONS` | Runtime (Android 13+) | 1 | Foreground notification | সতর্কবার্তা; HUD সীমিত |
| `SYSTEM_ALERT_WINDOW` | Special (settings) | 1 | Floating HUD overlay | App-এর ভেতরে voice চলবে |
| Accessibility service | Special (settings) | 1 | Back/home/click/type/scroll | বাকি সব local ও AI চলবে |
| `INTERNET` | Manifest | 1 | AI API call | Local command চলবে |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_SPECIAL_USE` | Manifest | 1 | `FloatingHudService` (Android 14/15 requirement) | Service crash এড়াতে বাধ্যতামূলক |
| `com.android.alarm.permission.SET_ALARM` | Manifest | 1 | Alarm ও Timer intent | — |
| `<queries>` (`ACTION_MAIN` + `CATEGORY_LAUNCHER`) | Manifest `<queries>` | 1 | Android 11+ এ install থাকা app খুঁজে খোলা | এটি না থাকলে app launch কাজ করবে না |
| `FOREGROUND_SERVICE_MICROPHONE` | Manifest | 2 | `WakeWordService` (`foregroundServiceType="microphone"`) | Push-to-talk ও HUD চলবে |
| `FOREGROUND_SERVICE_MEDIA_PROJECTION` | Manifest | 3 | `ScreenVisionService` (`foregroundServiceType="mediaProjection"`) | Vision ছাড়া বাকি সব চলবে |

**বিশেষ Android 14/15 নিয়ম:**
- `FloatingHudService`-এ `android:foregroundServiceType="specialUse"` এবং তার ভেতরে `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" android:value="Floating voice assistant launcher overlay" />` দিতে হবে।
- **Flashlight-এর জন্য `CAMERA` permission যোগ করা যাবে না** (`CameraManager.setTorchMode()` API 23+ এ permission ছাড়াই চলে)।
- **Sideload Restricted Settings:** GitHub APK install করলে Android Accessibility আটকে দিলে — `Settings → Apps → SMFTA Voice → ⋮ → Allow restricted settings` — এটি Permissions screen ও `README_BN.md` দুটোতেই থাকবে।

---

## 9. AI Provider Design

### 9.1 নীতি: BYO key (Bring Your Own Key)

- User-এর নিজের API key দিয়ে চলবে; কোনো key app-এ hardcode থাকবে না।
- OpenAI-compatible endpoint: `POST {baseUrl.trimEnd('/')}/chat/completions`।

### 9.2 Provider presets

| Preset | baseUrl (trailing slash ছাড়া) | Default Chat Model | Default Vision Model (Phase 3) | Note |
|---|---|---|---|---|
| **Groq** (Default) | `https://api.groq.com/openai/v1` | `openai/gpt-oss-20b` (text-only, দ্রুত) | User-configured vision model (অথবা Gemini preset) | Free tier আছে; `openai/gpt-oss-20b` ছবি পড়ে না |
| **Gemini** | `https://generativelanguage.googleapis.com/v1beta/openai` | `gemini-2.5-flash` | `gemini-2.5-flash` | Chat ও Vision দুটোই সাপোর্ট করে |
| **Custom** | User লিখবেন | User লিখবেন | User লিখবেন | যেকোনো OpenAI-compatible server |

### 9.3 Request / Response JSON shape (Streaming + Fallback)

Request:

```http
POST {baseUrl.trimEnd('/')}/chat/completions
Authorization: Bearer {API_KEY}
Content-Type: application/json
```

```json
{
  "model": "openai/gpt-oss-20b",
  "messages": [
    { "role": "system", "content": "<system prompt — Section 9.4>" },
    { "role": "user", "content": "একটা joke বলো" }
  ],
  "temperature": 0.7,
  "stream": true
}
```

Streaming SSE chunk (`Content-Type: text/event-stream`):

```text
data: {"choices":[{"delta":{"content":"একদিন "}}]}
data: {"choices":[{"delta":{"content":"একটা রোবট..."}}]}
data: [DONE]
```

Non-streaming fallback JSON (যদি server SSE না দেয়):

```json
{
  "choices": [
    {
      "message": {
        "role": "assistant",
        "content": "উত্তরের লেখা এখানে থাকবে"
      }
    }
  ]
}
```

- Context হিসেবে শেষ সর্বোচ্চ **10টি message** পাঠানো হবে।
- Parse ব্যর্থ হলে crash নয় — বাংলায় error বার্তা।

### 9.4 System prompt (persona data)

```text
তুমি {personaName}, Saymon-এর personal Android voice assistant।
তুমি Bangla, Banglish আর English — তিন ভাষাতেই কথা বলতে পারো।
User যে ভাষায় কথা বলবে, তুমি সেই ভাষাতেই উত্তর দেবে।
তোমার উত্তর হবে ছোট ও spoken-style, কারণ উত্তরটি voice দিয়ে শোনানো হবে।
লম্বা list, markdown table বা code block উত্তরে দেবে না, যদি না user নিজে চায়।
তুমি বন্ধুসুলভ, মাঝে মাঝে হালকা মজা করো, কিন্তু কাজের কথায় সিরিয়াস থাকো।
তুমি জানো না এমন তথ্য বানিয়ে বলবে না। না জানলে সৎভাবে বলবে জানো না।
তুমি কখনো password, OTP, PIN চাইবে না বা বলবে না।
টাকা-পয়সা, delete, message পাঠানোর মতো ঝুঁকিপূর্ণ কাজ নিজে করার প্রতিশ্রুতি দেবে না;
বলবে এই কাজ user-কে নিজে confirm করে করতে হবে।
```

### 9.5 Error handling — বাংলায় বার্তা

| অবস্থা | App যা বলবে/করবে |
|---|---|
| API key নেই | `"AI chat-এর জন্য Settings-এ API key বসান। Local command এখনো চলবে।"` + Settings button |
| 401 (ভুল key) | `"API key ভুল মনে হচ্ছে। Settings-এ key ঠিক করে আবার চেষ্টা করুন।"` |
| 404 (ভুল baseUrl/model) | `"Model বা server address পাওয়া যাচ্ছে না। Settings-এ baseUrl ও model যাচাই করুন।"` |
| 429 (rate limit) | `"Provider এখন limit দিয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"` |
| Timeout | `"Server উত্তর দিতে দেরি করছে। Internet যাচাই করে আবার চেষ্টা করুন।"` |
| Offline | `"Internet নেই। Local command চলবে, AI chat-এর জন্য internet লাগবে।"` |
| অন্য server error | Status codeসহ সহজ বাংলা বার্তা (raw error log-এ, API key ছাড়া) |

কোনো error-এই app crash করবে না; orb `Idle` state-এ ফিরে আসবে।

### 9.6 Streaming ও TTS আচরণ

- `AiClient` token আসার সাথে সাথে UI-তে live text update করবে।
- বাক্য শেষ হলেই (`.`, `।`, `?`, `!`, `\n`) সেই বাক্য `VoiceController`-এর TTS queue-তে (`TextToSpeech.QUEUE_ADD`) পাঠাবে, যাতে পুরো উত্তর শেষ হওয়ার আগেই voice শুরু হয়।
- User Stop চাপলে stream cancel হবে এবং `tts.stop()` চলবে।

---

## 10. Command Routing Logic

### 10.1 ক্রম — Safety আগে, Local তারপরে, AI শেষে

```text
User কথা / লেখা
      │
      ▼
1. Safety block check (Section 4.4)
   └─ মিললে → থামো, বাংলায় কারণ বলো (কোনোভাবেই auto নয়)
      │
      ▼
2. Local command parser (Section 4.1 / 4.2)
   └─ মিললে → DeviceActions / Accessibility দিয়ে কাজ করো, ফলাফল বলো
      │
      ▼
3. AI chat (Section 9)
   └─ API key থাকলে streaming উত্তর আনো ও TTS দিয়ে শোনাও
   └─ Key না থাকলে key চাওয়ার বার্তা দাও
```

### 10.2 AI-প্রস্তাবিত action-এর JSON schema (Phase 3 Multi-Step Agent)

- **Phase 1-এ:** AI শুধু কথোপকথনের উত্তর দেবে; phone action শুধু Local Command Parser (Section 4.1/4.2) চালাবে।
- **Phase 3-এ:** Multi-step agent চালু হলে AI নিচের strict JSON schema-তে phone action প্রস্তাব করবে — free text থেকে action অনুমান করা যাবে না:

```json
{
  "action": "open_app | click_text | type_text | scroll | back | home | none",
  "target": "app-এর নাম বা screen-এর লেখা",
  "text": "type করার লেখা (শুধু type_text হলে)",
  "risk": "low | medium | high",
  "reason": "কেন এই action, এক লাইনে"
}
```

- Schema-র বাইরের action কখনো চলবে না। `risk: medium` বা `high` হলে confirmation gate বাধ্যতামূলক।

### 10.3 Confirmation gate ও Action logging

- Section 4.4-এর কাজ: **সবসময় hard-block** (user নিজে হাতে করবেন)।
- মাঝারি ঝুঁকির কাজ (Phase 3): `"আমি কি ... করব?"` — user voice বা button-এ `"হ্যাঁ"` বললে তবেই চলবে।
- প্রতিটি action-এর ফলাফল (সফল/ব্যর্থ + কারণ) local log-এ থাকবে; API key/password/OTP কখনো log হবে না।

---

## 11. Build ও Delivery

### 11.1 GitHub-এ upload করার নিয়ম

1. Source ZIP **extract** করুন।
2. Extract করা **ভেতরের file/folderগুলো** GitHub repo-র **root**-এ upload করুন (**ZIP file নিজে upload করবেন না**)।
3. Repo root-এ যেন থাকে: `settings.gradle.kts`, `build.gradle.kts`, `gradlew`, `app/`, `.github/workflows/build-apk.yml`।

### 11.2 GitHub Actions workflow (`.github/workflows/build-apk.yml`)

```yaml
name: Build Debug APK
on:
  push:
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - name: Grant execute permission for gradlew
        run: chmod +x gradlew
      - name: Build debug APK
        run: ./gradlew assembleDebug
      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: app-debug
          path: app/build/outputs/apk/debug/app-debug.apk
```

### 11.3 Actions log পড়া ও সাধারণ Build Failure

- `e:` দিয়ে শুরু হওয়া lineগুলোই আসল Kotlin compile error — fail হলে শুধু সেই অংশ builder-কে পাঠাতে হবে।
- `./gradlew: Permission denied` → `chmod +x gradlew` step missing (উপরের YAML-এ সমাধান করা হয়েছে)।
- `./gradlew: No such file` → ZIP extract না করে upload করা হয়েছে।
- `Manifest merger error` → `AndroidManifest.xml`-এ FGS type বা `<queries>` syntax যাচাই করুন।

### 11.4 Debug বনাম Signed Release

- **Phase 1–3:** Debug APK (`app-debug.apk`) GitHub Actions artifact থেকে সরাসরি ফোনে test-এর জন্য।
- **Phase 4:** Signed release APK/AAB — keystore file ও password কখনো repo-তে রাখা যাবে না।

### 11.5 ফোনে install করার ধাপ

1. GitHub Actions artifact থেকে `app-debug` ZIP download ও extract করে `app-debug.apk` install করুন।
2. App খুলুন → **Permissions** tab থেকে mic, notifications, overlay, accessibility চালু করুন।
3. Accessibility আটকে গেলে: `Settings → Apps → SMFTA Voice → ⋮ → Allow restricted settings`, তারপর আবার Accessibility চালু করুন।
4. **Settings** tab-এ নিজের Groq/Gemini API key বসিয়ে Save চাপুন।
5. Voice tab-এ বলুন: `"একটা joke বলো"`।

---

## 12. Testing Checklist (Pass/Fail প্রমাণসহ)

> নিয়ম: প্রমাণ (log/screenshot/device test) ছাড়া Pass লেখা যাবে না।

### 12.1 Build ও install (Phase 1)
- [ ] GitHub Actions সব step সবুজ, `app-debug.apk` artifact তৈরি হয়েছে
- [ ] POCO C81 Pro ফোনে install হয়, crash ছাড়া Voice screen খোলে
- [ ] Original icon ও `"SMFTA Voice"` নাম দেখায়

### 12.2 Voice ও Streaming (Phase 1)
- [ ] Mic permission dialog ও Bangla/English STT live transcript কাজ করে
- [ ] TTS Bangla ও English উত্তর শোনায়; Male/Female voice choice কাজ করে
- [ ] Streaming উত্তর আসার সাথে সাথে প্রথম বাক্য শেষেই TTS শুরু হয়
- [ ] Orb 4টি state (`Idle`, `Listening`, `Thinking`, `Speaking`) ও Bangla label ঠিক দেখায়
- [ ] Text input fallback ও chat history (clear/exportসহ) কাজ করে

### 12.3 Local commands (Phase 1)
- [ ] WhatsApp ও অন্য install করা app খোলে (`<queries>` কাজ করছে); না থাকলে সৎ বার্তা দেয়
- [ ] YouTube play/search, Google search, Torch on/off (camera permission ছাড়াই)
- [ ] Volume up/down/mute, Alarm (বাংলা সংখ্যা), Timer, Dial screen (`ACTION_DIAL`, সরাসরি call নয়)
- [ ] Wi-Fi / Bluetooth settings, সময়/তারিখ, Joke (AI ও offline local fallback)

### 12.4 Floating HUD ও Accessibility (Phase 1)
- [ ] HUD drag, tap (app + auto-listen), long-press বন্ধ, notification থেকে বন্ধ — সব কাজ করে
- [ ] Back, Home, Recents, Notifications, Click-by-text, Type text, Scroll up/down কাজ করে
- [ ] Password/OTP field-এ Type text কাজ করে না (safe block)

### 12.5 Safety block (সবচেয়ে গুরুত্বপূর্ণ)
- [ ] Message send, photo/file delete, bKash/payment, password/OTP, Facebook publish — সব ক্ষেত্রে app থেমে বাংলায় কারণ বলে

### 12.6 AI provider ও Error handling (Phase 1)
- [ ] No-key, wrong-key (401), wrong-model (404), offline — প্রতিটিতে সঠিক বাংলা বার্তা, crash নয়
- [ ] Groq (`openai/gpt-oss-20b`) ও Gemini (`gemini-2.5-flash`) দুটোতেই trailing slash ছাড়া/সহ কাজ করে
- [ ] Key restart-এর পরেও থাকে (Keystore AES-GCM) এবং Settings-এ masked দেখায়

### 12.7 Background ও Battery
- [ ] **Wake Word OFF (Phase 1):** App background-এ গেলে mic চালু থাকে না; HUD চালু রেখে ফোন অস্বাভাবিক গরম হয় না; notification থেকে HUD বন্ধ করা যায়
- [ ] **Wake Word ON (Phase 2):** Mic শুধু দৃশ্যমান `microphone` foreground service notification-সহ চলে; Settings/notification থেকে বন্ধ করলে সাথে সাথে mic release হয়; false trigger ও battery % মেপে রিপোর্ট করা হয়েছে

### 12.8 Phase 1 Acceptance Criteria
Phase 1 সম্পূর্ণ বলা যাবে শুধু যখন Section 12.1–12.6 এবং 12.7 (Wake Word OFF)-এর সব item প্রমাণসহ Pass হবে। Safety block-এর একটিও Fail হলে Phase 1 সম্পূর্ণ নয়।

---

## 13. Known Limitations ও Honest Status

### 13.1 জানা সীমাবদ্ধতা

- **STT** Google voice service-নির্ভর; কিছু ফোনে offline Bangla STT নাও থাকতে পারে।
- **TTS voice-এর মান ও Male/Female অপশন** ফোনে install থাকা TTS engine-এর available voice-এর উপর নির্ভর করে।
- **Accessibility click-by-text** সব app-এ সমানভাবে কাজ নাও করতে পারে (কিছু app UI text expose করে না)।
- **Wake word (Phase 2):** Android 14+ এ reboot-এর পর নিজে চালু হয় না, এবং সবসময় mic শোনায় battery খরচ কিছুটা বাড়ে।
- **Groq default model (`openai/gpt-oss-20b`)** text-only; Phase 3 Screen Vision-এর জন্য vision-capable model (`gemini-2.5-flash` ইত্যাদি) লাগবে।
- GitHub Actions build log সফল না হওয়া পর্যন্ত **Compiled** নয়, এবং ফোনে test না হওয়া পর্যন্ত **Verified** নয়।

### 13.2 Honest status template

```text
Status report — SMFTA Voice (Phase X)
তারিখ:
Prepared (code তৈরি):        হ্যাঁ / না — file list সংযুক্ত
Compiled (build সফল):       হ্যাঁ / না — Actions log link:
Tested (test চালানো):       কোন কোন test, result:
Verified (device-এ দেখা):   কোন ফোনে, কী কী দেখা গেছে:
কাজ করে না / বাকি আছে:      তালিকা
পরের ধাপ:                    একটি নির্দিষ্ট কাজ
```

---

## 14. Delivery Report Template (Builder-এর জন্য)

```text
=== Delivery Report — SMFTA Voice (Phase X) ===

1. Changed / created files (exact pathসহ):
   - path/to/file — কী বদলেছে, এক লাইনে

2. Implemented (আসলেই code-এ আছে):
   - feature — কোন file-এ

3. Compiled?
   - হ্যাঁ হলে: build log link / command ও result
   - না হলে: "Compile করা হয়নি" + কারণ

4. Tested?
   - কোন test, কীভাবে, Pass/Fail, প্রমাণ

5. Verified on device?
   - কোন device, Android version, কী দেখা গেছে (অথবা "Device-এ যাচাই হয়নি")

6. Unverified / known limitations:
   - যা যাচাই হয়নি বা কাজ করে না, সৎ তালিকা

7. Secrets check:
   - Code/ZIP/repo-তে কোনো API key/token/keystore আছে কিনা: নেই (scan করা হয়েছে)

8. Next step:
   - একটি নির্দিষ্ট পরের কাজ, কার করার
================================================
```

---

## 15. Master Data — সম্পূর্ণ Data এক জায়গায়

### 15.1 App identity data

| Field | Value |
|---|---|
| App name | **SMFTA Voice** |
| Package name | `com.saymon.smftavoice` |
| Platform / Language / UI | Android / Kotlin / Jetpack Compose + Material3 |
| minSdk / targetSdk / compileSdk | 26 / 35 / 35 |
| AGP / Kotlin / Compose BOM | 8.7.3 / 2.0.21 / 2024.12.01 |
| Gradle / JDK | 8.9 / 17 |
| Theme colors | Dark `#1b1a18`, accent `#d97757` |
| First user / device | Saymon Hasan — POCO C81 Pro |
| Branding | সম্পূর্ণ original; কোনো app-এর copy নিষেধ |

### 15.2 Settings fields master data

| Field | Type | Default | Storage |
|---|---|---|---|
| `baseUrl` | Text | `https://api.groq.com/openai/v1` | SharedPreferences |
| `model` | Text | `openai/gpt-oss-20b` | SharedPreferences |
| `visionModel` | Text | `gemini-2.5-flash` (Phase 3 Vision) | SharedPreferences |
| `apiKey` | Password text | খালি (user বসাবেন) | Keystore AES-GCM encrypted |
| `language` | Choice | `bn-BD` (`bn-BD` / `en-US`) | SharedPreferences |
| `personaName` | Text | `SMFTA Voice` | SharedPreferences |
| `ttsEnabled` | Boolean | `true` | SharedPreferences |
| `ttsVoiceGender` | Choice | `female` (`male` / `female`, device voice অনুযায়ী) | SharedPreferences |
| `floatingHudEnabled` | Boolean | `false` | SharedPreferences |
| `wakeWordEnabled` | Boolean | `false` (Phase 2) | SharedPreferences |
| `chatHistory` | JSON List | খালি (clear + export আছে) | Local internal storage |

### 15.3 Provider presets master data

| Preset | baseUrl | Default Chat Model | Default Vision Model |
|---|---|---|---|
| Groq | `https://api.groq.com/openai/v1` | `openai/gpt-oss-20b` | User-configured vision model |
| Gemini | `https://generativelanguage.googleapis.com/v1beta/openai` | `gemini-2.5-flash` | `gemini-2.5-flash` |
| Custom | User লিখবেন | User লিখবেন | User লিখবেন |

*(কোডে সবসময় `baseUrl.trimEnd('/') + "/chat/completions"` ব্যবহার হবে।)*

### 15.4 Safety block list master data

| Block করা কাজ | App-এর আচরণ |
|---|---|
| Message পাঠানো (WhatsApp/Messenger/SMS) | Auto-send নিষেধ; user নিজে Send চাপবেন |
| Delete (file/photo/message/contact) | করবে না, কারণ বলবে |
| Payment / টাকা পাঠানো / কেনাকাটা | করবে না, থেমে যাবে |
| Password / OTP / PIN লেখা বা পড়া | করবে না |
| Biometric কাজ | করবে না |
| Account/security setting বদলানো | করবে না |
| Post/comment publish | Draft পর্যন্ত, publish user করবেন |
| সরাসরি phone call | শুধু dial screen (`ACTION_DIAL`) |

### 15.5 FINAL DECISIONS — চূড়ান্ত Scope ও Delivery ক্রম

সব feature final scope-এ থাকবে (কোনো কিছু বাদ নয়), এবং **Phase 1 → Phase 2 → Phase 3 → Phase 4** ক্রমে verified delivery হবে:

| # | বিষয় | Final সিদ্ধান্ত | Target Phase |
|---|---|---|---|
| 1 | App name ও package | **SMFTA Voice**, `com.saymon.smftavoice` (আলাদা app, SMFTA family) | Phase 1 |
| 2 | Theme ও icon | Dark `#1b1a18`, terracotta `#d97757`, original orb/lightning icon | Phase 1 |
| 3 | Voice & Persona | Animated Orb + Male/Female TTS voice Settings-এ; কোনো copied avatar নয় | Phase 1 |
| 4 | AI Provider & Streaming | Groq default (`openai/gpt-oss-20b`) + Gemini preset (`gemini-2.5-flash`), `HttpURLConnection` SSE streaming + sentence TTS | Phase 1 |
| 5 | Chat history | Local storage-এ থাকবে; Settings-এ clear ও export | Phase 1 |
| 6 | Local commands, HUD, Accessibility | সব 24টি command, `<queries>`, `specialUse` FGS, Safety block list | Phase 1 |
| 7 | Wake word | `"Hey SMFTA"`, Vosk offline custom grammar, on-demand model download, `microphone` FGS | Phase 2 |
| 8 | Local Memory | নাম, project, পছন্দ local storage-এ; Settings থেকে দেখা/মোছা | Phase 3 |
| 9 | Screen Vision & Multi-Step Agent | `MediaProjection` (প্রতি session consent) + `visionModel` + JSON action schema + confirmation gate | Phase 3 |
| 10 | Licensing & Signed Release | Owner mode free, commercial license gate (BYO key), Debug APK + Signed Release APK/AAB (keystore repo-র বাইরে) | Phase 4 |

---

*এই MD-টি SMFTA Voice Android system-এর v2 master specification। কোনো সিদ্ধান্ত বদলালে আগে এই file update করতে হবে, তারপর code।*
