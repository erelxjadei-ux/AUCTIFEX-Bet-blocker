# AUCTIFEX Bet Blocker: Google Play release kit

Prepared 21 Dec 2026. Nothing here has been submitted. Facts about Google's rules were checked against Google's own help pages on this date; Google changes them often, so re-check each page when you reach that step.

## 1. Why this is worth doing
Google's "App blocked to protect your device" screen blocks apps with Accessibility that are installed from a browser or WhatsApp. Google plans to extend sideloading checks to all countries; its documents say full enforcement is expected on 1 March 2027. Google Play is the one route that avoids that block.

## 2. Honest risks (read before spending time)
Approval is NOT guaranteed. These are the points a reviewer is most likely to question:

1. **Accessibility API.** Google requires a declaration and a prominent in-app disclosure, and prohibits "autonomous" actions. Our service only closes locked apps and sites that the user chose to lock. Explain it as a user-chosen blocking tool.
2. **QUERY_ALL_PACKAGES.** Allowed only when it is core to the app and "prominently documented and promoted in the app's description". Fallback: replace it with a `<queries>` list of known betting packages (weaker, because new betting apps are not found automatically).
3. **Lock with no early exit plus uninstall protection (Device administrator).** Reviewers may see this as stopping users from removing the app. Our defence: the user is told clearly, agrees on page 2 of setup, and the lock always ends. I have not confirmed how Google treats this, so be ready to explain or soften it if rejected.
4. **Closing Settings pages** that could switch the app off. Same defence as 3.
5. **VpnService.** Needs the VPN declaration and a 90-second video. A local filter VPN with no remote server fits "device security / parental control" style uses.
6. **Target API level.** Since 31 Aug 2026 new apps must target Android 16 (API 36). The app targets API 34 now. Raising it needs a newer Android Gradle Plugin and a fresh round of testing. This is real work and must be done first.
7. **Overlay permission** (display over other apps) may need justification.

If Google refuses, the APK route stays, but see section 1.

## 3. Costs and time
- Play developer account: **US$25, one time**, plus identity verification.
- **Personal account** (created after 13 Nov 2023): closed test with **at least 12 testers opted in for 14 continuous days** before production access. An **organization account** is exempt but needs a D-U-N-S number (can take weeks).
- Realistic total: 3 to 6 weeks including review.

## 4. Steps
1. Decide the account type (personal vs organization). Register at play.google.com/console.
2. Me: raise target API to 36 and fix whatever breaks (separate piece of work, one build at a time).
3. Me: build a signed Android App Bundle (.aab). Play requires Play App Signing; keep the upload key private.
4. You: create the app in Play Console. Category: Tools (or Health and fitness). Free. Not a gambling app.
5. Fill in Content rating, Target audience (18+), Data safety (section 7), and the **Declarations** (sections 6a to 6d).
6. Privacy policy URL: https://erelxjadei-ux.github.io/AUCTIFEX-Bet-blocker/privacy.html
7. Store listing: use section 5. Screenshots: real phone screenshots (home, setup guide, lock screen).
8. Record the 90-second video for the Accessibility and VPN declarations (section 8).
9. Closed test: add 12+ testers (their Gmail addresses), keep them opted in 14 days, then apply for production.

## 5. Store listing text

**App name (30 characters max):** AUCTIFEX Bet Blocker

**Short description (80 max):** Block betting apps and sites on your phone. Free help to quit gambling.

**Full description:**
AUCTIFEX Bet Blocker helps you stop gambling by blocking betting apps and websites on this phone, and by keeping the block in place while you work on quitting.

HOW IT WORKS
- One tap, Protect me now, locks every betting app and website we know about for the time you choose (30 days or more).
- A lock can be extended but never shortened. That is the point: it protects you at the moment you are most tempted.
- New betting apps found on your phone are locked automatically.
- You can add your own apps and sites to block, and report ones we missed.

WHAT IT BLOCKS
Betting, casinos, lotteries, poker, crypto and prediction gambling, and games with a gambling mechanic. Includes major Nigerian and international operators and a large, regularly updated list of betting websites.

PERMISSIONS, EXPLAINED (we ask before turning each one on)
- Accessibility service: lets the app see which app or website address is open so it can close locked betting apps and sites. It does not read your messages, passwords or bank details, and nothing it reads is stored or sent.
- VPN (local, on your phone only): lets the app refuse betting website names. Your browsing is not sent to any server.
- Installed apps list: the app checks which apps are installed so it can find betting apps and lock them. This is the core purpose of the app.
- Device administrator: stops the app being uninstalled while your own lock is active.
- Display over other apps: shows the lock screen over a locked app.

IMPORTANT
This app blocks apps and websites on this phone. It does not close your betting accounts. If you are struggling, helpline numbers are inside the app.

Free. No ads. We collect no personal information. Privacy policy: see the link on this page.

## 6. Play Console declarations (draft answers)

### 6a. Accessibility API declaration (app is not an accessibility tool)
- Why does the app need it? **App functionality.**
- Core feature: "Detect when a betting app or betting website that the user has chosen to lock is opened, and immediately close it, so the user cannot gamble during a self-chosen exclusion period."
- Data accessed: "The package name of the foreground app and the web address shown in the browser address bar. Screen content is processed on the device only. Nothing is stored, shared or sent."
- Prominent disclosure: shown in the app on setup page 7 before the permission is requested. User must tick "I understand and agree".

### 6b. VpnService declaration
- VPN is not the core function. Permitted use: **Device security / parental-control-style filtering** (blocks betting domains).
- Data: "A local VPN processes DNS lookups on the device and answers betting domains with no result. No traffic is sent to a remote server. Nothing is collected."
- Disclosure: shown on setup page 8 before the VPN permission is requested.

### 6c. QUERY_ALL_PACKAGES (broad app visibility)
- Core purpose: "Finding betting and gambling apps installed on the phone so they can be locked. New betting apps cannot be listed in advance, so a fixed list of packages is not enough."
- It is documented in the store description (section 5).

### 6d. Other
- Device administrator: used to prevent uninstall during the user's own lock period; disclosed on setup page 6.
- Foreground service / boot receiver: restarts protection after reboot.
- Not a gambling app. Not a financial app. No ads.

## 7. Data safety form (draft)
- Does the app collect or share user data? **Yes (collected), not shared.**
- Data types: **Device or other IDs** (random install ID, not an advertising ID) and **App info and performance / other user-generated content** (reports the user chooses to send: app or site name and note).
- Purpose: App functionality, Analytics (install count only).
- Shared with third parties: **No.**
- Encrypted in transit: **Yes (HTTPS).**
- Users can ask for deletion: **Yes (via contact link in the privacy policy).**
- Everything the Accessibility service and local VPN see is processed on the device and not collected.

## 8. 90-second review video (script)
1. Open the app, go to Setup guide page 7. Show the disclosure text, tick "I understand and agree".
2. Tap Turn on, switch on Accessibility in Android Settings. Return to the app.
3. Page 8: show the VPN disclosure, tick the box, tap Turn on VPN, accept the Android prompt.
4. Open a locked betting app: show the lock screen closing it.
5. Open a locked betting website in the browser: show it blocked.
6. Show Settings, Apps: normal apps work, other VPNs and cache screens are not touched.
Record the screen with Android's built-in screen recorder, then upload the file to YouTube as Unlisted and paste the link.

## 9. What I still need from you
- Account type decision (personal or organization).
- A contact email for the privacy policy and store page (we currently use the GitHub issues link).
- 12+ testers with Gmail accounts, committed for 14 days.
- Go-ahead for me to start on the target API 36 upgrade.
