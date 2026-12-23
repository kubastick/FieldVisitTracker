# Running the app

Open the project in Android Studio and press **Run**, or, with a device or emulator (Android 8.0+)
connected:

```bash
./gradlew installDebug
```

Then open the app from the launcher.

# Known gap

A customer's visit summary can't be shared once it is longer than 100,000 characters (about 1,900 typical visits), because Android limits how much text one app can pass to another; the app shows an error message instead.

# Automated test for a risk I choose

The risk: a shared visit summary with wrong minutes, mangled customer or job names, or another customer's visits in it.

I chose this flow because the customer can be billed from that summary. An invalid bill would be very destructive: the customer is charged the wrong amount or sees someone else's visits, we lose their trust, and the mistake is hard to take back once the summary has been sent.

[ShareVisitsEndToEndTest.kt](app/src/androidTest/java/localhost/company/myapplication/ShareVisitsEndToEndTest.kt) is the end-to-end test. It records visits for two customers in the app, one of them with a break, shares one customer's summary and checks the whole text handed to Android's Share menu.
