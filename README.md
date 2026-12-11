# HalalScan

AI-powered food packaging & barcode scanner for Android that audits Halal/Haram ingredients by exact packaging variant and manufacturer origin, answers nutrition and recipe questions, and manages a Halal-only pre-checkout cart with 16% GST calculation.

## Download & Install on Android Mobile

1. Open the **Releases** page of this repository on your Android phone (`.../releases`).
2. Under **Assets**, tap **`HalalScan.apk`** to download it.
3. Open the downloaded file from your browser notification or **Files → Downloads**.
4. If prompted, allow **Install unknown apps** for your browser, then tap **Install**.

*(Note: Android `.apk` files install on Android devices only.)*

## Features

- **Geometric Islamic Seal Splash & Minimalist Home:** Deep obsidian-emerald UI (`#07130E`) with **Single Item** and **Cart** actions.
- **Live CameraX + ML Kit Barcode & Packaging Scanner:** Scans EAN-13, EAN-8, UPC-A, UPC-E, Code 128, and QR codes live, captures packaging photos, supports Android Photo Picker uploads, and searches by barcode or product name.
- **Variant-Aware Halal Auditor:** Combines **Open Food Facts API v3/v2** records with **Gemini Vision AI** (via Firebase AI Logic) to distinguish regional formulations and identify exact causative ingredients.
- **Cycling Nutrition & Recipe "Ask AI" Bar:** Rotates nutrition and recipe prompts every 3.5 seconds with clickable quick-ask chips and streaming answers.
- **Minimalist Halal-Only Cart:** Local Room persistence that blocks Haram items and calculates **Expected Subtotal**, **Expected Tax (16%)**, and **Total**.
