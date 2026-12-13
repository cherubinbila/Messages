# Messages
<img alt="Logo" src="graphics/icon.webp" width="120" />

An independent fork of [Fossify Messages](https://github.com/FossifyOrg/Messages), with extra fixes and features. It is **not** an official Fossify app and is not endorsed by Fossify: please report issues with this fork [here](https://github.com/cherubinbila/Messages/issues), not to Fossify.

### Download
- **F-Droid client** (F-Droid, Droid-ify, Neo Store): add the repository `https://cherubinbila.github.io/fdroid/repo?fingerprint=94243776117109CC2E4D6478CCDA69028620E850596E5B40E8D7633481228E6A` (or scan the QR code on [its page](https://cherubinbila.github.io/fdroid/repo/)), then install Messages from it.
- **Obtainium**: add `https://github.com/cherubinbila/Messages`.
- **Manually**: get the signed APK from the [releases page](https://github.com/cherubinbila/Messages/releases).

It installs next to the official app (application id `io.github.cherubinbila.messages`). Set it as your default SMS app to use it.

### What's different from Fossify Messages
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

Original description from Fossify Messages:

Fossify Messages is your trusted messaging companion, designed to enhance your messaging experience in various ways.

**📱 STAY CONNECTED WITH EASE:**  
With Fossify Messages, you can effortlessly send SMS and MMS messages to stay connected with your loved ones. Enjoy SMS/MMS based group messaging and express yourself with photos, emojis, and quick greetings.

**🚫 BLOCK UNWANTED MESSAGES:**  
Take control of your messaging experience with a robust blocking feature, easily preventing unwanted messages, even from unknown contacts. You can also export and import blocked numbers for hassle-free backup. Additionally, customize your experience by preventing messages with specific words or phrases from reaching your inbox.

**🔒 EFFORTLESS SMS BACKUP:**  
Say goodbye to worries about losing important messages. Fossify Messages offers convenient SMS backup functionality by allowing you to export and import your messages. This feature ensures that you can easily switch devices without losing your valuable conversations.

**🚀 LIGHTNING-FAST AND LIGHTWEIGHT:**  
Despite its powerful features, Fossify Messages boasts a remarkably small app size, making it quick and easy to download and install. Experience speed and efficiency while enjoying the peace of mind that comes with SMS backup.

**🔐 ENHANCED PRIVACY:**  
Customize what appears on your lock screen for added privacy. Choose to display only the sender, message content, or nothing at all. Your messages are in your control.

**🔍 EFFICIENT MESSAGE SEARCH:**  
Say goodbye to endless scrolling through conversations. Fossify Messages simplifies message retrieval with a quick and efficient search feature. Find what you need, when you need it.

**🌈 MODERN DESIGN & USER-FRIENDLY INTERFACE:**  
Enjoy a clean, modern design with a user-friendly interface. The app features a material design and a dark theme option, providing a visually appealing and comfortable user experience.

**🌐 OPEN-SOURCE TRANSPARENCY:**  
Your privacy is a top priority. Fossify Messages operates without requiring an internet connection, guaranteeing message security and stability. Our app is completely free of ads and does not request unnecessary permissions. Moreover, it is fully open-source, providing you with peace of mind, as you have access to the source code for security and privacy audits.

Make the switch to Fossify Messages and experience messaging the way it should be – private, efficient, and user-friendly. Download now and join our community committed to safeguarding your messaging experience.

➡️ Explore the Fossify apps: https://www.fossify.org<br>
➡️ Open-Source Code: https://www.github.com/FossifyOrg<br>
➡️ Join the community on Reddit: https://www.reddit.com/r/Fossify<br>
➡️ Connect on Telegram: https://t.me/Fossify

<div align="center">
<img alt="App image" src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_en-US.png" width="30%">
<img alt="App image" src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_en-US.png" width="30%">
<img alt="App image" src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_en-US.png" width="30%">
</div>

