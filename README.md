# TinyBox: a Hortator-style groovebox for Android

8 tracks, each running one of 11 sound machines. Includes a sequencer with probability, trig conditions, micro-timing, ratchets and p-locks, a sample slicer, and a polyphonic synth. The audio engine is C++ on AAudio and needs no extra libraries. The UI is a single Kotlin view laid out for a landscape tablet (S7 FE).

## Build and install

To build on GitHub and install on the tablet without a cable, see **GITHUB_SETUP.md**.

1. Unzip, then in Android Studio use **File → Open** and pick the `TinyBox` folder.
2. Let Gradle sync. If Android Studio asks for the **NDK** and **CMake 3.22.1**, install them (SDK Manager → SDK Tools). If it offers an AGP upgrade, accepting it is fine.
3. Connect the tablet over wireless debugging (same as TinyRack) and press **Run**.

## Machines
| # | Machine | Type |
|---|---|---|
| 0 | BD Classic: sine kick with pitch sweep, click, drive | Classic (Machinedrum TRX-style) |
| 1 | SD Classic: two-tone body + filtered noise | Classic |
| 2 | HH Metal: six detuned squares (808 ratios) + noise | Classic |
| 3 | Clap: multi-burst noise + room tail | Classic |
| 4 | FM Perc: 2-op FM with pitch and FM envelopes (EFM-style) | Classic |
| 5 | Metal Bell: cowbell / metallic | Classic |
| 6 | PM Drum: 16-mode circular membrane, mallet exciter, tension bend, snare wires, shape morph to tonal | Physical model |
| 7 | PM Cymbal: 32-mode plate, spread, sizzle, bell | Physical model |
| 8 | PM Bar: wood block → marimba → glass morph, tube resonator; follows step note | Physical model |
| 9 | Slicer: WAV/MP3/FLAC/OGG/M4A, even or transient slicing, pitch, reverse, LP/HP filter, choke | Sampler |
| 10 | Poly Synth: 8 voices, 2 polyBLEP osc + sub, resonant filter, ADSR, vibrato, chords | Synth |
| 11 | Granular: up to 96 grains from a loaded sample; position, size, density, spray, pitch, jitter, stereo spread, reverse, scan, tone | Sample / synth |
| 12 | FM Poly: 8-voice 2-op FM with feedback, index envelope, ADSR | Synth |
| 14 | Chip Perc: 8-bit square + LFSR noise with pitch sweep, bit depth and sample-rate reduction | Unusual drum |
| 15 | KS Drum: Karplus-Strong drum/string blend with pitch bend | Unusual drum |
| 16 | Vox Perc: formant (vowel) bursts — beatbox-style percussion | Unusual drum |
| 17 | West Coast: 8-voice FM complex oscillator → wavefolder → low-pass gate | Synth |
| 18 | Phase Dist: 8-voice Casio CZ-style phase distortion (saw / square / resonant) with DCW envelope | Synth |
| 19 | Formant: 8-voice vowel synth with vowel envelope | Synth |
| 13 | PM String: 8-voice Karplus-Strong, two detuned strings per voice, pick position, body resonance | Physical model |

Every track also has **Level, Pan, Delay send and Reverb send**. The master section has a tempo-synced ping-pong delay, a reverb, drive and a soft limiter.

## v0.9
- **Wavetable synth:** 32 built-in tables of 16 frames each, generated at start-up and band-limited per octave, so they stay clean at any pitch.
  - **Tables:** Basic, PWM, Sync Saw, Sync Sine, Formant, Vowels, Harmonic, Odd Build, Saw Build, Organ, Bell, FM 1:1, FM 1:2, FM 1:3, Wavefold, Drive, Bit Saw, Noise Spec, Chebyshev, Comb, Reso Sweep, Tilt, PPG Steps, Octaves, Asym Pulse, Phase Dist, Choir, Glass, Metallic, Gaps, Drift and Ring.
  - **Page 1:** Table, Position, position envelope amount (±), position LFO depth and rate, Detune, Unison (1–4, spread in stereo), Sub, Cutoff, Reso, filter envelope amount (±) and Drive.
  - **Page 2:** three ADSR envelopes (position, filter, amp), filter type (LP12, LP24, BP, HP), key tracking, velocity → amp, and Vibrato.
- **Inserts and master FX:** up to 6 controls plus Mix per slot, all p-lockable and LFO-assignable. New types:
  - **Tape Deck:** Saturate, Warmth, Wow, Flutter, WowRate and Age. The signal path is pre-emphasis → asymmetric tape saturation → de-emphasis, then a delay line for wow (slow sine plus random drift) and flutter (fast sine plus noise), a head bump (~95 Hz), a softened top end, and with Age: more high-frequency loss, hiss and slight level wobble. Saturation is almost clean at 0 and gets warmer as you turn it up.
  - **Reverb:** Size, Damp and Level, as a per-track room or plate.
  - **Sync Delay:** tempo-synced from 1/32 to 1/2, with Feedback, Ping-pong, Tone and Mod.
  - **Auto Filter:** Cutoff, Reso, envelope amount (±), LFO rate and depth, and Mode (LP, BP, HP).
  - **Transient:** Attack and Sustain (±12 dB each) plus Output.
  - **Vinyl:** Crackle, Hiss, Wear and Warp.
  - **Exciter:** Freq, Amount and Air.
  - **Gate:** Threshold, Release and Range.

## v0.8.1
- **Each track keeps its own sample folder:** loading a sample from a folder links that track to it, and the link is saved with the project. **◀ / ▶** always step through that track's folder, even after restarting the app: a kick track keeps loading kicks and a snare track keeps loading snares. A short message shows the folder name and position, e.g. "Kicks: 4/23 …". **BROWSE** opens in the track's own folder. A track with no folder yet opens one level above the last folder you used, e.g. your "Drums" folder with Kick, Snare and Hat inside.

## v0.8
- **Sample browser:** on Sampler, Slicer and Granular tracks, **BROWSE** opens your samples folder. You choose the folder once and it's remembered; use *Change folder…* to switch. Tap a subfolder to open it, or a sample to load it. **◀ / ▶** step to the previous or next sample in the same folder, and every sample plays automatically when it loads.
- **SOUND 2 tab:** a second page of 16 knobs for the deep engines. Second-page knobs can be p-locked and used as LFO destinations.
- **FM4:** 4-operator FM.
  - **Page 1:** 8 algorithms (stack, Y-branch, dual mod, two stacks, one→three, pair+2, stack+1, additive), op-4 Feedback, Ratio and Level for each operator (ratios 0.5 to 16), Vibrato and Drive.
  - **Page 2:** Decay and Sustain for each operator, shared Attack and Release, operator Detune, Velocity sensitivity (velocity → modulation depth), and a low-pass filter with its own envelope amount and decay. Cutoff at 100% means no filter.
- **Analog:** dual-oscillator virtual analog.
  - **Page 1:** Osc1 and Osc2 waves (morph saw → square → triangle → sine), Osc2 tune (±24 semitones) and fine, oscillator mix, Sub, Noise, Cutoff, Reso, filter envelope amount (±), Drive and Glide.
  - **Page 2:** filter ADSR, amp ADSR, filter type (LP12, LP24, BP, HP), key tracking, PWM, hard Sync (osc2 to osc1), Unison (1–3× detuned osc1), velocity → filter, velocity → amp, and Vibrato.

## v0.7
- **FX page = master effects chain:** 4 slots in series on the master. Tap a slot to choose its effect from the same library as the track inserts, plus two new types: **Tape** (saturation, wobble, tone) and **Width** (stereo width, bass mono). Each slot has 3 controls and Mix, and every control can be an LFO destination. The old hold-to-play performance pads are gone.
- **Pump compressor:** there are 4 knobs, on the FX page and in the MASTER knobs.
  - **Comp** sets the amount (threshold, ratio and automatic make-up together).
  - **Speed** sets the release, from 30 to 800 ms. Short gives obvious pumping, long gives glue.
  - **Key** chooses what drives it: the whole mix (Self) or one track. **Key T1** with your kick on track 1 gives classic sidechain ducking.
  - **CmpMix** blends it in. 0 is off; partway gives parallel compression.
- **Sampler:** a one-shot drum sampler. Load a sample from the PADS page. Start and Length trim it, shown on the waveform. Pitch ±24 semitones, and each step's NOTE also transposes (C4 = original). There's also Decay, LP/HP filter, Reverse, Drive, Choke and Gain, plus Gate and Release for hold-to-play.
- **PM Voice:** a physical model of the vocal tract (Kelly–Lochbaum waveguide, like Pink Trombone). A glottal pulse with breath noise passes through a tube whose shape morphs between measured vowel profiles.
  - **Vowel** (A E I O U): the tube is tuned so its formants match real speech.
  - **Lips**: rounding, for darker, more hummed vowels.
  - **Throat**: tract length, i.e. voice size.
  - **Tension**: vocal-fold tightness, from soft to pressed.
  - **Breath**: aspiration noise.
  - **Vibrato** and **Jitter** (natural pitch wander).
  - Plus an ADSR envelope and Drive. It's 8-voice polyphonic, so chords work.

## Live recording (v0.6)
- **Timing:** hits are timed from the touch's own timestamp, and the audio stream reports exactly when each sample reaches the speaker. Touch delay and output delay are both measured rather than guessed. What you record is where you heard the beat when you hit the pad.
- **Swing:** taken into account, so off-beat hits don't get pushed late on playback.
- **No double hits:** a step you've just recorded isn't replayed on the same pass.
- **☰ MENU settings:**
  - **Record quantise:** Off (as played, to 1/24 of a step), 50%, or 100% (snapped to the grid).
  - **Record timing offset:** −40 to +40 ms. Use it if your recordings consistently feel early or late.
  - **Metronome while recording:** a click on every beat, with an accent on the bar, while REC is on.

## v0.5 additions
- **Slicer Gate and Release:** with Gate on (the default for new slicer tracks), a slice plays only while its pad is held, then fades out over the Release time. In the sequencer, the step's LEN sets how long each slice plays, and live recording captures how long you held each pad. Turn Gate off for the old one-shot behaviour.
- **RES (step resolution), per track and per pattern:** 1/16, 1/32 or 1/64, set with the RES button in the grid header. Switching converts the existing steps so the pattern keeps its timing. Tracks can be up to 128 steps long (8 page buttons), so a 1/16 track can run 8 bars, a 1/32 track 4 bars and a 1/64 track 2 bars. Live REC uses the track's resolution, so fast fills land on 32nd or 64th steps, with micro-timing on top.
- **Insert effects:** 2 slots per track (A then B, before the mixer). Use the SOUND/INSERT tabs above the knobs. The types are Filter (LP/BP/HP), Drive, Crush, Chorus, Phaser, Comp, 3-band EQ, Trem/Pan, Echo, Ring Mod and Fold. Each has up to 3 controls plus Mix. Insert controls can be p-locked per step and chosen as LFO destinations.

## Top bar
PLAY, BPM, SWING · pages **SEQ PADS MIX SONG FX MOD** · patterns A–H · FILL, REC · **☰ MENU** (save, load, new, copy/paste pattern, clear track/pattern).

## PADS page
- **Drum tracks:** 8 big finger-drum pads, one per track.
- **Synth tracks:** a full-height keyboard.
- **Granular tracks:** a waveform with LOAD, plus a keyboard.
- **Slicer tracks:** the slice editor (DETECT, SENS, EDIT, ZOOM) above a 4×4 grid of MPC-style slice pads, with bank buttons for slices 1–16, 17–32, 33–48 and 49–64. The SEQ page shows the current bank as a row of 16 small pads.

## MOD page (4 LFOs)
- **Wave:** tap to cycle through Sine, Triangle, Saw up, Saw down, Square, S&H (stepped random) and Random (smooth).
- **Rate:** in Hz in FREE mode, or from 1/32 note to 8 bars in SYNC mode, locked to the sequencer.
- **RETRIG:** only applies in FREE mode. It restarts the LFO each time destination 1's track triggers.
- **Destinations:** 3 per LFO. Tap one to pick a track and parameter, or a master parameter, then set its ± depth. Double-tap a depth knob to zero it.
- **When modulation applies:** drum and slicer sounds take it when they're triggered. The synths, track level, pan and sends, and the master parameters follow it continuously.

## Pages (top bar)
- **SEQ**: the step sequencer, sound knobs and performance area.
- **MIX**: one channel strip per track, plus master. Each strip has Pan, Delay and Reverb knobs, a fader with dB readout, a peak meter, and Mute/Solo. The master strip has delay return, reverb return, drive and volume. Double-tap any control to reset it.
- **SONG**: a list of up to 64 rows, each a pattern × number of repeats.
  - ADD and INSERT use the current pattern. Drag a row's letter to change its pattern, or its ×N to change the repeats.
  - Tap a row to start playback from there. Turn on SONG MODE, then press PLAY. LOOP repeats the song; with LOOP off, playback stops at the end. Long-press CLEAR to empty the song.

## FX page (performance effects on the master)
There are 12 pads. Tap **EDIT**, then tap a pad to choose its effect from the full library, or set it to empty. The library holds:
- **Repeats:** 1/4, 1/8, 1/16, 1/32, 1/8T and 1/16T
- **Buffer effects:** glitch, reverse, tape stop and half speed
- **Rhythmic:** gate and pump
- **Tone and dirt:** crush, distort, ring mod and flanger
- **Kills:** low, mid and high
- **Space:** dub throw, freeze and lo-fi
- **Stereo:** mono and wide

The defaults:
- **Pads:** REPEAT 1/4, 1/8, 1/16 and 1/32 (beat repeat), REVERSE, TAPE STOP, GATE 1/16, CRUSH, DUB THROW (everything into a high-feedback delay), FREEZE (infinite reverb) and LO-FI (wow, flutter and dull tape).
- **XY pad:** a DJ filter. Left of centre is low-pass, right is high-pass, and moving up adds resonance.
- **Using them:** hold a pad to apply it. With LATCH on, a tap toggles the pad instead. ALL OFF releases everything.

## Master compressor
In the MASTER knobs: CmpThr, CmpRatio, CmpAtk, CmpRel, CmpGain (make-up) and CmpMix. Mix starts at 0, which is off. Raise it to compress, and turn it partway for parallel compression. The gain-reduction meter shows above the knobs.

## Slicer
- **DETECT:** finds slices from transients. The detector looks at rises in loudness rather than raw loudness, so quiet passages get sliced too. SENS −/+ adjusts the sensitivity and re-detects. Loading a sample runs detection automatically.
- **EDIT:** tap the waveform to add a slice, drag a marker to move it, and hold a marker to delete it.
- **ZOOM −/+:** zooms the waveform. When zoomed in with EDIT on, drag an empty part of the waveform to scroll.

## Chords
Synth, granular and slicer steps can hold up to 4 notes.
- **Step edit:** hold several keys together.
- **Tapping a step on:** hold keys while you tap, and the step takes all of them.
- **Live REC:** notes played together land on one step. So do notes added to a step later in the same loop pass. On the next pass, playing that step again replaces it.

The step's CHORD setting is still available on top of this.

## Controls
- **Track list (left).** Tap a row to select it. Tap **M** to mute. **Long-press a row to change its machine.** The MASTER row opens the master FX knobs.
- **Steps.** Tap to switch a step on or off. Use pages 1–4 and LEN −/+ to set each track's length (1–64). Tracks can have different lengths, so polymeter works.
- **Long-press a step** to edit it:
  - VEL
  - PROB: 0–100 %
  - COND: FILL, !FILL, PRE, !PRE, NEI, !NEI, 1ST, !1ST, and A:B from 1:2 to 8:8
  - MICRO: ±12/24 of a step
  - RATCH: ×1–8
  - NOTE
  - LEN: gate length
  - CHORD
- **P-locks.** While a step is being edited, turning any sound knob locks that value to the step; locked knobs show yellow. Double-tap or long-press a knob to clear its lock. CLR LOCKS clears all locks on the step.
- **Knobs.** Drag up or down. Double-tap to reset to the default.
- **Top bar.**
  - Pattern buttons A–H switch at the end of the bar (they flash while queued).
  - Hold FILL for fill mode.
  - REC records live: hits land on the nearest step, and the offset is kept as micro-timing. Held synth notes also record their length.
  - COPY / PASTE copy a whole pattern. CLR clears the selected track; long-press it to clear the whole pattern.
  - Drag BPM or SWING up or down. Double-tap BPM to type a value.
- **Bottom area.**
  - Drum tracks: 8 finger-drum pads. Velocity follows how low on the pad you hit.
  - Synth tracks: a 2-octave keyboard. In step-edit mode, pressing a key sets that step's note.
  - Slicer tracks: LOAD, ÷4/8/16/32, AUTO (transient detection). Tap a slice to play it. In step-edit mode, tapping a slice assigns it to the step. New slicer steps default to slice = step number, so the loop plays in order.
- **SAVE / LOAD / NEW.** Projects are stored inside the app. The current state is also autosaved whenever the app is backgrounded.
