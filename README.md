# JARVIS ENGINE — Android starter project

This is the first runnable foundation: Hindi speech input, Hindi text-to-speech, OpenRouter cloud chat, and confirmation-based launching of a small set of installed apps.

## Build APK on GitHub (phone-friendly)
1. Create a new **public or private** GitHub repository named `Jarvis-Engine`.
2. Upload the contents of this folder to the repository root (not the outer ZIP folder).
3. Open **Actions** → **Build JARVIS Engine APK** → **Run workflow**.
4. When the run succeeds, open it and download the `JARVIS-ENGINE-APK` artifact.
5. Extract the ZIP artifact and install `app-debug.apk`.

## Configure AI
Open the app, paste your OpenRouter API key, tap save, then ask a question. The app sends prompts to OpenRouter. Model availability and free-tier limits are controlled by OpenRouter and can change.

## Current limits
This is a starter engine, not unrestricted phone control. Android requires explicit user-granted permissions and restricts background/silent control. This version does not post to social media, edit videos, deploy websites, or build other apps yet. Those are later modules and should use confirmation before external or irreversible actions.

Never share your API key publicly or commit it to GitHub. It is stored in this app's private preferences on the phone.
