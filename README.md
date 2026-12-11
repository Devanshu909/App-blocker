# App Blocker (Android)

Blocks the apps you pick during the hours you set. Example: block Instagram,
YouTube and games every day from 09:00 to 17:00, and at night from 23:00 to 07:00.

* Pick any installed apps to block.
* Add as many block times as you want, each with its own days. Overnight times (22:00 to 07:00) work.
* When you open a blocked app, you get sent home and see a "blocked until …" screen.
* While a block is on, you **can't** remove apps or delete times (you can still add more).
* **Strict mode** (optional): during block times it also blocks the Settings app and
  uninstall screens, so you can't just switch the blocker off.
* Keeps working after you restart the phone.

You don't need Android Studio. GitHub builds the app for you.

---

## Part 1: Put the code on GitHub (about 5 minutes)

1. Unzip `app-blocker.zip` on your laptop. You get a folder called `app-blocker`.
2. Go to <https://github.com/new>.
   * Repository name: `app-blocker`
   * Choose **Private** (or Public, your choice).
   * Do **not** tick "Add a README".
   * Click **Create repository**.
3. On the new empty repo page, click the link **"uploading an existing file"**.
4. Open the `app-blocker` folder on your laptop, select **everything inside it**
   (Ctrl+A), and drag it into the GitHub page.
   * ⚠️ The `.github` folder is hidden on some laptops. It must be uploaded,
     because it tells GitHub how to build the app.
     On Windows: in File Explorer click **View → Show → Hidden items**.
     On Mac: press **Cmd + Shift + .** in Finder.
   * If the folder drag doesn't work, see "Problems" at the bottom.
5. Click **Commit changes**.

## Part 2: Get the app file (APK)

1. In your repo, click the **Actions** tab at the top.
2. You'll see a run called **Build APK** (yellow = building, takes about 3–5 minutes).
   If you see nothing, click **Build APK** on the left, then **Run workflow**.
3. When it turns green ✅, click on it.
4. Scroll down to **Artifacts** and click **AppBlocker-apk**. A zip downloads.
5. Unzip it. Inside is `app-debug.apk`. Send it to your phone
   (WhatsApp to yourself, Google Drive, USB cable, anything).

## Part 3: Install on your Samsung

1. On the phone, tap `app-debug.apk`.
2. If it says installing unknown apps isn't allowed, tap **Settings** and turn on
   **Allow from this source**, then go back and tap **Install**.
3. If Samsung says it was blocked by **Auto Blocker**: go to
   **Settings → Security and privacy → Auto Blocker**, turn it off, install, then
   you can turn it back on.
4. If Google Play Protect warns you, tap **More details → Install anyway**
   (it's warning because the app didn't come from the Play Store; it's your own code).

## Part 4: Give it permissions (important!)

The app shows these steps itself until they're done.

**A. Allow restricted settings** (Android 13+ / One UI 5+ hides this for apps not from Play Store)

1. Settings → **Apps** → **App Blocker**.
2. Tap the **⋮** (three dots, top right) → **Allow restricted settings** → confirm with your PIN/fingerprint.
   (If there's no ⋮ menu, try step B first. When it says "Restricted setting", come back here.)

**B. Turn on the blocker**

1. Open App Blocker and tap **Open Accessibility settings**.
2. Tap **Installed apps** (sometimes called **Downloaded apps**) → **App Blocker** → switch it **On** → **Allow**.

**C. Stop Samsung from killing it**

1. In App Blocker, tap **Allow running in background** → **Allow**.
2. Also: Settings → **Apps** → **App Blocker** → **Battery** → choose **Unrestricted**.
3. And: Settings → **Battery** → **Background usage limits** → turn **off**
   "Put unused apps to sleep" (or make sure App Blocker isn't in "Sleeping apps"/"Deep sleeping apps").

## Part 5: Use it

1. Tap **Choose apps** and tick the apps you want blocked → **Save**.
2. Tap **+ Add block time** → pick the start time → pick the end time → pick days → **Save**.
3. Done. Try opening a blocked app during a block time. You should land on the ⛔ screen.

Want it extra hard to cheat? Tick **Strict mode**. During block times, Settings and
uninstalling get blocked too. (You can still get to everything as soon as the block ends.
Emergency calls always work.)

---

## Updating the app later

Change a file on GitHub (click the file → ✏️ pencil → **Commit changes**).
GitHub builds a new APK automatically (Part 2). Install it over the old one;
your apps and times are kept.

## Problems

| Problem | Fix |
|---|---|
| The Actions run is red ❌ | Click it, then the red step, and copy the error to Claude. |
| No "Build APK" in Actions | The `.github` folder wasn't uploaded. On GitHub click **Add file → Create new file**, name it `.github/workflows/build.yml` and paste the contents of that file from the zip. |
| Folder drag-and-drop didn't keep folders | Use Chrome or Edge, and drag the files *and folders* together, not the outer `app-blocker` folder. |
| App Blocker is greyed out in Accessibility | Do Part 4A (Allow restricted settings). |
| Blocking stops after a while | Do Part 4C again. Check that App Blocker is still **On** in Accessibility. |
| The blocked app opens for a second | Normal. Android tells the blocker right after the app opens, then it kicks you out. |

## How it works (for the curious)

* `BlockerService.kt`: an Accessibility Service. Android tells it whenever a different
  app comes to the front. If that app is blocked and a block time is on, it presses
  Home and opens the blocked screen. It also re-checks every 15 seconds in case a block
  starts while you're already inside an app.
* `Store.kt`: saves your apps and times on the phone, and works out if a block is on now.
* `MainActivity.kt`: the main screen.
* `BlockActivity.kt`: the ⛔ screen.
* `.github/workflows/build.yml`: tells GitHub how to build the APK.
* `app/debug.keystore`: a signing key so updates install over the old version.
  It's a normal throwaway debug key; not secret.
