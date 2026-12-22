# Claude in Chrome prompt: put RapidRead on Google Play

Copy everything inside the box below into Claude in Chrome. It does the typing and clicking; you attach the files it asks for and say "go". The same text lives in `fastlane/metadata/android/en-US/`; if either changes, update both. Steps and rationale: [PLAY_RELEASE_RUNBOOK.md](PLAY_RELEASE_RUNBOOK.md).

````text
You are helping me publish ONE Android app, "RapidRead" version 1.0.0 by MindAttic LLC, on Google Play, in my own Play Console account, in this Chrome browser. I am signed in. Work in a new tab. All the files are on my PC under D:\Projects\MindAttic\RapidRead\ .

THE APP (a NEW app in Play Console)
  Name: RapidRead: RSVP Speed Reader
  Package: com.mindattic.rapidread
  Bundle: D:\Projects\MindAttic\RapidRead\dist\1\RapidRead-1.0.0-1-release.aab
  Mapping file: D:\Projects\MindAttic\RapidRead\dist\1\mapping.txt
  FREE app, no in-app products, no ads.

GROUND RULES
- Start at https://play.google.com/console . If there is more than one developer account, ask me which one.
- NEVER pay anything, accept payment or merchant terms, change account, identity or payments settings, or delete anything, without asking me first.
- This app is FREE and a free app can never become paid. Do not touch pricing after creating it.
- You cannot attach files. Whenever a file picker is needed, stop and tell me exactly which file(s), using the full paths. I attach them and say "done"; then check that they appear.
- Never click "Send for review", "Publish", "Start rollout" or "Save and publish" until I say "go".
- If Play shows an error, a policy warning, a required video or a form not covered here, stop, quote it to me exactly, and ask. Carry on with anything else meanwhile.
- Don't invent answers. Anything not covered here, including emails: ask me.
- Save after every page.

STEP 1 - CREATE THE APP
All apps > Create app. App name: RapidRead: RSVP Speed Reader. Default language English (United States) - en-US. App (not game). FREE. Tick the Developer Program Policies and US export laws declarations. Create app.

STEP 2 - APP CONTENT (Dashboard "Set up your app", or Policy and programs > App content)
- Privacy policy: https://mindattic.com/privacy/com.mindattic.rapidread.html (open it in a new tab first; if it does not load, stop and tell me).
- Ads: No, my app does not contain ads.
- App access: All functionality is available without special access or login.
- Target audience: 13 and over (do not select any under-13 group). Appeals to children: No.
- News app: No. COVID-19 contact tracing/status: No. Government app: No. Financial features: none. Health: none. Advertising ID: No.
- Content rating questionnaire (ask me for the email). Category: Reference, news or educational (or Utility/Productivity if that is what is offered). Answer NO to violence, sexuality, nudity, profanity, controlled substances, gambling and digital purchases. Users cannot interact with each other or share content or location. Accept the resulting rating and show it to me.
- Data safety: the app does NOT collect or share any user data. Answer "No" to "Does your app collect or share any of the required user data types?". It stores documents, library and settings only on the device, and its only network use is a direct request to a web page the user typed in to import an article; nothing is sent to the developer. If Play asks about encryption in transit or data deletion, answer that they do not apply because no data is collected; users clear storage or uninstall.
- Permissions: the app declares only INTERNET. No sensitive-permission declaration should be needed; if any form appears, stop and tell me.

STEP 3 - STORE LISTING (Grow users > Store presence > Main store listing)
- App name: RapidRead: RSVP Speed Reader
- Short description (copy exactly):
=====
Speed read at 100-1000 WPM. Import files and articles. Free, no ads, offline.
=====
- Full description (copy exactly, between the ===== lines; keep the line breaks and blank lines):
=====
RapidRead is a free speed reader. It flashes your text one word, or a small chunk of words, at a time in the same spot on screen, so your eyes stay still and you read faster. This method is called RSVP (Rapid Serial Visual Presentation). No word caps, no subscription, no ads and no account.

READ AT YOUR PACE
- Speed from 100 to 1000 words per minute
- Chunks of 1 to 5 words at a time
- Optimal Recognition Point (ORP) highlight: each word is centered on the letter your eye should land on
- Smart Pacing lingers a little longer on long words and at the end of clauses and sentences, so comprehension keeps up
- Speed ramp-up eases you in to your target pace
- Stopword quickening speeds through small common words
- WPM presets for one-tap speed changes
- Jump back or forward by sentence or word, tap to pause, and a countdown before you start
- Keyboard shortcuts for tablets and Chromebooks

BRING YOUR OWN READING
- Import TXT, Markdown, PDF, EPUB, DOCX, ODT, RTF and HTML files
- Paste a web address to import an article
- Share text, links or files from other apps into RapidRead, or choose "RapidRead" in the text-selection menu
- Long books split into chapters: jump to any chapter and see the time left in it
- A library that resumes exactly where you left off, plus quick access to recent files

MAKE IT YOURS
- Themes: follow the system, light, dark, black AMOLED, sepia, high contrast and more
- Fonts and font size
- Choose your ORP highlight color and optional guide marks
- Context sentence view to see where a word sits in its sentence
- Focus mode and keep-screen-on while you read
- Reading stats to follow your progress

FOR EVERYONE
- TalkBack labels, large touch targets, a reduced-motion option and haptic feedback
- Works fully offline once a document is imported
- Designed for phones, tablets and foldables, in portrait or landscape

PRIVATE BY DESIGN
No account, no ads, no analytics and no tracking. Your documents, library and settings stay on your device. The only time RapidRead uses the internet is when you ask it to import a web address.

CREDITS
RapidRead is a collaboration: created by GunGreenEyes, who built the original proof of concept and early versions, and developed and published with them by MindAttic LLC.
=====
- Graphics: ask me to attach each asset, one group at a time, in this order: app icon 512 x 512 PNG, feature graphic 1024 x 500 PNG, phone screenshots (2 to 8), 7-inch tablet screenshots, 10-inch tablet screenshots, foldable screenshots. They are in D:\Projects\MindAttic\RapidRead\fastlane\metadata\android\en-US\images\ (icon.png, featureGraphic.png, phoneScreenshots, sevenInchScreenshots, tenInchScreenshots). Upload screenshots in file-name order (01, 02, ...). If a folder is empty, tell me and skip it.
- Save. Then Next > Review step: the AI asset declaration; ask me, then Save.
- Store settings: category Books & Reference (or Productivity if that fits better, ask me), contact email (ask me), website https://github.com/mindattic/RapidRead

STEP 4 - TESTING TRACK (Test and release > Testing > Internal testing)
- Create an internal testing release. Testers: create an email list with the addresses I give you (ask me). Feedback email or URL: https://github.com/mindattic/RapidRead/issues
- Accept Play App Signing (Google manages the app signing key; the bundle is signed with my upload key).
- Ask me to attach the bundle and the mapping file. When processed, check: package name = com.mindattic.rapidread, version code = 1. If either differs, STOP.
- Release name: 1.0.0
- Release notes, wrapped exactly like this:
<en-US>
First release of RapidRead.
- RSVP speed reading from 100 to 1000 WPM with 1 to 5 word chunks and ORP highlight
- Smart Pacing, speed ramp-up and stopword quickening
- Import TXT, Markdown, PDF, EPUB, DOCX, ODT, RTF, HTML and web articles
- Share into RapidRead from other apps
- Library that resumes where you left off
- Themes, fonts, focus mode and accessibility options
- Free, no ads, no account, works offline
</en-US>
- Fix errors (they block); read warnings and tell me about them. Do NOT send for review until I say "go".

STEP 5 - PRODUCTION (only after I say "go" for production)
- If this is an ORGANIZATION account, Production > Create new release can use the same bundle (add it from the library). If Play instead says a closed test with 12 testers for 14 days is required, stop and tell me; I will decide.
- Countries: all. Staged rollout at 20 percent. Do not click Start rollout until I say "go".

WHEN DONE
Give me a table: step, done?, anything waiting on me (files to attach, emails, errors, warnings, content rating result, rejected forms).
````

## What only you can do

- **Attach files** when Chrome asks (bundle, mapping, graphics, screenshots).
- **Content-rating and contact emails**, and tester email addresses.
- **"go"** before anything is sent for review or rolled out.
