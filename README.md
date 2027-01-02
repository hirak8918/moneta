# Moneta

[Explore the monthly plan](https://hirak8918.github.io/moneta/) · [Download Moneta 1.3 for Android](https://github.com/hirak8918/moneta/releases/download/v1.3/Moneta-1.3.apk)

Moneta is an offline Android tracker for the 365-day savings challenge. Set aside one amount each day, check it off and track progress toward **66,795** in your chosen currency. You keep the money wherever you choose. Moneta stores the checkmarks on your device.

<p>
  <img src="docs/today.png" width="280" alt="Today’s savings amount and progress toward the annual goal">
  <img src="docs/plan.png" width="280" alt="Viewing a day’s amount in the activity calendar">
</p>

The screenshots and examples use Indian rupees and sample deposits.

## Choose a currency

Open **Settings → Currency** to choose Indian rupees (₹ INR), US dollars ($ USD), euros (€ EUR), British pounds (£ GBP) or Japanese yen (¥ JPY). The default is INR.

Changing currency updates the dashboard, calendar and daily reminders. Your checkmarks and amounts stay the same. For example, switching from INR to USD displays ₹365 as $365. Moneta uses whole units and applies no exchange rate.

## How the challenge works

The classic challenge starts with ₹1 on January 1 and adds ₹1 each day. In a regular year, that puts ₹10,850 in December alone.

Moneta uses every amount from ₹1 to ₹365 once. It pairs each small amount with a large one so that every two days total ₹366. The first three pairs are ₹1 and ₹365, ₹53 and ₹313, then ₹105 and ₹261. The last 26 pairs stay close to the daily average, and the final day is ₹183.

In 2027, December comes to **₹5,673**, with daily amounts between ₹168 and ₹198. The challenge always lasts 365 days from January 1, so in leap years it includes February 29 and ends on December 30.

## Using Moneta

1. Set aside today’s amount and mark it saved.
2. Tap any day in the monthly grid to preview its amount, record a past deposit or undo a checkmark. Deeper greens show larger saved amounts.
3. In Settings, turn on **Daily reminder** and choose a time. Allow notifications when prompted. Moneta skips days you’ve checked off.
4. Use **Sound & vibration** to adjust alerts. On supported phones, **Allow precise timing** opens Android’s alarm settings. Without access, Android may delay the reminder.
5. When the year changes, review the old ledger before starting the new challenge. Confirming the new year replaces the old checkmarks.

If you force-stop Moneta in Android settings, reopen it to resume reminders.

After you record a deposit, Settings offers a link to star Moneta on GitHub. “Star later” waits for three more days of use. “No thanks” dismisses the invitation permanently.

## Back up and restore savings

Go to **Settings → Back up** and save the `.moneta` file in **Downloads**. Wait for **Backup verified** and check the year, saved days and total. The file contains your challenge date, currency and checkmarks in an unencrypted format. Keep it private.

On the destination installation, choose **Settings → Restore**, select the file, review the totals and confirm. Restoring replaces the current savings record and brings over the currency from the backup. Reminders are configured separately on each installation.

### Switching from a debug build

1. Update the installed debug app in place with Moneta 1.3 signed with the same debug key. If Android rejects the update, keep the original app installed.
2. Make a verified backup as described above. Check that you can select the saved file under **Restore**, review the preview and tap **Cancel**.
3. Only then uninstall the debug app. Uninstalling removes its private savings record.
4. Install the signed public release, restore the file and check your dashboard.

## Build and run

Use JDK 17, Android SDK Platform 37 and a phone or emulator running Android 8.0 (API 26) or newer. Open the project in Android Studio and run the `app` configuration, or set `ANDROID_HOME` to your SDK directory and use the included Gradle wrapper.

```sh
git clone https://github.com/hirak8918/moneta.git
cd moneta
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:installDebug
```

On Windows, use `.\gradlew.bat` in place of `./gradlew`. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Contributing

For a bug report, include the Android version and steps to reproduce it. Use sample data in screenshots. For a code change, fork the repository, create a branch, run the tests above and open a pull request describing what changed and how you tested it.

## License

Moneta’s source code is available under the [MIT License](LICENSE). Space Grotesk is distributed under the [SIL Open Font License](docs/SpaceGrotesk-OFL.txt). Third-party artwork belongs to its respective owners.
