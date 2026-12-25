# Global Launch Compliance, Privacy & Ad-Policy Checklist

## 1. Google Play Store & Distribution Metadata
- **App Title:** `Bikash AI Studio` (16 characters — complies with Google Play 30-character limit; no emojis, ALL CAPS, or promotional buzzwords like "Free", "Best", "#1").
- **Short Description:** ≤ 80 characters in all 9 languages.
- **Media Selection:** Uses Android Photo Picker (`ActivityResultContracts.PickVisualMedia`) — no broad `READ_EXTERNAL_STORAGE` / `READ_MEDIA_VIDEO` prompts required for media selection.
- **System Integrity:** No Dynamic Code Loading (`.dex`, `.jar`, `.so`).

## 2. Explicit Content & Age-Restriction Policy
- **Public Store Listings & Social Ads:** Strictly EXCLUDE `MISS U TOO X` and any mature/adult-oriented modules from Google Play marketing, Apple App Store listings, YouTube, Instagram, Facebook, X, TikTok, and Telegram advertisements.
- **Age Rating:** Complete Google Play IARC questionnaire accurately before store submission; gate mature sections appropriately or separate builds if required by store policy.

## 3. Copyright & Originality
- All Korean Drama / cinema promotional visuals, scripts, music, and trailers must be **100% original**.
- Do not imitate existing dramas, copy logos, or use real actor/celebrity likenesses without written consent.

## 4. Zero-Cost & Owner Protection (`ZERO_COST_CAP = ₹0.00`)
- No paid ads, boosted posts, subscriptions, or external billing activated without **explicit Owner (`Bikash Kumar Naik`) approval**.
- All social media posting requires verified **OAuth 2.0** authorization on a trusted HTTPS backend. No raw tokens/passwords stored in APK source or `.env`.
- Zero spam, zero fake accounts, zero bought followers/reviews, zero rate-limit bypassing.

## 5. Privacy & Data Transparency
- Disclose Firebase (`gen-lang-client-0423243904`) auth/sync usage, local Room v40 storage, and optional Hugging Face ZeroGPU (`Lightricks/ltx-video-distilled`) text prompt transmission inside the Privacy Policy URL before publishing on Google Play / App Store.
- Note honesty rule: Free ZeroGPU video clips are **silent 1–5s H.264 previews**, and cloud video providers (`Veo`, `Seedance`, `Runway`, `Luma`) require separate authorized backend credentials.

## 6. Compatibility Report Summary
- **Platform:** Android (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`)
- **Application ID:** `com.aistudio.bikashcinema.kmp`
- **Database:** Room v40 (preserved)
- **Apple App Store Status:** NOT BUILT YET (requires separate iOS / Kotlin Multiplatform Xcode project & Apple Developer account — ₹0.00 cap blocks paid Apple Developer enrollment).
