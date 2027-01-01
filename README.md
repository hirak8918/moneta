# Moneta

Moneta is an offline Android tracker for the 365-day rupee savings challenge. Set aside one amount each day, check it off and see how much of the **₹66,795** goal you’ve saved. You keep the money wherever you choose. Moneta stores the checkmarks on your device.

<p>
  <img src="docs/today.png" width="280" alt="Today’s savings amount and progress toward the annual goal">
  <img src="docs/plan.png" width="280" alt="Monthly plan showing dates and scheduled savings">
</p>

## How the challenge works

The classic challenge starts with ₹1 on January 1 and adds ₹1 each day. In a regular year, that puts ₹10,850 in December alone.

Moneta uses every amount from ₹1 to ₹365 once. It pairs each small amount with a large one so that every two days total ₹366. The first three pairs are ₹1 and ₹365, ₹53 and ₹313, then ₹105 and ₹261. The last 26 pairs stay close to the daily average, and the final day is ₹183.

In 2027, December comes to **₹5,673**, with daily amounts between ₹168 and ₹198. The challenge always lasts 365 days from January 1, so in leap years it includes February 29 and ends on December 30.

## Using Moneta

1. Set aside today’s amount and mark it saved.
2. Browse the monthly plan to see upcoming amounts, record past savings or undo a checkmark.
3. To get a reminder when today’s amount is still unchecked, open Settings, enable reminders and choose a time. Allow notifications if Android asks. Android’s battery controls can delay delivery.
4. When the year changes, review the old ledger before starting the new challenge. Confirming the new year replaces the old checkmarks.

Progress stays on this device. Clearing app data or uninstalling Moneta removes the local record. If you force-stop Moneta in Android settings, reopen it to resume reminders.

After you record a deposit, Settings offers a link to star Moneta on GitHub. “Star later” waits for three more days of use. “No thanks” dismisses the invitation permanently.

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

Moneta’s source code is available under the [MIT License](LICENSE). Third-party artwork belongs to its respective owners.
