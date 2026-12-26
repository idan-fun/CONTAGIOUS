<p align="center">
  <img src="docs/assets/contagious-banner.png" alt="CONTAGIOUS — Infectious Diseases Research Feed" width="760">
</p>

<p align="center">
  <img src="docs/assets/contagious-logo.png" alt="CONTAGIOUS circular Most Wanted bacteria logo" width="120">
</p>

# CONTAGIOUS — Infectious Diseases Research Feed for Android

**CONTAGIOUS** is an open-source Android phone application built with **Kotlin** and **Jetpack Compose** that delivers a live feed of recently published scientific articles across infectious diseases specialties from 16 leading medical and microbiology journals.

🌐 **Live Site & Interactive Demo:** https://idan-fun.github.io/CONTAGIOUS/  
📦 **Android APK Download:** [contagious.apk](https://idan-fun.github.io/CONTAGIOUS/downloads/contagious.apk) (`v1.0.1`, SHA-256: `f27575c1a6e91bb486ee4342afb9dc8401435d7fdc53c8520001406d94201eb4`)

## Key Features

- **Live Infectious Diseases Article Feed (via Europe PMC)**:
  - Displays each article's **title**, **description (abstract)**, **first author**, **journal logo**, **journal impact factor**, **publishing date**, and a direct **Full Text** link.
  - Covers **16 leading journals**: *The Lancet*, *New England Journal of Medicine*, *JAMA*, *Nature Medicine*, *The Lancet Infectious Diseases*, *The Lancet Microbe*, *Cell Host & Microbe*, *Nature Microbiology*, *Clinical Microbiology Reviews*, *Clinical Microbiology and Infection*, *Eurosurveillance*, *Clinical Infectious Diseases*, *Emerging Infectious Diseases*, *PLOS Pathogens*, *mBio*, and *The Journal of Infectious Diseases*.
- **Descending Sorting**:
  - Toggle instantly between **Publish Date ↓** (newest studies first) and **Impact Factor ↓** (highest-impact journals first).
- **Rich Configuration Panel**:
  - **Multi-select Infectious Diseases Categories** (Virology & Emerging Viruses, AMR, Vaccines & Immunology, Bacterial & Sepsis, HIV & STIs, Tuberculosis & Mycobacteria, Parasitology & Tropical Medicine, Mycology & Fungal Infections, Epidemiology & Outbreaks, Diagnostics & Therapeutics).
  - **Multi-select Specific Journals** displaying each journal's bespoke **journal logo** and **Impact Factor**.
  - **Maximum Days to Keep Entry in Feed** (`1–365` days via slider, fine stepper, or quick presets) to automatically age out older articles.
- **Per-Article Remove Button**:
  - Every article card includes a **Remove** button with instant **Undo** snackbar and persistent dismissal (plus a **Restore All** option in Configuration).
- **Back to Top Button**:
  - Each article card has a compact, accessible **Back to Top** icon button (48dp touch target, disabled when already at the top). Long jumps snap close first, then animate smoothly. Tapping the app header or changing the sort order also returns to the top.
- **Custom Circular Mascot Logo**:
  - Full-size circular Android launcher icon featuring a funny cartoon bandit bacterium on a **"MOST WANTED"** scientific journal cover.
- **Buy Me a Tea**:
  - 100% free, zero ads, zero locked features. Optional voluntary support via [paypal.me/IdanDrinksTea](https://paypal.me/IdanDrinksTea).

## Build & Test

```bash
# Run unit tests
gradle testDebugUnitTest

# Build Android APK
gradle assembleDebug

# Install on an Android phone via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 🍵 Buy Me a Tea

CONTAGIOUS is 100% free with zero ads. If it helps you keep up with infectious diseases studies, you can optionally support development via [paypal.me/IdanDrinksTea](https://paypal.me/IdanDrinksTea).
