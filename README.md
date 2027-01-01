# Scoop

A news app for Android in the manner of Google News, in Material You, written in Kotlin with Jetpack Compose and
Material 3 Expressive. The stories come straight from the publishers' own feeds and open without ads. No accounts, no
tracking, no keys, no server.

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="32%" alt="For you: a numbered briefing of the biggest stories, then picks">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" width="32%" alt="Headlines by section, with other publishers' stories under the first and a button for full coverage">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg" width="32%" alt="A story in the reader, as text without ads">
</p>
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/sevenInchScreenshots/1.jpg" width="72%" alt="An unfolded phone with the list on the left and the story on the right">
</p>

The pictures are from the screen tests, so the headlines in them are made up.

## News

- **For you**: the five biggest stories, news from your town, a shelf of science and technology, and picks that learn from what you open, read to the end, like and dislike. Every section gets its room, so a day full of politics does not push out the rest.
- **Your briefing in sentences**: if [Tritomite](https://github.com/L0GIC0L/Tritomite) with its language model is on the phone, it sums up each of the biggest stories in about two sentences once a day, and puts stories about the same event together. Names and numbers that are not in the reports are thrown out. It all happens on the phone. Once a week it does the same for each topic you follow. Without Tritomite the briefing is headlines alone. The briefings of the last seven days stay to look back at.
- **Headlines**: top stories, U.S., world, business, technology, Linux, science, health, sports and entertainment.
- **Full coverage**: stories about the same thing are put together, and one touch shows all publishers' versions.
- **Following**: topics, places and publishers of your choice, in your order, with what is new since the last visit and a bell for each. **Saved**: read later without a connection, a history, and a search through the whole text of both.
- About fifty publishers, eight of them on Linux and open source, to switch on or off, any RSS or Atom feed besides, and OPML files from other readers.
- Search across the web's news.
- Hide a subject by its words, or a publisher altogether.
- A story without a picture, or with a broken or tiny one, gets one drawn on the phone.

## Without ads

- The **reader** takes the text and the pictures out of a page and leaves everything else. Letters, spacing and paper are up to you, and it reads stories aloud with the voice of your phone. The briefing, or everything you saved, is **read one story after the other**, also with the screen off, with buttons on the lock screen and on headphones. A story opens where you left it, and a touch on a picture brings it closer.
- **Web** shows the page itself. What [EasyList and EasyPrivacy](https://easylist.to/) name is stopped before it is fetched, the gaps are closed, and cookie notices are hidden without agreeing to them. The shield counts what was stopped and lets a site's ads back in.
- The lists come with the app and renew themselves every few days.
- Share a link from any other app to Scoop to read it the same way.

Pages for subscribers stay closed: the app blocks ads, it does not open paywalls.

## In the background

Updates every 30 minutes to 6 hours, stories kept for reading offline, widgets with the headlines or the biggest story and its picture, and three kinds of
notifications: a daily briefing, big news, and what you follow. Each is off until you switch it on, and quiet hours are kept.

## Privacy

The app asks the publishers for their feeds, pages and pictures, Bing News (or Google News, if that has nothing) for what
you search or follow, and easylist.to for the filter lists. Nobody else. What it learns about your taste stays on the phone. So does what the language model in Tritomite reads and writes; for
the briefing, Scoop fetches the articles behind the biggest stories of the day and of your topics, as it does when you open them.

What comes next is in the [roadmap](ROADMAP.md).

## Building

JDK 21 and the Android SDK (platform 37.1) are all it takes.

```
./gradlew testDebugUnitTest lintDebug
./gradlew assembleRelease -PdebugSigned
```

The second line leaves an APK that can be installed right away in `app/build/outputs/apk/release/`. Without `-PdebugSigned`
it is left unsigned. `-PidSuffix=.test` makes a copy that installs beside the released one; it finds the test build of Tritomite if the same debug key signed both. `scripts/feeds.py` asks every feed of the catalog whether it still answers, and `scripts/filters.py`
renews the lists that come with the app.

To release, raise `versionCode` and `versionName` in `app/build.gradle.kts` and write what is new to
`fastlane/metadata/android/en-US/changelogs/(versionCode).txt`. Once that is in `main`, the workflow Release tests, builds,
signs and publishes it. It needs the signing key in Base64 as the secret `RELEASE_KEY`; without it, nothing is published.

## License

[GNU General Public License 3](LICENSE). The look, the motion and the settings come from
[Material Radar](https://github.com/L0GIC0L/material-radar), and the way pages go back from [FileFold](https://github.com/L0GIC0L/filefold). The folder `tritomite` is a copy of `client` from [Tritomite](https://github.com/L0GIC0L/Tritomite). EasyList and EasyPrivacy are © their authors, under GPL 3 or CC BY-SA 3.0.
