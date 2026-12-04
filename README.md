# Hey Kali Android prototype

This is the first local-only vertical slice for a powered-on Android phone:

- visible activity requests `RECORD_AUDIO` (and notification permission on Android 13+)
- the user taps **Start listening**
- a microphone foreground service starts with a persistent notification
- a Vosk recognizer with a restricted “Hey Kali” grammar processes PCM frames locally

The current service is intentionally a lifecycle shell. It does **not** claim to
recognize speech yet, launch ChatGPT, bypass the lock screen, or toggle mobile
data. Those behaviors require separate platform-supported validation.

The prototype includes the official `vosk-model-small-en-us-0.15` release under
`app/src/main/assets/vosk-model/`. It is copied into private app storage and
used offline. The recognizer is constrained to a small grammar containing
`hey kali` and `[unk]`, then requires consecutive confirmations and a cooldown.
This is a practical no-training prototype, not a dedicated keyword spotter.

## Safety and privacy invariants

- no network permission is declared
- no audio is uploaded or persisted
- listening is user-started and visible through a notification
- PIN/password bypass and root techniques are out of scope
