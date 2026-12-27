<p align="center">
  <img src="docs/assets/contagious-banner.png" alt="CONTAGIOUS — Infectious Diseases Research Feed" width="760">
</p>

<p align="center">
  <img src="docs/assets/contagious-logo.png" alt="CONTAGIOUS circular Most Wanted bacteria logo" width="120">
</p>

# CONTAGIOUS — Infectious Diseases Research Feed for Android

**CONTAGIOUS** is an open-source Android phone application built with **Kotlin** and **Jetpack Compose** that delivers a live feed of recently published scientific articles across infectious diseases specialties from 23 leading medical and microbiology journals (impact factor 3+).

🌐 **Live Site & Interactive Demo:** https://idan-fun.github.io/CONTAGIOUS/  
📦 **Android APK Download:** [contagious.apk](https://idan-fun.github.io/CONTAGIOUS/downloads/contagious.apk) (`v1.1.0`, SHA-256: `6e2c70a3638175d56d1bed4f289c603f0517ee840ce95ca7107d371f72f22d49`)

## Key Features

- **Live Infectious Diseases Article Feed (via Europe PMC)**:
  - Displays each article's **title**, **description (abstract)**, **first author**, **journal logo**, **journal impact factor**, **publishing date**, and a direct **Full Text** link.
  - Covers **23 leading journals (IF 3+)**: *The Lancet*, *New England Journal of Medicine*, *JAMA*, *Nature Medicine*, *The Lancet Infectious Diseases*, *The Lancet Microbe*, *Cell Host & Microbe*, *Nature Microbiology*, *Clinical Microbiology Reviews*, *Clinical Microbiology and Infection*, *Eurosurveillance*, *Clinical Infectious Diseases*, *Emerging Infectious Diseases*, *Journal of Clinical Microbiology*, *PLOS Pathogens*, *mBio*, *The Journal of Infectious Diseases*, *International Journal of Infectious Diseases*, *Antimicrobial Agents and Chemotherapy*, *Journal of Antimicrobial Chemotherapy*, *Open Forum Infectious Diseases*, *PLOS Neglected Tropical Diseases*, and *BMC Infectious Diseases*.
  - Structured abstract **section titles** (Background, Methods, Results, Conclusions, …) are highlighted in **bold**.
- **Descending Sorting**:
  - Toggle instantly between **Publish Date ↓** (newest studies first) and **Impact Factor ↓** (highest-impact journals first).
- **Rich Configuration Panel**:
  - **Multi-select Infectious Diseases Categories** (Virology & Emerging Viruses, AMR, Vaccines & Immunology, Bacterial & Sepsis, HIV & STIs, Tuberculosis & Mycobacteria, Parasitology & Tropical Medicine, Mycology & Fungal Infections, Epidemiology & Outbreaks, Diagnostics & Therapeutics).
  - **Multi-select Specific Journals** displaying each journal's bespoke **journal logo** and **Impact Factor**.
  - **Maximum Days to Keep Entry in Feed** (`1–365` days via slider, fine stepper, or quick presets) to automatically age out older articles.
- **Saved Tab (Read Later)**:
  - A middle **Saved** tab (with a count badge) holds articles you want to read later. Tap **Saved** on any feed item to move it out of the main feed into the Saved tab, with **Undo**. Saved articles persist across refreshes and are never aged out.
- **Adjustable Reading Font Size**:
  - Configuration includes a **Reading Font Size** control (85%–140% via slider, stepper, or Small/Normal/Large/XL presets) with a live preview.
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
