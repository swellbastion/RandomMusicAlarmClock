# Random Music Alarm Clock

Native Android app written in Java.

The app lets a user import a `.zip` file containing MP3 files, choose any number of 24-hour alarm times, and then plays one randomly selected MP3 on loop for five minutes whenever an alarm fires. Alarm times repeat daily.

## Build

Open this folder in Android Studio and let it sync the Gradle project. The project uses:

- Android Gradle Plugin 8.5.2
- Compile SDK 35
- Min SDK 23
- Java source code only, no AndroidX dependency

This workspace does not currently include an Android SDK or Gradle installation, so I could not run a local build here.

## Notes

- Imported MP3 files are copied into the app's private storage.
- Importing a new ZIP replaces the previous MP3 collection.
- On Android 12 and newer, reliable exact alarms require the user to grant the app exact alarm permission from system settings.
- On Android 13 and newer, the app requests notification permission so foreground alarm playback can show properly.
