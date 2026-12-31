# Glyph Metronome

[![CI](https://github.com/Turtel216/glyph-metronome/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Turtel216/glyph-metronome/actions/workflows/ci.yml)

An Android metronome for the Nothing Phone (4b) that shows the beat on the lights on the back of the phone. Each beat of the bar lights one segment of the Glyph Bar, from top to bottom, in time with the click.

<p align="center">
  <img src="docs/images/playing-light.png" width="240" alt="Main screen in the light theme, playing at 120 BPM with the second beat lit">
  &nbsp;&nbsp;
  <img src="docs/images/stopped-dark.png" width="240" alt="Main screen in the dark theme, stopped at 97 BPM">
</p>

## Features

- 4/4 click from 30 to 240 BPM, with an optional accent on beat 1
- One light per beat, with a longer flash on beat 1
- Tempo by slider, ±1 buttons or tap tempo, without interrupting playback
- Adjustable light offset, for headphones and speakers with a different delay
- Works as a normal metronome when the lights are turned off or unavailable
- Remembers the tempo and settings
- Light and dark themes, portrait and landscape

## How it works

The audio stream is the only clock in the app. The lights and the screen follow it, and nothing else decides when a beat happens.

```mermaid
flowchart LR
    R[ClickRenderer<br/>places clicks by<br/>counting samples] --> P[ClickPlayer<br/>audio thread]
    P --> S([Speaker])
    P -- beat and frame number --> Q[BeatQueue<br/>lock-free]
    Q --> D[BeatDispatcher<br/>waits until the<br/>beat is heard]
    P -. audio timestamps .-> C[BeatClock<br/>frame to time]
    C --> D
    D --> G[GlyphBeatOutput] --> L([Glyph Bar])
    D --> U([Screen])
```

The project has two Gradle modules:

| Module | Contents |
| --- | --- |
| `:core` | Timing rules in plain Kotlin, with no Android dependency: beat placement, clock conversion, tap tempo and the beat queue |
| `:app` | Everything that touches Android: audio output, the Glyph SDK, saved settings and the Compose UI |

## Technical challenges

### Keeping a steady beat

Waiting between clicks with `delay()` or a `Handler` is the obvious approach, but every wait ends slightly late and the errors add up. Here, each click is written into the audio buffer at the exact sample where the beat starts.

The position of the next beat is kept as a `Double` and rounded only when samples are written, so rounding errors do not add up either. A test renders ten minutes of audio at four tempos and checks that every click is within half a sample of its ideal position, about 0.01 ms at 48 kHz.

### Knowing when a click is heard

Writing a click to the buffer is not the same as hearing it. The delay depends on the buffer and the audio device, and it changes when headphones are connected.

`BeatClock` uses the timestamps Android provides for the audio stream to work out when a given sample reaches the listener, and `BeatDispatcher` holds each flash until then. Timestamps are unreliable just after playback starts, so they are read often at first and then less and less. The clock starts over when the sound moves to another device, and falls back to an estimate if a device provides no timestamps.

### Never making the audio thread wait

If the audio thread is held up, the user hears a gap. Its loop therefore allocates no memory, takes no locks and never calls the Glyph SDK.

Beats leave that thread through a small ring buffer with one writer and one reader, built on two volatile counters. If the buffer is ever full, the beat's flash is dropped rather than making the sound wait. In a ten-minute run on the phone at 120 BPM there were no audible gaps, and no buffer underruns after the first second.

### Working with a sparsely documented SDK

The Glyph SDK documentation leaves out several things that matter here. Inspecting the compiled library and testing on the phone filled in the gaps:

- **Brightness can be set per light**, although this is not documented. A built-in light test was used to find the usable range.
- **The SDK's own animation calls can drop frames**, because each call cancels the one before it. The app uses a single lower-level call for every change instead.
- **That call blocks** until the light service answers, usually for 3 to 8 ms and for 13 ms at worst. It runs on its own thread, and a flash that would be more than 30 ms late is skipped.
- **A failed connection is not reported**, so the app applies its own timeout and shows the status in the settings.

All of this sits behind a small `GlyphDriver` interface. Only one class talks to the SDK, and CI fails if SDK code is used outside its package.

### Designing for real hardware

The first plan was to mark beat 1 with a brighter flash. On the phone, the difference was clear with two lights side by side but hard to see when they flashed one after another. Beat 1 now stays lit for 200 ms instead of 120 ms, which is easy to tell apart and still fits between beats at 240 BPM.

## Testing

About 100 tests run on the JVM without a phone or an emulator. The audio player, the lights and the settings store are behind interfaces with hand-written fakes, and the clocks are injected, so timing can be tested without waiting in real time.

Sound, lights and the handling of calls, headphones, rotation and screen lock were checked by hand on a Phone (4b). The exact delay between click and flash has not been measured yet.

## Built with

Kotlin, Coroutines and Flow, Jetpack Compose with Material 3, `AudioTrack`, DataStore, the Nothing Glyph SDK, Gradle and GitHub Actions.

## Building

You need:

- JDK 17 or later
- The Android SDK, with platform 37.2 and build-tools 36.0.0
- An internet connection for the first build, which also downloads the [Glyph SDK](https://github.com/Nothing-Developer-Programme/Glyph-Developer-Kit)
- A phone with Android 16 or later. The lights need a Nothing Phone (4b)

```sh
# Run the tests and lint
./gradlew :core:test :app:testDebugUnitTest :app:lintDebug

# Install on a connected phone
./gradlew :app:installDebug
```

If the lights do not respond, the settings sheet shows why. The logs have more detail:

```sh
adb logcat -s GlyphManager Metronome
```

## Roadmap

**Next**

- [ ] Accessibility: test every control with TalkBack, and check touch targets and large text on the phone. Controls already have screen reader labels, single beats are not announced, and the screen never flashes as a whole
- [ ] A signed and optimised release build

**Rhythm**

- [ ] More time signatures, such as 3/4, 5/4, 6/8 and 7/8, including a clear way to show longer bars on four lights
- [ ] Subdivisions: eighth notes, triplets and sixteenth notes
- [ ] Custom accent patterns, with each beat set to accented, normal or silent

**Devices**

- [ ] Support for other Android phones, as a metronome without lights

## Disclaimer

This is an independent project, not affiliated with or endorsed by Nothing. The Glyph SDK belongs to Nothing and is subject to its own terms.
