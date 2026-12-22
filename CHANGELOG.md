# Changelog
All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.15.1] - 2026-12-22
### Changed
- Libraries brought up to date: Kotlin 2.5, Compose 1.13 and Material 3 1.5, Android Gradle plugin 9.5.3 and Gradle 9.9.4, compiled against Android 37.2 (still targeting Android 16)

### Fixed
- The fallback names on attachment cards ("Attachment", "Unknown") follow a change of the app's language at once

## [1.15.0] - 2026-12-22
### Changed
- The app is now called **Kibaru** ("the news" in Dioula), with its own icon, two speech bubbles answering each other, and an earth ochre as its color; it no longer shares Fossify Messages' name and look. The application id stays the same: it updates over the previous version with nothing lost
- Ochre is the default main color, and the first one offered in "Colors and theme"; the app icon's ochre takes the place of the green
- New screenshots and banner for the app's listing and the README

### Fixed
- Choosing the app icon's color works: it showed an error and kept the old icon
- The button down to the last message no longer stays on screen in a conversation short enough to fit

## [1.14.2] - 2026-12-22
### Fixed
- The names under the buttons of the attachment panel ("+") are readable in dark themes again, with a softer line above the panel and no scrollbar flashing as it opens
- Text and icons drawn outside a card or a bar take the theme's text color instead of black, so none is lost on dark pages

## [1.14.1] - 2026-12-18
### Security
- A contact card received in a message no longer loads a photo from a link it names: only a photo inside the card is shown, so its sender cannot tell when and from where the message was seen

## [1.14.0] - 2026-12-17
### Added
- Star messages to find them again in the new "Starred messages" screen of the main menu; a ★ marks them in the conversation
- Record voice messages right in the app: "Record audio" now opens a recorder that stays under the MMS size limit, and the recording can be played back before sending
- Save SMS (on by default): the few characters that cut an SMS from 160 to 70 characters, such as ’, « », œ, ê, ç or the special spaces keyboards add before "?", are replaced when that makes the message fit in fewer SMS; é, è, à and ù are kept
- Undo sending: after "Send", a bar counts down for 5 seconds with an "Undo" button that puts the message back in the input; the delay can be set to 3 or 10 seconds or turned off in the settings, and leaving the conversation sends at once
- Take back a reaction you sent: the reaction picker highlights yours, and tapping it again or "Remove my reaction" sends the removal
- Settings home with categories as cards, each setting with a short name and a plain explanation, and a search over every setting
- "Colors and theme": a live preview of the bubbles, Light, Dark, Black and System themes, the main color from swatches or any color, the wallpaper's colors on Android 12 and later, custom text and page colors, the app icon's color and the font, all applied at once
- Lock the app with the phone's own lock (fingerprint, face or the phone's code) or with a code of its own (4 to 8 digits) with the fingerprint as a shortcut; a delay before locking again; hide the app in recent apps and screenshots
- Quick replies can be dragged by their handle to change their order
- Search results are sorted newest first
- Conversation details redrawn: the SIM and operator under the name, quick actions (call, contact, search, mute; add and rename for a group), the photos, videos, files, contacts and links exchanged with a gallery, the conversation's favorites and scheduled messages, and block or delete apart in red
- Long-press the number in the conversation details to copy it
- Suggested replies under a notification fit the message: "I'm good, and you?" to "How are you?", yes or no to a closed question, "I'll let you know" to an open one; none for a message that asks nothing

### Changed
- The whole interface is redrawn with Material 3: conversation list with pinned and recent sections, round search and an extended "New message" button; conversation with grouped bubbles, the time and ticks inside the bubble, dates in pills, a rounded message bar on the page's own background and the SIM with its operator at the top; search in a conversation as one pill with the match count, the arrows, and in red when nothing is found; every other screen and dialog in the same style, in light and dark themes
- Attachments show as rounded cards (files, contacts with their photo, voice messages with a play button and a position to drag), and the attachment panel as soft tiles
- Message notifications show two buttons: Reply or Copy code, then Mark as read (Delete for senders that cannot be answered); "Remind me later" stays in the conversation's menu
- The pattern lock is gone; an older code lock keeps working, a pattern becomes the phone's lock

### Security
- The app's code is stored as a salted PBKDF2 digest instead of SHA-1, compared in constant time; wrong codes lead to pauses that double (from 30 seconds up to an hour), kept across restarts and clock changes
- The fingerprint shortcut stops working when a fingerprint or face is added to the phone, until the code is typed
- The lock's data is left out of Android backups and device transfers
- A font file's name can no longer point outside the app's fonts folder

### Fixed
- Contact photo shown again on contact cards received in a message
- The last message no longer hides under the message bar
- Duplicate suggestions in "New conversation" for people with several numbers

## [1.13.0] - 2026-12-14
### Added
- "Remind me later" on a message or its notification: in 1 hour, in 3 hours, this evening or tomorrow morning
- Search in a conversation, through its whole history, ignoring case and accents, with the matches highlighted
- Failed SMS are sent again by themselves when the network is back, up to 5 times within a day (can be turned off in the settings)
- Quotes of swipe replies are shown as a quote block; touching one scrolls to the quoted message
- React to a message with an emoji, sent the way iPhones and Google Messages show as a reaction
- Mute the notifications of a conversation for 1 hour, 8 hours, 1 week or until turned back on

## [1.12.0] - 2026-12-13
### Added
- Blocked messages are kept in a new Spam folder for 30 days, from where they can be restored ([#59])
- The SMS service center can be set for each SIM in the settings, with each SIM's number shown in the list
- A "Copy code" button on the notification of verification messages, and in the menu of a selected message
- Phone numbers in messages can be tapped to call, text or copy them
- A long press on a link or e-mail address opens, copies or shares it
- Automatic backups of all messages to a chosen folder, every day or every week
- Reactions sent as text, such as iPhone tapbacks ("Liked “…”"), are shown as emojis under the message they react to
- Messages made of 1 to 3 emojis are shown larger, without a bubble
- Swipe a conversation to archive, delete or mark it read, with "Undo"; the action of each direction is chosen in the settings
- Swipe a message to the right to reply to it with a quote
- Quick replies: ready-made answers from a button next to the input and under the reply field of notifications, managed in the settings. Replies fitting the received message come first (yes/no for a question, "On my way" for "Where are you?"), then the most used ones

## [1.11.0] - 2026-12-13
### Added
- Added a badge with the number of new messages to the scroll-to-bottom button
- Received messages show when they were sent if it differs from when they arrived ([#56])

### Changed
- Independent fork of Fossify Messages, published under its own application id (io.github.cherubinbila.messages)
- Every message now shows its time, and sent messages keep their sent/delivered ticks
- Failed SMS now show the reason they were not sent

### Fixed
- Fixed "Mark as unread" showing the whole conversation as unread messages in the unread count
- Fixed "Respond via message" sending to a wrong address for mmsto: links and ignoring multiple recipients
- Fixed "Send now" on a scheduled message sending and clearing the message being composed
- Fixed "Touch to retry" not resending failed SMS ([#770])
- Fixed a blank blocked keyword silently blocking all incoming messages
- Fixed a conversation shortcut sometimes closing right after opening
- Fixed a crash on receiving a malformed SMS
- Fixed a crash when an incoming MMS has no readable sender
- Fixed a crash when attaching a very large photo
- Fixed a crash when renaming a conversation that no longer exists from its details
- Fixed a crash when sharing content without a usable attachment to the app
- Fixed a failed long SMS showing one error notification per part
- Fixed a possible crash when renaming a conversation from the conversation list
- Fixed app freezing while importing large message backups
- Fixed attachments and camera captures being lost when the conversation screen is recreated ([#114])
- Fixed attachments removed while being compressed still being sent
- Fixed contact lookups leaking database cursors on received and failed messages
- Fixed conversation preview showing an older SMS instead of the latest MMS
- Fixed conversation staying on a temporary thread after sending its only scheduled message
- Fixed conversations jumping back and dropping older messages when a message is sent or received
- Fixed Delete in a notification showing several messages deleting only the newest one
- Fixed deleted messages reappearing after disabling the recycle bin
- Fixed deleting or recycling an SMS also affecting an unrelated MMS that had the same internal id
- Fixed group messages sent as individual SMS being shown as delivered before they were sent
- Fixed group MMS being restored into one-to-one conversations
- Fixed incoming messages being marked as read while the conversation is in the background ([#927])
- Fixed messages missing from exports when a message has no address
- Fixed messages moved to the recycle bin reappearing when scrolling up in a conversation
- Fixed messages possibly being sent with the previously used SIM card
- Fixed messages sometimes staying in "Sending…" forever
- Fixed MMS attachments not loading when a part has no content type
- Fixed MMS sent together being merged into one and attachments being duplicated when importing
- Fixed new messages not being shown in an open conversation until scrolling ([#123])
- Fixed quick reply from group conversation notifications being sent only to the sender ([#744])
- Fixed replies from notifications being sent from the wrong SIM
- Fixed running out of memory when exporting or importing many MMS ([#285], [#967])
- Fixed scheduled messages being deleted without being sent
- Fixed scheduled messages failing to send a picked or shared attachment
- Fixed scheduled messages getting lost when sending them fails
- Fixed search showing messages that are in the recycle bin
- Fixed sent SMS sometimes shown as failed even though they were delivered ([#220])
- Fixed the SIM selector keeping a SIM that was removed or disabled while a conversation was open
- Fixed wrong conversation dates and sent dates after importing XML backups

## [1.10.3] - 2026-11-09
### Changed
- Updated translations

## [1.10.2] - 2026-10-21
### Changed
- Updated translations

## [1.10.1] - 2026-10-10
### Changed
- Updated translations

### Fixed
- Fixed startup crash on Android 11 and below

## [1.10.0] - 2026-10-10
### Added
- Added inline audio player for MMS attachments ([#261])

### Changed
- Improved error messages when a message fails to send ([#315])
- Updated translations

### Fixed
- Fixed exposed action receivers for security ([#834])
- Fixed group message creation on Xiaomi devices ([#41])
- Fixed incorrect SMS/MMS deletion from notifications in rare cases
- Fixed MMS images stuck on "Sending" when sent together ([#185])
- Partially fixed MMS image sending failures ([#45])

## [1.9.1] - 2026-07-19
### Changed
- Updated translations

### Fixed
- Fixed missing private contact names in message list and threads ([#829])

## [1.9.0] - 2026-07-12
### Added
- Added a group message format choice on the first group send ([#52])

### Changed
- Updated translations

### Fixed
- Partially fixed issue with sending MMS images ([#45])
- Fixed slow loading of the conversation list ([#234])

## [1.8.1] - 2026-07-09
### Changed
- Updated translations

### Fixed
- Fixed messages being sent to the wrong contact ([#615])
- Fixed incomplete message exports ([#713])
- Fixed crash when viewing older messages
- Other stability improvements

## [1.8.0] - 2026-01-30
### Added
- Added support for custom fonts
- Added "Copy number to clipboard" option inside chat overflow menu ([#651])

### Changed
- Improved multi-message copy formatting with timestamps and sender names
- Updated translations

### Fixed
- Fixed missing notifications in some cases ([#159])
- Fixed incorrect blocking of MMS messages in some rare cases ([#644])
- Fixed issue with importing alphanumeric blocked numbers ([#282])
- Fixed issue where scheduled messages were not sent after a reboot or app updates ([#641])

## [1.7.0] - 2025-12-16
### Added
- Ability to select and copy multiple text messages at once ([#600])

### Changed
- Updated translations

### Deprecated
- Deprecated the recycle bin feature ([#290])

### Fixed
- Fixed new conversation shortcut ([#416])
- Fixed blocking MMS messages from unknown numbers ([#610])

## [1.6.0] - 2025-10-29
### Changed
- Compatibility updates for Android 15 & 16
- Calling now works directly without launching dialpad ([#562])
- Search bar is now pinned to the top when scrolling
- Updated translations

### Fixed
- Fixed freezing when sending messages ([#574])

## [1.5.0] - 2025-10-18
### Added
- Unread badge count for conversations ([#177])

### Changed
- Optimized loading messages in conversations ([#234])
- Updated conversation item design to be more compact ([#376])
- Pin/unpin actions now always show as action buttons in the menu ([#561])
- Updated translations

### Fixed
- Fixed position reset when opening attachments in conversations ([#82])
- Fixed automatic scroll to searched message in conversations ([#350])
- Fixed non-standard text and avatar sizes in list items
- Fixed "Mark as read" not working in some cases ([#264])

## [1.4.0] - 2025-10-12
### Added
- Ability to save multiple attachments ([#75])
- Ability to select numbers that aren't starred when starting a new conversation ([#153])

### Changed
- Reordered menu options throughout the app
- Updated translations

### Fixed
- Fixed keyword blocking for MMS messages ([#99])
- Fixed contact number selection when adding members to a group ([#456])
- Fixed a glitch in pattern lock after incorrect attempts
- Fixed disabled send button when sending images without text ([#165])

## [1.3.0] - 2025-09-09
### Added
- Option to keep conversations archived ([#334])

### Changed
- Updated translations

## [1.2.3] - 2025-08-21
### Changed
- Updated translations

### Fixed
- Fixed stale/missing notification badge on some devices

## [1.2.2] - 2025-08-01
### Changed
- Updated translations

### Fixed
- Fixed inability to view messages when there is no SIM card ([#461])

## [1.2.1] - 2025-06-17
### Changed
- Preference category labels now use sentence case
- Updated translations

## [1.2.0] - 2025-06-04
### Added
- Conversation shortcuts ([#209])

### Changed
- Updated translations

## [1.1.7] - 2025-04-01
### Changed
- Added more translations

### Fixed
- Fixed incorrect cursor position when reopening the app ([#349])
- Fixed scrolling issue on conversation details screen ([#359])

## [1.1.6] - 2025-03-24
### Changed
- Other minor fixes and improvements
- Added more translations

### Removed
- Removed storage permission requirement ([#309])

### Fixed
- Fixed crash when viewing messages
- Fixes incorrect author name in group messages ([#180])

## [1.1.5] - 2025-02-02
### Changed
- Added more translations

### Fixed
- Fixed issue with third party intents ([#294])
- Fixed toast error when receiving MMS messages ([#287])
- Fixed RTL layout issue in threads ([#279])

## [1.1.4] - 2025-01-23
### Changed
- Added more translations

### Fixed
- Fixed issue with forwarding messages ([#288])

## [1.1.3] - 2025-01-05
### Changed
- Added more translations

### Fixed
- Fixed issues with conversation date update ([#225], [#274])

## [1.1.2] - 2025-01-05
### Changed
- Added more translations

### Fixed
- Fixed issues with conversation date update ([#225], [#274])

## [1.1.1] - 2025-01-04
### Changed
- Improved third party SMS/MMS intent parsing ([#217], [#243])
- Modified short code check to exclude emails ([#115])
- Other minor bug fixes and improvements
- Added more translations

### Fixed
- Fixed issue with messages draft deletion ([#13])
- Fixed multiple toast errors for MMS messages ([#70], [#262])
- Fixed some layout issues in message thread ([#135])

## [1.1.0] - 2024-12-27
### Changed
- Replaced checkboxes with switches
- Improved app lock logic and interface
- Other minor bug fixes and improvements
- Added more translations

### Removed
- Removed support for Android 7 and older versions

### Fixed
- Fixed various issues related to importing/exporting messages
- Fixed keyword blocking for MMS messages
- Fixed issue with messages draft deletion

## [1.0.1] - 2024-02-09
### Changed
- Minor bug fixes and improvements
- Added some translations

## [1.0.0] - 2024-01-24
### Added
- Initial release

[#13]: https://github.com/FossifyOrg/Messages/issues/13
[#41]: https://github.com/FossifyOrg/Messages/issues/41
[#45]: https://github.com/FossifyOrg/Messages/issues/45
[#52]: https://github.com/FossifyOrg/Messages/issues/52
[#56]: https://github.com/FossifyOrg/Messages/issues/56
[#59]: https://github.com/FossifyOrg/Messages/issues/59
[#70]: https://github.com/FossifyOrg/Messages/issues/70
[#75]: https://github.com/FossifyOrg/Messages/issues/75
[#82]: https://github.com/FossifyOrg/Messages/issues/82
[#99]: https://github.com/FossifyOrg/Messages/issues/99
[#114]: https://github.com/FossifyOrg/Messages/issues/114
[#115]: https://github.com/FossifyOrg/Messages/issues/115
[#123]: https://github.com/FossifyOrg/Messages/issues/123
[#135]: https://github.com/FossifyOrg/Messages/issues/135
[#153]: https://github.com/FossifyOrg/Messages/issues/153
[#159]: https://github.com/FossifyOrg/Messages/issues/159
[#165]: https://github.com/FossifyOrg/Messages/issues/165
[#177]: https://github.com/FossifyOrg/Messages/issues/177
[#180]: https://github.com/FossifyOrg/Messages/issues/180
[#185]: https://github.com/FossifyOrg/Messages/issues/185
[#209]: https://github.com/FossifyOrg/Messages/issues/209
[#217]: https://github.com/FossifyOrg/Messages/issues/217
[#220]: https://github.com/FossifyOrg/Messages/issues/220
[#225]: https://github.com/FossifyOrg/Messages/issues/225
[#234]: https://github.com/FossifyOrg/Messages/issues/234
[#243]: https://github.com/FossifyOrg/Messages/issues/243
[#261]: https://github.com/FossifyOrg/Messages/issues/261
[#262]: https://github.com/FossifyOrg/Messages/issues/262
[#264]: https://github.com/FossifyOrg/Messages/issues/264
[#274]: https://github.com/FossifyOrg/Messages/issues/274
[#279]: https://github.com/FossifyOrg/Messages/issues/279
[#282]: https://github.com/FossifyOrg/Messages/issues/282
[#285]: https://github.com/FossifyOrg/Messages/issues/285
[#287]: https://github.com/FossifyOrg/Messages/issues/287
[#288]: https://github.com/FossifyOrg/Messages/issues/288
[#290]: https://github.com/FossifyOrg/Messages/issues/290
[#294]: https://github.com/FossifyOrg/Messages/issues/294
[#309]: https://github.com/FossifyOrg/Messages/issues/309
[#315]: https://github.com/FossifyOrg/Messages/issues/315
[#334]: https://github.com/FossifyOrg/Messages/issues/334
[#349]: https://github.com/FossifyOrg/Messages/issues/349
[#350]: https://github.com/FossifyOrg/Messages/issues/350
[#359]: https://github.com/FossifyOrg/Messages/issues/359
[#376]: https://github.com/FossifyOrg/Messages/issues/376
[#416]: https://github.com/FossifyOrg/Messages/issues/416
[#456]: https://github.com/FossifyOrg/Messages/issues/456
[#461]: https://github.com/FossifyOrg/Messages/issues/461
[#561]: https://github.com/FossifyOrg/Messages/issues/561
[#562]: https://github.com/FossifyOrg/Messages/issues/562
[#574]: https://github.com/FossifyOrg/Messages/issues/574
[#600]: https://github.com/FossifyOrg/Messages/issues/600
[#610]: https://github.com/FossifyOrg/Messages/issues/610
[#615]: https://github.com/FossifyOrg/Messages/issues/615
[#641]: https://github.com/FossifyOrg/Messages/issues/641
[#644]: https://github.com/FossifyOrg/Messages/issues/644
[#651]: https://github.com/FossifyOrg/Messages/issues/651
[#713]: https://github.com/FossifyOrg/Messages/issues/713
[#744]: https://github.com/FossifyOrg/Messages/issues/744
[#770]: https://github.com/FossifyOrg/Messages/issues/770
[#829]: https://github.com/FossifyOrg/Messages/issues/829
[#834]: https://github.com/FossifyOrg/Messages/issues/834
[#927]: https://github.com/FossifyOrg/Messages/issues/927
[#967]: https://github.com/FossifyOrg/Messages/issues/967

[Unreleased]: https://github.com/cherubinbila/Messages/compare/1.15.1...HEAD
[1.15.1]: https://github.com/cherubinbila/Messages/compare/1.15.0...1.15.1
[1.15.0]: https://github.com/cherubinbila/Messages/compare/1.14.2...1.15.0
[1.14.2]: https://github.com/cherubinbila/Messages/compare/1.14.1...1.14.2
[1.14.1]: https://github.com/cherubinbila/Messages/compare/1.14.0...1.14.1
[1.14.0]: https://github.com/cherubinbila/Messages/compare/1.13.0...1.14.0
[1.13.0]: https://github.com/cherubinbila/Messages/compare/1.12.0...1.13.0
[1.12.0]: https://github.com/cherubinbila/Messages/compare/1.11.0...1.12.0
[1.11.0]: https://github.com/cherubinbila/Messages/compare/1.10.3...1.11.0
[1.10.3]: https://github.com/FossifyOrg/Messages/compare/1.10.2...1.10.3
[1.10.2]: https://github.com/FossifyOrg/Messages/compare/1.10.1...1.10.2
[1.10.1]: https://github.com/FossifyOrg/Messages/compare/1.10.0...1.10.1
[1.10.0]: https://github.com/FossifyOrg/Messages/compare/1.9.1...1.10.0
[1.9.1]: https://github.com/FossifyOrg/Messages/compare/1.9.0...1.9.1
[1.9.0]: https://github.com/FossifyOrg/Messages/compare/1.8.1...1.9.0
[1.8.1]: https://github.com/FossifyOrg/Messages/compare/1.8.0...1.8.1
[1.8.0]: https://github.com/FossifyOrg/Messages/compare/1.7.0...1.8.0
[1.7.0]: https://github.com/FossifyOrg/Messages/compare/1.6.0...1.7.0
[1.6.0]: https://github.com/FossifyOrg/Messages/compare/1.5.0...1.6.0
[1.5.0]: https://github.com/FossifyOrg/Messages/compare/1.4.0...1.5.0
[1.4.0]: https://github.com/FossifyOrg/Messages/compare/1.3.0...1.4.0
[1.3.0]: https://github.com/FossifyOrg/Messages/compare/1.2.3...1.3.0
[1.2.3]: https://github.com/FossifyOrg/Messages/compare/1.2.2...1.2.3
[1.2.2]: https://github.com/FossifyOrg/Messages/compare/1.2.1...1.2.2
[1.2.1]: https://github.com/FossifyOrg/Messages/compare/1.2.0...1.2.1
[1.2.0]: https://github.com/FossifyOrg/Messages/compare/1.1.7...1.2.0
[1.1.7]: https://github.com/FossifyOrg/Messages/compare/1.1.6...1.1.7
[1.1.6]: https://github.com/FossifyOrg/Messages/compare/1.1.5...1.1.6
[1.1.5]: https://github.com/FossifyOrg/Messages/compare/1.1.4...1.1.5
[1.1.4]: https://github.com/FossifyOrg/Messages/compare/1.1.3...1.1.4
[1.1.3]: https://github.com/FossifyOrg/Messages/compare/1.1.2...1.1.3
[1.1.2]: https://github.com/FossifyOrg/Messages/compare/1.1.1...1.1.2
[1.1.1]: https://github.com/FossifyOrg/Messages/compare/1.1.0...1.1.1
[1.1.0]: https://github.com/FossifyOrg/Messages/compare/1.0.1...1.1.0
[1.0.1]: https://github.com/FossifyOrg/Messages/compare/1.0.0...1.0.1
[1.0.0]: https://github.com/FossifyOrg/Messages/releases/tag/1.0.0
