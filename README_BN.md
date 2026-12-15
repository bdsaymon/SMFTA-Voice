# SMFTA Voice — Android (Complete Phases 1–4)

**SMFTA Voice** হলো Saymon Hasan-এর নিজের Android ফোনের (POCO C81 Pro) জন্য একদম শুরু থেকে তৈরি একটি personal Bangla, Banglish ও English voice assistant। কোনো তৈরি app-এর copy নয় — এর নাম, dark terracotta ডিজাইন (`#1b1a18` + `#d97757`), orb animation ও icon সম্পূর্ণ original।

---

## সম্পূর্ণ Feature তালিকা (Phases 1–4)

### Phase 1 — Core Voice Assistant (MVP)
- **Voice Screen:** ৪-state animated orb (`প্রস্তুত`, `শুনছি…`, `ভাবছি…`, `বলছি…`), live partial transcript, Start/Stop button, text input fallback, quick-command chips ও local chat history (clear + exportসহ)।
- **STT ও TTS:** Android `SpeechRecognizer` (`bn-BD` / `en-US` toggle) এবং sentence-streaming `TextToSpeech` (Bangla/English auto-detect + Settings-এ Male/Female voice পছন্দ)।
- **BYO API Key + Streaming AI Chat:** OpenAI-compatible `POST {baseUrl}/chat/completions` (`HttpURLConnection` + `org.json`)। Groq (default: `openai/gpt-oss-20b`) ও Gemini (`gemini-2.5-flash`) preset, SSE streaming + non-streaming JSON fallback।
- **Keystore AES-GCM সুরক্ষা:** API key Android Keystore দিয়ে encrypted হয়ে শুধু আপনার ফোনে থাকে — code বা repo-তে কোনো key নেই।
- **Local Commands (AI ছাড়াই চলে):** App খোলা (`<queries>`), YouTube search, Google search, টর্চ জ্বালানো/বন্ধ করা (`CameraManager.setTorchMode`, `CAMERA` permission ছাড়াই), Volume up/down/mute, Alarm ও Timer (বাংলা সংখ্যা `০১২৩৪৫৬৭৮৯`), Dial (`ACTION_DIAL` — সরাসরি call নয়), Wi-Fi/Bluetooth settings, সময়/তারিখ ও offline Joke fallback।
- **Floating HUD:** অন্য app-এর উপর draggable orb (`foregroundServiceType="specialUse"`), tap করলে app খুলে শুনতে শুরু করবে, long-press বা notification-এর Stop বাটন থেকে বন্ধ করা যাবে।
- **Accessibility Control:** Back, Home, Recents, Notifications, screen text দেখে click, safe type ও scroll।
- **Hard Safety Block List (কখনো বন্ধ করা যাবে না):** Message auto-send, delete, bKash/Nagad/bank payment, Password/OTP/PIN, Biometric, account/security setting পরিবর্তন, post/comment publish এবং সরাসরি phone call — কখনোই auto চলবে না।

### Phase 2 — Offline Wake Word (“Hey SMFTA”)
- **Vosk Offline Engine (`com.alphacephei:vosk-android`):** Custom phonetic grammar `["hey smfta", "hey simfta", "hey smifta", "[unk]"]`। Wake word-এর আগে কোনো audio cloud-এ যায় না।
- **On-Demand Model Download:** APK ভারী না করে Settings থেকে প্রথমবার চালু করলে progress bar-সহ Vosk small model (`~40 MB`) internal storage-এ ডাউনলোড হয় (delete করার অপশনসহ)।
- **Microphone FGS:** `foregroundServiceType="microphone"` + সবসময় দৃশ্যমান Stop notification। Android 14+ নিয়ম মেনে reboot-এ নিজে চালু হয় না। Settings-এ live trigger ও battery stats দেখায়।

### Phase 3 — Screen Vision, Local Memory ও Multi-Step Agent
- **Screen Vision (`MediaProjection`):** প্রতিটি সেশনে নতুন user consent নিয়ে একটি ফ্রেম ক্যাপচার করে Settings-এর `visionModel` (যেমন `gemini-2.5-flash`) দিয়ে বিশ্লেষণ করে। Text-only মডেল (`openai/gpt-oss-20b`) সেট থাকলে বাংলায় সতর্কবার্তা দেয়।
- **Local Memory (`MemoryStore`):** নাম, প্রজেক্ট, পছন্দ ও নোট local JSON-এ থাকে এবং AI system prompt-এ যুক্ত হয়। Settings থেকে দেখা, add, edit ও delete করা যায় (password/OTP/API key সংরক্ষণ নিষিদ্ধ)।
- **Multi-Step Agent (`AgentExecutor`):** Strict 7-action JSON schema (`open_app`, `click_text`, `type_text`, `scroll`, `back`, `home`, `none`)। `medium`/`high` ঝুঁকিতে confirmation gate (`"হ্যাঁ"` বললে বা বাটনে চাপলেই চলবে), যেকোনো সময় Stop বাটন এবং password/OTP/payment স্ক্রিন দেখলে সাথে সাথে hard-stop।

### Phase 4 — Licensing, Signed Release ও Play Store প্রস্তুতি
- **Licensing (`LicenseManager`):** Owner/Personal mode-এ কোনো license ছাড়াই সব চলবে। Commercial mode-এ offline signed activation gate (`SMFTA-PRO-XXXX-YYYYMM-SIG8`) — BYO API key নীতি অপরিবর্তিত।
- **Signed Release CI (`.github/workflows/build-release.yml`):** GitHub Encrypted Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) দিয়ে signed Release APK ও Play Store AAB তৈরি।
- **Play Store Docs:** `PRIVACY_POLICY.md` ও `PLAY_STORE_DECLARATION.md`।

---

## ১. GitHub-এ Upload ও Debug APK Build

1. Source ZIP ফাইলটি **extract** করুন এবং **ভেতরের ফাইল/ফোল্ডারগুলো** GitHub repo-র **root**-এ upload করুন।
2. GitHub **Actions** → **Build Debug APK** workflow চালান → `app-debug` artifact ডাউনলোড করে `app-debug.apk` install করুন।

## ২. Signed Release APK / AAB Build (Phase 4)

1. GitHub repo → **Settings → Secrets and variables → Actions**-এ নিচের ৪টি secret যোগ করুন (keyAlias অবশ্যই `upload` রাখবেন):
   - `KEYSTORE_BASE64` (`base64 -w 0 my-upload-key.jks`)
   - `KEYSTORE_PASSWORD`
   - `KEY_ALIAS` (`upload`)
   - `KEY_PASSWORD`
2. **Actions → Build Signed Release (APK & AAB) → Run workflow** চাপুন → signed APK ও AAB artifact পাবেন।

## ৩. ফোনে (POCO C81 Pro) Install ও Setup

1. APK install করে **Permissions** ট্যাব থেকে Mic, Notifications, Overlay ও Accessibility (`SMFTA Voice Control`) চালু করুন।
2. Sideload করলে Accessibility আটকে গেলে: `Settings → Apps → SMFTA Voice → ⋮ → Allow restricted settings`, তারপর আবার Accessibility চালু করুন।
3. **Settings** ট্যাবে Groq বা Gemini preset বেছে আপনার নিজের API key বসিয়ে **Key Save করুন** চাপুন।
4. **Wake Word** চাইলে Settings → **Offline Wake Word** থেকে Vosk মডেল ডাউনলোড করে সুইচ চালু করুন।
5. **Screen Vision** ব্যবহার করতে Settings-এ **Gemini** preset বা যেকোনো vision-capable `visionModel` সেট করুন।

---

## গুরুত্বপূর্ণ নোট
- API key শুধু ফোনের Android Keystore-এ encrypted থাকে; app uninstall করলে key মুছে যাবে।
- কোনো API key, keystore বা password কখনো GitHub repo-তে রাখবেন না।
