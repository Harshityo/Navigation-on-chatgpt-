# Reply Navigator — Android prototype 0.3.0

Native Android companion prototype for floating navigation controls over the official ChatGPT Android app (`com.openai.chatgpt`).

## Current functionality
- Shows a draggable floating panel when ChatGPT generates accessibility events.
- Up/down controls invoke accessibility scroll actions on the conversation view.
- Does not store or transmit conversation text.

## Important limitation
This is a scrolling prototype, **not yet exact previous-reply navigation**. Exact assistant-reply boundary detection depends on what the ChatGPT Android app exposes through Android Accessibility and must be tested on the target phone.

## Build
The repository includes a GitHub Actions workflow to build a debug APK. Open **Actions**, run **Build Reply Navigator APK**, then download the `ReplyNavigator-debug-apk` artifact from the completed run.

The APK is a debug build, not a Play Store release. Review the source before granting Accessibility permission.
