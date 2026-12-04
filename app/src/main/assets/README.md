# Offline wake-word model

The app includes the official `vosk-model-small-en-us-0.15` release from
Alpha Cephei/Vosk under `app/src/main/assets/vosk-model/`.

Source: https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip

The app loads the model into private app storage and uses it locally. The
recognizer is constrained with a grammar containing `hey kali` and `[unk]`,
then requires one positive recognition frame and applies a cooldown. This is
still a general speech recognizer used as a prototype wake gate, not a
specialized keyword-spotting model; false wakes and missed wakes must be
measured on the target phone.

Expected audio is 16 kHz mono PCM16. No audio is uploaded or persisted.
Review the upstream model license and provenance before distribution.
