PAVILION – ANDROID APP
======================

Your scorer page is in app/src/main/assets/index.html. To update the app later,
replace that file and build again.

OPTION A - Build on GitHub (no software to install on your PC besides GitHub Desktop)
1. Create a free account at github.com and make a new EMPTY repository.
2. Unzip this file. Do NOT upload the zip itself.
3. Install GitHub Desktop, sign in, and use File > Clone repository to copy
   your new repository to your computer.
4. Copy everything from inside the unzipped folder (including the hidden
   ".github" folder) into the cloned repository folder, so that "app",
   "gradle", ".github", "build.gradle", "settings.gradle" and "gradlew"
   sit at the top level of the repository, not inside another folder.
5. In GitHub Desktop, write a summary, click "Commit to main", then
   "Push origin".
6. Open the repository's "Actions" tab. The "Build APK" job starts by itself.
   If it doesn't, choose it and click "Run workflow".
7. When it shows a green tick (about 3-5 minutes), open the run and download
   "Pavilion-apk" at the bottom. Unzip it to get app-debug.apk.

OPTION B – Build with Android Studio
1. Install Android Studio (developer.android.com/studio).
2. File > Open and pick this Pavilion folder. Let it finish syncing.
3. Build > Build App Bundle(s) / APK(s) > Build APK(s).
4. Click "locate" in the popup to find app-debug.apk.

INSTALLING ON YOUR PHONE
- Copy app-debug.apk to the phone (USB, Google Drive, email…) and tap it.
- Android will ask you to allow installs from that source. Allow it once.
- Play Protect may warn that the app is from an unknown developer. Choose
  "Install anyway". That warning is normal for apps you build yourself.

NOTES
- Matches are saved on the phone and survive closing the app. Uninstalling
  the app deletes them, so use Matches > Backup first.
- Matches saved in your PC browser don't move over by themselves. Use
  "Show backup" on the PC, then paste that text into "Restore from text"
  in the app.
- The app works offline. With no internet it uses the phone's standard font
  instead of Barlow.


TV SCOREBOARD (Samsung DeX)
Recommended: browser link (works even while the scorer is open on the phone)
- Plug your phone into the TV so Samsung DeX starts.
- In Pavilion on the phone, tap "TV link (browser)" to see the address.
- On the DeX screen, open Chrome or Samsung Internet and go to http://localhost:8080
  (use the address shown in the app if it differs). Press F11 for full screen.
- Score on the phone. The TV updates after every ball. Keep Pavilion open on the phone.
- A TV or other device on the same Wi-Fi can use the Wi-Fi address shown in the app.
Alternative: the "Pavilion Scoreboard" app icon / "Open scoreboard (TV)" button.
