# CleanSwipe — Google Play Store Listing & Release Checklist

## Store Listing Copy

- **App Name**: `CleanSwipe: Photo Cleaner` (25 / 30 chars)
- **Short Description** (78 / 80 chars):
  > Swipe to clean photos & screenshots. 100% free, no ads, no limits, offline.
- **Category**: Photography (or Tools)
- **Pricing**: Free (No ads, No in-app purchases)

### Full Description
> Clean up your gallery in minutes — without subscriptions, daily swipe limits, or ads.
>
> **How CleanSwipe Works**
> • **Swipe Right** to keep a photo (marked reviewed so you won't see it twice).
> • **Swipe Left** to stage a photo for Trash.
> • **Review & Confirm** all staged photos before moving them to Android's native 30-day Trash (recoverable for 30 days).
>
> **Designed for Speed & Safety**
> • **Dedicated Screenshots Queue**: Wipe out old receipts, memes, and one-time screenshots fast.
> • **Month-by-Month Buckets**: Clean your gallery at your own pace with saved progress.
> • **Multi-Step Undo**: Accidentally swiped left? Tap Undo anytime.
> • **Tap to Zoom**: Inspect details before deciding.
> • **Material You**: Clean Material 3 design that matches your wallpaper colors.
>
> **Verifiably Private & Offline**
> • Zero `INTERNET` permission — your photos can never leave your device.
> • Zero ads, zero subscriptions, zero accounts, zero trackers.

---

## Google Play Data Safety Answers
- **Does your app collect or share any of the required user data types?** → **No**
- **Is all of the user data collected by your app encrypted in transit?** → N/A (no data collected)
- **Ads**: No, my app does not contain ads.
- **Privacy Policy URL**: Host `docs/privacy.html` (e.g., via GitHub Pages).

---

## Release Signing Setup (Run Once Locally)
Generate your upload keystore **outside** the Git repository:

```bash
keytool -genkeypair -v \
  -keystore ~/cleanswipe-upload.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias cleanswipe-upload
```

Then create `/home/mattie/vibe/micro/cleanswipe/keystore.properties` (already gitignored):

```properties
storeFile=/home/mattie/cleanswipe-upload.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=cleanswipe-upload
keyPassword=YOUR_KEY_PASSWORD
```

Build the signed Play Store bundle:

```bash
./gradlew bundleRelease
```

Output: `app/build/outputs/bundle/release/app-release.aab`

---

## Play Console Rollout Checklist
1. Register Google Play Developer account (\$25 one-time fee) & verify identity.
2. Create app in Play Console → complete App Content (Privacy Policy URL, Data Safety = No data collected, Ads = No, Content Rating).
3. Upload signed `app-release.aab` to **Internal Testing** and verify install on your phone.
4. Promote to **Closed Testing** → enroll **12+ opted-in testers** for **14 continuous days** (required for new personal developer accounts).
5. Apply for **Production** access and publish!
