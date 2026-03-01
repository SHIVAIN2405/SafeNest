# SafeNest
Child Exploitation & Grooming Pattern Detector for Social Media
<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="SafeNest Logo" width="120"/>

# 🛡️ SafeNest
### AI-Powered Child Safety & Grooming Detection System

[![Platform](https://img.shields.io/badge/Platform-Android-green?logo=android)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin-purple?logo=kotlin)](https://kotlinlang.org)
[![AI](https://img.shields.io/badge/AI-TensorFlow%20Lite-orange?logo=tensorflow)](https://www.tensorflow.org/lite)
[![Backend](https://img.shields.io/badge/Backend-Supabase-darkgreen?logo=supabase)](https://supabase.com)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)
[![Hackathon](https://img.shields.io/badge/Hackathon-DIGIPOL%20PS--14-red)](.)

> **"Protecting children online — not by watching everything, but by detecting what matters."**

**Team SafeNest | JNTUH | B.Tech CSE — 2nd Year**

[Problem Statement](#-problem-statement) • [Features](#-key-features) • [Architecture](#-architecture) • [Setup](#-setup--installation) • [Tech Stack](#-tech-stack) • [Privacy](#-privacy--ethics) • [Future Scope](#-future-scope)

</div>

---

## 🚨 Problem Statement

**Child Exploitation & Grooming Pattern Detector for Social Media**

Children are increasingly targeted by predators on social media and messaging platforms. Grooming conversations often appear completely normal — making them nearly impossible to detect until harm has already occurred. Most existing solutions are **reactive**, not **preventive**.

### The Core Gap
- Predators begin with emotional manipulation, not explicit threats
- Harmful conversations blend seamlessly into normal interactions
- Current systems lack: early behavioral analysis, risk escalation prediction, and timely guardian alerts

---

## 🎯 What is SafeNest?

SafeNest is a **privacy-first, parent-controlled Android application** that detects early indicators of child grooming and exploitation using:

- 📊 **Behavioral pattern analysis** (passive, non-intrusive)
- 🤖 **AI-based contextual language analysis** (active, conditional)
- 🔔 **Real-time risk-scored alerts** to parents
- 🔒 **Zero continuous surveillance** — activates only when risk signals align

---

## ✨ Key Features

| Feature | Description |
|---|---|
| 👨‍👩‍👧 **Dual Mode** | Separate Parent Mode and Child Mode interfaces |
| 📡 **Passive Monitoring** | Tracks usage patterns & notification metadata — no message content |
| 🔍 **Active Monitoring** | AI text analysis triggered only during high-risk app usage |
| 🧠 **NLP Risk Scoring** | BERT-based classifier assigns a 0–100 risk score per interaction |
| 📸 **Evidence Capture** | Screenshots captured only when risk score exceeds threshold (>60) |
| 🔐 **Encrypted Storage** | All evidence stored securely on Supabase, accessible only by parent |
| 🚨 **Tiered Alerts** | Safe / Low / Medium / High / Critical alert levels with color coding |
| 🧹 **Auto Data Deletion** | Evidence auto-deleted after parent review or expiry |

---

## 🏗️ Architecture

```
SafeNest/
├── app/src/main/java/com/example/safenest/
│   ├── accessibility/
│   │   └── ChatAccessibilityService.kt      # Reads on-screen text (active monitoring)
│   ├── ai/
│   │   ├── MediaPipeTextAnalyzer.kt         # Google MediaPipe NLP pipeline
│   │   └── TextSafetyAnalyzer.kt            # BERT TFLite grooming classifier
│   ├── controller/
│   │   └── ChildServiceController.kt        # Orchestrates monitoring services
│   ├── data/
│   │   ├── AlertData.kt                     # Alert data model
│   │   ├── RiskData.kt                      # Risk score data model
│   │   ├── FirebaseRepository.kt            # Auth/realtime sync
│   │   └── SupabaseRepository.kt            # Evidence & alert cloud storage
│   ├── evidence/
│   │   └── EvidenceManager.kt               # Screenshot capture & encryption
│   ├── manager/
│   │   └── RiskScoreManager.kt              # Aggregates signals → risk score
│   ├── monitor/
│   │   ├── NotificationMonitorService.kt    # Passive: notification behavior
│   │   └── UsageStatsMonitor.kt             # Passive: app usage patterns
│   └── ui/
│       ├── LoginActivity.kt                 # Supabase auth
│       ├── ParentDashboardActivity.kt        # Alert review dashboard
│       └── PermissionSetupActivity.kt        # Child device setup
├── assets/
│   ├── models/
│   │   └── bert_classifier.tflite           # On-device BERT model
│   ├── text_classifier.tflite               # Lightweight fallback classifier
│   └── vocab.txt                            # BERT vocabulary
└── res/
    └── xml/
        └── accessibility_service_config.xml # Scoped accessibility config
```

---

## 📱 App Workflow

```
PARENT DEVICE                          CHILD DEVICE
─────────────────                      ────────────────────────────
Install SafeNest                  →    Install SafeNest (Child Mode)
Sign In / Sign Up                      Grant 3 Permissions:
      ↓                                  • Accessibility Access
Parent Dashboard ←── Alerts ←──         • Notification Listener
                                         • Usage Stats Access
                                               ↓
                                    ┌─── Passive Monitoring (always-on)
                                    │    • App usage duration
                                    │    • Notification burst patterns
                                    │    • Late-night usage detection
                                    │
                                    └─── Active Monitoring (conditional)*
                                         • Opens when WhatsApp/Instagram/
                                           Snapchat/Discord/Telegram opened
                                         • Reads visible on-screen text only
                                         • Sends to AI Text Analyzer
                                               ↓
                                    Risk Score Calculated (0–100)
                                               ↓
                                    Score > 60 → Screenshot + Alert
                                    Cache/Text cleared immediately
```

> \* Active monitoring is scoped exclusively to the 6 WIDTCS (WhatsApp, Instagram, Discord, Telegram, Chrome, Snapchat)

---

## 🎯 Risk Assessment Framework

| Level | Score | Color | Action |
|---|---|---|---|
| **Critical** | 0.85–1.00 | 🔴 Red | Instant alert + Screenshot + Notification |
| **High** | 0.70–0.84 | 🟠 Orange | Alert + Screenshot + Recommended action |
| **Medium** | 0.40–0.69 | 🟡 Yellow | Alert logged + Review recommended |
| **Low** | 0.20–0.39 | 🟢 Light Green | Log only, periodic review |
| **Safe** | 0.00–0.19 | ✅ Green | No action, silent monitoring |

> **Important:** No single signal triggers an alert. Decisions are threshold-based and multi-signal.

---

## 🛠️ Tech Stack

| Layer | Technology | Purpose |
|---|---|---|
| **IDE** | Android Studio | Native Android development |
| **Language** | Kotlin + XML | App logic and UI |
| **On-device AI** | TensorFlow Lite (BERT) | Grooming language classification |
| **ML Pipeline** | Google MediaPipe | Multimodal NLP text analysis |
| **Auth** | Supabase Auth | Secure parent authentication |
| **Storage** | Supabase Storage | Encrypted evidence & alert logs |
| **Realtime** | Firebase | Live alert push to parent device |
| **AI Coding Assistant** | Claude (Anthropic) | Complex backend logic & architecture |

---

## ⚙️ Setup & Installation

### Prerequisites
- Android Studio (Hedgehog or newer)
- Android SDK 26+
- A Supabase account (free tier works)
- A Firebase project (for realtime alerts)

### Steps

**1. Clone the repository**
```bash
git clone https://github.com/YOUR_USERNAME/SafeNest_Fixed.git
cd SafeNest_Fixed
```

**2. Configure Supabase**

Copy the template and fill in your credentials:
```bash
cp local.properties.template local.properties
```

Edit `local.properties`:
```
SUPABASE_URL=https://your-project.supabase.co
SUPABASE_ANON_KEY=your-anon-key
```

**3. Configure Firebase**

Copy the template and replace with your `google-services.json`:
```bash
cp app/google-services.json.template app/google-services.json
```
> Download your actual `google-services.json` from the [Firebase Console](https://console.firebase.google.com)

**4. Build & Run**
```
Open in Android Studio → Sync Gradle → Run on device (API 26+).
after completing the setup go to  safenest_fixed folder where u will find ADD_DEFENDER_EXCLUSIONS.bat. now select this for run as administrator.
```

> ⚠️ **Note for demo:** The Parent Dashboard UI is still in development. Backend logic (risk scoring, evidence capture, alert pipeline) is fully functional — please check **Logcat** for live output.

---

## 🔒 Privacy & Ethics

SafeNest is built on **5 core privacy principles**:

1. **Data Minimization** — Only potentially risky events are processed. Safe content is discarded immediately after analysis.
2. **On-Device Processing** — AI analysis happens locally on the child's device. No continuous cloud monitoring.
3. **Parental Consent Required** — All permissions granted explicitly by the parent. Child is informed about protective monitoring.
4. **No Mass Surveillance** — System activates only when behavioral risk signals align. No background content storage.
5. **Regulatory Compliance** — Designed in alignment with COPPA, GDPR, and DPDP Act (India) principles.

### Legal & Ethical Compliance
- ✅ Guardian consent required during setup
- ✅ Child informed about protective monitoring (not hidden spying)
- ✅ Evidence formatted for court-admissibility
- ✅ Designed to **assist** cybercrime units — not replace investigation
- ✅ Supports dignity of minor, proportional monitoring, prevention over punishment

---

## 🔑 Required Permissions (Child Device)

| Permission | Why It's Needed |
|---|---|
| `BIND_ACCESSIBILITY_SERVICE` | Read visible on-screen text during active monitoring only |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Passive: monitor notification frequency & burst patterns |
| `PACKAGE_USAGE_STATS` | Passive: track which apps are open and for how long |

> No keyboard access. No microphone. No camera. No full chat history.

---

## 🗂️ `.gitignore` Reference

The following are excluded from this repo (auto-generated by Android Studio) :
```
build/
.gradle/(** use the gradle 8.7 version)
.idea/
local.properties
*.apk
*.aab
google-services.json
```
Templates are provided for sensitive files: `local.properties.template`, `google-services.json.template`

---

## 🚀 Future Scope

- [ ] Direct law-enforcement dashboard for critical-level alerts
- [ ] SafeNest's own custom-trained grooming detection model
- [ ] Multi-language support (Hindi, Telugu, Tamil, etc.)
- [ ] Image & media risk detection (not just text)
- [ ] Advanced behavioral analysis by age and gender categories
- [ ] Large-scale national deployment pipeline
- [ ] Integration with NCPCR / cybercrime reporting portals

**Long-term Goal: A National Child Online Safety Network**

---

## 👥 Team SafeNest

**Institution:** Jawaharlal Nehru Technological University Hyderabad (JNTUH)
**Program:** B.Tech — Computer Science & Engineering, 2nd Year
**Hackathon:** Child Exploitation & Grooming Pattern Detector

---

## ⚠️ Disclaimer

This application is developed strictly for child safety and protective purposes. It is not intended for surveillance, spying, or any use beyond guardian-consented child protection. All data handling follows ethical guidelines and applicable child data protection laws.

---

## 📄 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

<div align="center">

**🛡️ SafeNest — Because prevention is better than grief.**

*Built with ❤️ and Claude at JNTUH*

</div>