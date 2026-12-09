# NTM Reader International — Privacy Policy (draft)

**Effective date:** [PUBLICATION DATE]
**App:** NTM Reader International (Android, Google Play, package `com.ntmreader.international`)
**Developer:** [COMPANY LEGAL NAME] (NTM PLATFORM), [ADDRESS], privacy contact: [EMAIL]

## 1. Summary

- No sign-up, no account.
- No ads, no analytics, no crash-reporting SDK, no tracking.
- Your books, listening progress and settings stay **on your phone**. We do not receive them.
- The app goes online **only when you take an action**: browsing or downloading from a catalog, downloading a voice
  or OCR language data, or using a cloud voice with **your own** key.
- For a cloud voice you configure, the app sends the passage and your credentials directly to your chosen provider.
- If you choose an Android system voice, the app passes the passage to the installed speech engine. That engine's settings and privacy policy determine whether it uses a network service.

## 2. Data processed on your device

| Data | Purpose | Stored |
|---|---|---|
| Book files you add and text extracted from them | Reading aloud | App storage on the phone |
| Book language, position, speed, chosen voice, pronunciation dictionary, theme, interface language | Features you use | On the phone |
| Generated audio for offline listening | Offline listening | On the phone (cache size in Settings) |
| Downloaded voices and OCR language data | Offline speech and OCR | On the phone; delete them in Settings |
| API keys for paid voice services and catalog passwords (only if you enter them) | Access to the service you chose | On the phone, encrypted with Android Keystore |
| Access to folders you pick | Suggesting new books from a watched folder | Permission kept by Android |

Original files are never modified. The app does not request contacts, location, camera, microphone or all-files
access. Android backup is disabled for the app.

## 3. When the app contacts other services

The service receives what any internet connection reveals (IP address, request details) and handles it under its
own policy. We have no access to that data.

| When | Service | What is sent |
|---|---|---|
| You open, search or download from a catalog | The catalog you open (e.g. Project Gutenberg, Chitanka, Wolne Lektury, a catalog you added) | Page, search and file requests; your login only for catalogs you signed in to |
| You confirm downloading a voice | Hugging Face (Piper voices) or GitHub (Kokoro, Coqui) | File download request |
| You open the OCR download confirmation or confirm a download | GitHub (tessdata_fast) | Request for file size or language data |
| You choose Azure and enter your key | Microsoft Azure AI Speech | Text of the passage being read and your key |
| You choose Google Cloud TTS and enter your key | Google Cloud Text-to-Speech | Text of the passage and your key |
| You choose ElevenLabs and enter your key | ElevenLabs | Text of the passage and your key |
| You choose Custom API | The address you entered | Text of the passage and the credentials you entered |
| You choose a system voice | Your phone's speech engine | Handled according to that engine's settings |

Glas BG and all downloaded offline voices run **entirely on the phone**. Voices download over Wi-Fi only unless
you allow mobile data in Settings.

## 4. Permissions

- **Internet** — only for the actions in section 3.
- **Notifications** — playback controls and new-book notices for watched folders.
- **Foreground service (media playback, data sync)** — playback with the screen off; finishing a started download.

## 5. Retention and deletion

Data stays on the phone until you delete a book, voice or OCR data in the app, clear the app's data in Android
Settings, or uninstall the app. We keep no copies. For data sent to a provider you chose (section 3), contact
that provider.

## 6. Security

All connections use HTTPS (catalog links offered over http are upgraded to https on the same host). Keys and
passwords are encrypted with Android Keystore. Downloaded voices are checked against a SHA-256 hash.

## 7. Children

The app is not directed at children under 13 (or the minimum age in your country) and collects no data from anyone.

## 8. Your rights

Under the GDPR and similar laws you have rights of access, rectification, erasure, restriction, portability and
objection. Because we hold no data about you, you exercise them directly on your phone (section 5). Questions:
[EMAIL]. You may complain to your data protection authority (in Bulgaria: www.cpdp.bg).

## 9. Changes

We will update this page and its date when the policy changes.

---

## Google Play Data safety form — draft

| Item | App behavior to declare or review |
|---|---|
| Local reading and storage | Book files, progress, dictionaries and settings used only on the device remain local. |
| Optional cloud synthesis | The app transmits text to the provider the user configures. Review the applicable content category, record the transfer as optional and identify app functionality as its purpose. Confirm each provider's handling and retention before selecting ephemeral processing. |
| Catalogs | Opening or searching a catalog sends the applicable request to that provider. A signed-in catalog also receives its own credentials. |
| Sharing | Evaluate whether each third-party transfer qualifies for Play's specific user-initiated transfer or disclosure and consent exception. This exception concerns sharing. Assess collection separately for off-device transmissions. |
| Transport | App network requests use HTTPS. The configured Android speech engine handles its own transport. |
| Deletion | Users can delete local data in the app or clear app data in Android. Provider-side deletion follows the provider's process. |
| Account creation, ads and analytics | The app offers no account creation and includes no ad or analytics service. |

The owner should confirm the provider-specific retention details and complete the Play Console form against the final release. [Google Play Data safety guidance](https://support.google.com/googleplay/android-developer/answer/10787469)
