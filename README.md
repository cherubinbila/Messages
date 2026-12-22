# Kibaru
<img alt="Logo" src="graphics/icon.webp" width="120" />

**Kibaru** ("the news" in Dioula) is an SMS/MMS app, an independent fork of [Fossify Messages](https://github.com/FossifyOrg/Messages), with extra fixes and features. It is **not** an official Fossify app and is not endorsed by Fossify: please report issues with this fork [here](https://github.com/cherubinbila/Messages/issues), not to Fossify.

### Download
- **F-Droid client** (F-Droid, Droid-ify, Neo Store): add the repository `https://cherubinbila.github.io/fdroid/repo?fingerprint=94243776117109CC2E4D6478CCDA69028620E850596E5B40E8D7633481228E6A` (or scan the QR code on [its page](https://cherubinbila.github.io/fdroid/repo/)), then install Kibaru from it.
- **Obtainium**: add `https://github.com/cherubinbila/Messages`.
- **Manually**: get the signed APK from the [releases page](https://github.com/cherubinbila/Messages/releases).

It installs next to the official app (application id `io.github.cherubinbila.messages`). Set it as your default SMS app to use it.

### What's different from Fossify Messages
- A redrawn Material 3 interface, in light, dark and black themes: grouped bubbles, a rounded message bar, conversation details with a gallery of what was exchanged.
- Lock the app with the phone's own lock or a code of its own, and hide it in recent apps.
- Starred messages, voice messages recorded in the app, undo sending, reactions, reminders.
- Suggested replies under notifications that fit the message ("I'm good, and you?" to "How are you?").
- Every message shows its time, received messages also show when they were sent, and sent messages keep their sent/delivered ticks.
- Failed SMS show why they failed and are resent with a tap.
- Sent SMS no longer shown as failed when they were delivered, and no more messages stuck in "Sending…".
- New messages are shown right away in an open conversation, with a counter on the scroll-to-bottom button.
- Many other fixes (recycle bin, scheduled messages, backups, notifications, dual SIM): see the [changelog](CHANGELOG.md).

### Building
```
git clone --recurse-submodules https://github.com/cherubinbila/Messages.git
```
The fork builds its own copy of Fossify Commons (submodule `commons`, branch `messages-fork`). Requires the Android SDK and JDK 17 or 21.

---

### Screenshots
<div align="center">
<img alt="Conversation list" src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_en-US.png" width="30%">
<img alt="A conversation" src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_en-US.png" width="30%">
<img alt="A conversation in the dark theme" src="fastlane/metadata/android/en-US/images/phoneScreenshots/7_en-US.png" width="30%">
</div>

The names and messages in the screenshots are made up.

Kibaru is built on [Fossify Messages](https://github.com/FossifyOrg/Messages) and keeps its license (GPL-3.0): thanks to the Fossify team for the app this fork starts from.
