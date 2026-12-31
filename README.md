# Reply Navigator — Android prototype 0.3.0

This is a native Android starter project for a floating panel intended to appear over the official ChatGPT Android app (`com.openai.chatgpt`).

## Current functionality
- Displays a small floating panel when ChatGPT generates accessibility events.
- Provides up/down accessibility scroll actions on the first scrollable node exposed by the active window.
- The NAV label can be dragged to reposition the panel.
- No network permission, analytics, message-text storage, or message-text transmission.

## Important limitation
This is a scrolling prototype, **not yet exact previous-reply navigation**. The arrows scroll the accessible conversation view. Android's accessibility API does not guarantee that ChatGPT exposes each assistant reply as a separately addressable node. Exact “previous assistant reply top/bottom” navigation requires testing the accessibility hierarchy on the target phone and implementing message-boundary detection if the app exposes reliable boundaries.

## Build in GitHub Actions
A workflow is included at `.github/workflows/build-apk.yml`.
1. Create a GitHub repository and upload/push the contents of this project to its `main` branch.
2. Open the repository's **Actions** tab and select **Build Reply Navigator APK**.
3. Run the workflow (or let it run after a push).
4. Open the completed run and download the `ReplyNavigator-debug-apk` artifact.
5. Extract the artifact ZIP to obtain `app-debug.apk`.

The workflow uses a hosted Ubuntu runner, Java 17, Gradle 8.9, and Android SDK platform 35. The APK is a debug build and is not signed for Play Store distribution.

## Install and enable
1. Install `app-debug.apk` on the Android phone. Android may ask to allow installation from the app used to open the APK.
2. Open Reply Navigator and tap **Enable Reply Navigator**.
3. In Android Accessibility settings, enable Reply Navigator.
4. Open ChatGPT. The floating panel should appear when the service receives ChatGPT window events.

## Privacy and permissions
The service uses Android Accessibility permission to detect ChatGPT window events, display an accessibility overlay, and invoke local scrolling actions. This is a powerful permission. The prototype does not save or transmit conversation text. Review the source before enabling it.
