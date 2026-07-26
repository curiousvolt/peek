<div align="center">
  <h1>🔍 Peek</h1>
  <p><strong>A lightweight Android app for quick, incognito link previews without tab clutter.</strong></p>

  [![Version](https://img.shields.io/badge/Version-v1.0.0-blue.svg)](https://github.com/curiousvolt/peek)
  [![License](https://img.shields.io/badge/License-Apache_2.0-green.svg)](https://github.com/curiousvolt/peek/blob/main/LICENSE)
  [![Android](https://img.shields.io/badge/Platform-Android%207.0%2B-orange.svg)](https://developer.android.com)
  [![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple.svg)](https://kotlinlang.org/)
  [![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4.svg)](https://developer.android.com/jetpack/compose)

  <br />
</div>

---

## 💡 About The Project

**Peek** was born out of a genuinely annoying daily problem: keeping Gmail signed into Chrome while using Brave for everyday browsing because of the ad blocker. Every time a link was tapped from Slack, Twitter, or Telegram, either the wrong browser would open, or a single-use tab would sit open in an app tab bar forever. 

Peek fixes that — tap a link in any app, get a fast slide-up preview overlay, and optionally route it to whichever browser you actually want (with real detected icons, not generic placeholders), without leaving permanent tab clutter behind.

### 🤖 Built With AI Assistance

Peek was developed using **AI-assisted tools** (**Antigravity AI Coding Assistant** by Google DeepMind). As the developer, I directed the user experience, feature set, requirements, and system architecture, while utilizing AI pair-programming to write and refine the codebase efficiently.

---

## ✨ Features (Version 1.0.0)

- **⚡ Instant Slide-Up Overlay**: Previews links instantly in a sleek, draggable bottom sheet without leaving your current app.
- **🛡️ Incognito & Privacy-First**: Features in-session cookie support to pass site security checks, followed by automatic purging of cache, cookies, and history when the overlay sheet is closed.
- **🚫 Built-In Ad & Tracker Blocker**: Integrated `AdBlockerEngine` filters ad network domains and tracking scripts in real-time.
- **🧹 Automatic Tracking Stripper**: Strips URL tracking parameters (`utm_source`, `fbclid`, `gclid`, `igshid`, etc.) from previewed links.
- **📱 Smart Pop-Out Routing**: Opens links in any installed browser showing real app icons, with direct native app launch support for YouTube, Instagram, WhatsApp, X (Twitter), and LinkedIn.
- **🌐 Security Challenge Verification**: Configured WebViews and clean User-Agent handling ensure Cloudflare ("Checking your browser...") and Turnstile checks succeed seamlessly.

---

## 🛠️ Tech Stack

* **Language**: [Kotlin](https://kotlinlang.org/)
* **UI Toolkit**: [Jetpack Compose](https://developer.android.com/jetpack/compose) & [Material 3](https://m3.material.io/)
* **Architecture**: Android ViewModel, StateFlow, Coroutines
* **Web Engine**: Android WebView with custom `WebViewClient` & `WebChromeClient`
* **AI Tooling**: Antigravity AI Coding Assistant (Google DeepMind)

---

## 🚀 Building & Running

### Prerequisites
* [Android Studio](https://developer.android.com/studio) (Ladybug or newer)
* JDK 17+
* Android SDK 36

### Instructions

1. **Open Project**: Launch Android Studio and select **Open**, choosing the project root directory.
2. **Build Debug APK**: Select **Build > Build Bundle(s) / APK(s) > Build APK(s)** in Android Studio.
3. **Run on Device**: Select an emulator or connected physical Android device and click **Run**.

---

## 🏷️ Release Notes (v1.0.0)

**Version 1.0.0** is the initial public release of Peek.

- Complete slide-up overlay preview interface.
- Dynamic pop-out selector with installed app icon detection.
- Privacy engine (Ad blocker + URL tracking parameter stripper + auto-incognito cleanup).
- Full fix for Cloudflare & DDoS anti-bot browser challenge pages.
- Native app link routing integration.

---

## 🤝 Community & Contributions

Peek is open source! Bug reports, PRs, and feature ideas are warmly welcomed.

- 🐛 **Bug Reports**: Open an issue detailing the steps to reproduce.
- 💡 **Feature Recommendations**: Have an idea for custom domain rules, custom gestures, or theme tweaks? Open a feature request.
- 🔀 **Pull Requests**: Feel free to submit a PR to help improve Peek.

---

## 📄 License

This project is licensed under the **Apache License 2.0** - see the [LICENSE](LICENSE) file for details.
