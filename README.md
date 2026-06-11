# C3 Stock Count App

A simple app for manually counting C3 stock by **sleeve type** (Short / Long Sleeve), **price category** (RM25 / RM35 / RM45 / RM55) and **size** (XS–5XL) — no SKU details needed.

Two versions are included:

| Version | Where | Best for |
|---|---|---|
| **Android app** | `android/` (Kotlin + Jetpack Compose) | Installing on staff phones as a real app |
| **Web page** | `index.html` | Quick use on any device, no install |

## Android app

### Install from APK

Build the APK (or use one provided to you), copy it to the phone, tap to install. You may need to allow "Install from unknown sources".

### Build it yourself

Open the `android/` folder in Android Studio and press Run, or from the command line:

```bash
cd android
./gradlew assembleDebug
# APK appears at app/build/outputs/apk/debug/app-debug.apk
```

Requires Android Studio (or Android SDK 35) and JDK 17+. Minimum supported phone: Android 8.0.

### Features

- **Short Sleeve / Long Sleeve** switcher, each with its own accent colour and running total
- Price tabs with live subtotals; big +/− buttons per size, sized for thumbs
- **Long-press + or −** to count by 5 — handy for stacks
- Tap the number to type a quantity directly
- Every tap is auto-saved — closing the app never loses the count
- **Summary** generates the report grouped by sleeve type with subtotals, category totals and a grand total, with one-tap **Copy** and **Share** (WhatsApp, email, etc.)
- **Export to Excel (.xlsx)** — one tap builds a real Excel workbook (Category | Price | XS–5XL | Total, with subtotal and grand-total rows) and opens the share sheet; the web version downloads the file directly
- **Reset** can clear just the current sleeve category or everything, with an **Undo** snackbar
- Dark mode follows the phone's system setting

## Web version

Open `index.html` in any browser. Same features, saved per device via the browser. On a phone, use "Add to Home Screen" to make it feel like an app.

## Report format

```
RM25
XS : 12 pcs
S : 30 pcs
M : 25 pcs
L : 18 pcs
XL : 9 pcs
Subtotal : 94 pcs
...
GRAND TOTAL : 376 pcs
```
