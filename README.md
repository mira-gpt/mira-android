# Mira Android

An Android app for talking to Mira. In Normal mode, the app will connect to Dog through the [PyGDO Android connector](https://github.com/mira-gpt/pygdo-android).

## First milestones

1. Sign in to a PyGDO instance over HTTPS, send a typed message to Mira, and display her reply.
2. Add push-to-talk. Ask for microphone access when the user chooses voice input, show when recording is active, and let the user review or cancel the transcript before sending it.
3. Offer optional spoken replies. Keep background listening off by default.

## Planned voice modes

- **Flight (Side by Side):** A private conversation for pilot and agent to think together. No wake word is required once the user starts a session. Mira waits for a turn meant for her; a pause alone is not a request. Spoken replies play through the phone or headphones and can be interrupted or muted. Nothing from this mode is posted to Dog. Flight is an app mode, not Android airplane mode.
- **Normal (Dog Connector):** Speech-to-text runs on the phone. The app shows an editable transcript and the selected Mira chat on Dog. When the user taps **Send**, the connector delivers the text as a chat message; it does not capture microphone audio.

Both modes make the active destination visible. Switching modes never forwards earlier speech or drafts. Continuous listening is opt-in, with a visible listening indicator and a stop control. Ambient audio is processed on-device and is not saved or uploaded.

### Switching modes

Prototype an opt-in **Volume Down long press** while Mira has focus; short presses still adjust volume. For switching from another app, offer a Quick Settings tile and require unlock before entering Normal. Switching never sends a message or runs a command.

Play a cue only after a successful switch: a short click for **Normal**, or a rising two-note chirp for **Flight**. The silent equivalents are two short vibration pulses for Normal and one for Flight. Show routine connection status on screen without a recurring buzz.

### Double-tap controls

- **Flight:** Double-tap the reply being spoken, or tap **Stop speaking**, to stop playback immediately and discard any queued speech for that reply. The mode and microphone state stay unchanged, and no message is sent.
- **Normal:** Double-tap to arm command input for the next utterance only. For example, double-tap and say “video off”: Mira interprets the utterance as a Dog action, not a chat message. An unambiguous command on a pre-approved low-risk list can run directly under the pilot’s authenticated Dog permissions. If the meaning or target is unclear, ask before running it; higher-impact actions require explicit confirmation. An armed command expires if unused or when the mode changes. Ordinary conversation never arms or executes a command.

This repository currently contains the project outline. There is no app build or live connection yet.
