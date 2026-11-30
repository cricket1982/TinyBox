package com.tinybox.app

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

const val TRACKS = 8
const val MAX_STEPS = 128
const val PATTERNS = 8
const val TRACK_PARAMS = 48   // 0-11 sound, 12-15 level/pan/delay/reverb, 16-23 inserts, 24-39 sound page 2
const val DEST_STRIDE = 64
const val MASTER_PARAMS = 56   // 0..12 master + compressor, 16..31 master FX (4 slots x 3 controls + mix), 40..55 FX controls 4-6

enum class Kind { DRUM, SLICER, SYNTH, GRAIN }

class MachineDef(val name: String, val short: String, val kind: Kind, val params: List<String>, val defaults: List<Float>,
                 val params2: List<String> = listOf(), val defaults2: List<Float> = listOf())

object Defs {
    val machines = listOf(
        MachineDef("BD Classic", "BD", Kind.DRUM,
            listOf("Pitch", "Decay", "Sweep", "SwpTime", "Click", "Drive", "Tone", "Noise"),
            listOf(.35f, .45f, .5f, .35f, .3f, 0f, .7f, 0f)),
        MachineDef("SD Classic", "SD", Kind.DRUM,
            listOf("Pitch", "Decay", "Snappy", "NzDecay", "NzTone", "Detune", "Sweep", "Drive"),
            listOf(.4f, .35f, .55f, .4f, .5f, .4f, .2f, 0f)),
        MachineDef("HH Metal", "HH", Kind.DRUM,
            listOf("Tune", "Decay", "Color", "Metal", "Reso", "Drive"),
            listOf(.5f, .15f, .6f, .6f, .3f, 0f)),
        MachineDef("Clap", "CP", Kind.DRUM,
            listOf("Tone", "Decay", "Spread", "Reps", "Q", "Drive", "Room"),
            listOf(.5f, .4f, .4f, .5f, .3f, 0f, .4f)),
        MachineDef("FM Perc", "FM", Kind.DRUM,
            listOf("Pitch", "Decay", "Ratio", "FM Amt", "FM Dec", "Sweep", "Noise", "Drive"),
            listOf(.45f, .35f, .3f, .4f, .3f, .2f, .05f, 0f)),
        MachineDef("Metal Bell", "CB", Kind.DRUM,
            listOf("Pitch", "Decay", "Detune", "Tone", "Reso", "Drive"),
            listOf(.5f, .3f, .45f, .4f, .3f, 0f)),
        MachineDef("PM Drum", "PMD", Kind.DRUM,
            listOf("Pitch", "Decay", "Damp", "Tension", "Strike", "Hardness", "Wires", "Shape", "Drive"),
            listOf(.3f, .45f, .4f, .3f, .3f, .5f, 0f, 0f, 0f)),
        MachineDef("PM Cymbal", "PMC", Kind.DRUM,
            listOf("Pitch", "Decay", "Damp", "Spread", "Strike", "Hardness", "Sizzle", "Bell", "Drive"),
            listOf(.4f, .55f, .3f, .6f, .5f, .7f, .4f, .2f, 0f)),
        MachineDef("PM Bar", "PMB", Kind.DRUM,
            listOf("Pitch", "Decay", "Damp", "Material", "Strike", "Hardness", "Tube", "Noise", "Drive"),
            listOf(.5f, .45f, .3f, .5f, .3f, .5f, .3f, .05f, 0f)),
        MachineDef("Slicer", "SLC", Kind.SLICER,
            listOf("Pitch", "Start", "Length", "Decay", "Reverse", "Filter", "Reso", "Drive", "Choke", "Gain", "Gate", "Release"),
            listOf(.5f, 0f, 1f, 1f, 0f, .5f, .2f, 0f, 1f, .77f, 1f, .15f)),
        MachineDef("Poly Synth", "SYN", Kind.SYNTH,
            listOf("Wave", "Detune", "Sub", "Cutoff", "Reso", "FEnv", "Attack", "Decay", "Sustain", "Release", "Vibrato", "Drive"),
            listOf(0f, .3f, .2f, .45f, .3f, .35f, .05f, .4f, .6f, .35f, 0f, 0f)),
        MachineDef("Granular", "GRN", Kind.GRAIN,
            listOf("Position", "Size", "Density", "Spray", "Pitch", "Jitter", "Spread", "Reverse", "Scan", "Attack", "Release", "Tone"),
            listOf(.3f, .5f, .5f, .2f, .5f, .1f, .5f, 0f, .5f, .25f, .4f, .85f)),
        MachineDef("FM Poly", "FMS", Kind.SYNTH,
            listOf("Ratio", "Fine", "Index", "IdxEnv", "IdxDec", "Feedbk", "Attack", "Decay", "Sustain", "Release", "Vibrato", "Drive"),
            listOf(.1f, .5f, .2f, .35f, .35f, .1f, .02f, .45f, .5f, .35f, 0f, 0f)),
        MachineDef("PM String", "STR", Kind.SYNTH,
            listOf("Decay", "Damp", "Pick", "Bright", "Body", "Detune", "Release", "Drive"),
            listOf(.55f, .35f, .3f, .6f, .3f, .2f, .35f, 0f)),
        MachineDef("Chip Perc", "CHP", Kind.DRUM,
            listOf("Pitch", "Decay", "Sweep", "SwpTime", "Noise", "Metal", "Bits", "Rate", "Duty"),
            listOf(.45f, .3f, .3f, .3f, .2f, 0f, .3f, .1f, .5f)),
        MachineDef("KS Drum", "KSD", Kind.DRUM,
            listOf("Pitch", "Decay", "Blend", "Bright", "Damp", "Bend", "Drive"),
            listOf(.35f, .4f, .5f, .7f, .3f, .3f, 0f)),
        MachineDef("Vox Perc", "VOX", Kind.DRUM,
            listOf("Vowel", "Decay", "Pitch", "Breath", "Shift", "Sweep", "Q", "Drive"),
            listOf(.3f, .3f, .4f, .5f, .5f, .5f, .4f, 0f)),
        MachineDef("West Coast", "WST", Kind.SYNTH,
            listOf("Ratio", "FM", "Fold", "Symm", "FoldEnv", "Vibrato", "Attack", "Decay", "Sustain", "Release", "LPG Res", "Drive"),
            listOf(.1f, .3f, .3f, .5f, .4f, 0f, .05f, .45f, .3f, .4f, .2f, 0f)),
        MachineDef("Phase Dist", "PD", Kind.SYNTH,
            listOf("Wave", "DCW", "DCW Env", "DCW Dec", "Reso", "Detune", "Attack", "Decay", "Sustain", "Release", "Vibrato", "Drive"),
            listOf(0f, .3f, .5f, .4f, .3f, .3f, .03f, .5f, .6f, .4f, 0f, 0f)),
        MachineDef("Formant", "FMT", Kind.SYNTH,
            listOf("Vowel", "VowelEnv", "Shift", "Q", "Breath", "Detune", "Attack", "Decay", "Sustain", "Release", "Vibrato", "Drive"),
            listOf(.2f, .65f, .5f, .5f, .1f, .3f, .1f, .5f, .7f, .45f, .2f, 0f)),
        MachineDef("Sampler", "SMP", Kind.DRUM,
            listOf("Pitch", "Start", "Length", "Decay", "Reverse", "Filter", "Reso", "Drive", "Choke", "Gain", "Gate", "Release"),
            listOf(.5f, 0f, 1f, 1f, 0f, .5f, .2f, 0f, 1f, .77f, 0f, .15f)),
        MachineDef("PM Voice", "VOC", Kind.SYNTH,
            listOf("Vowel", "Lips", "Throat", "Tension", "Breath", "Vibrato", "Attack", "Decay", "Sustain", "Release", "Jitter", "Drive"),
            listOf(0f, 0f, .4f, .5f, .15f, .25f, .08f, .5f, .8f, .35f, .3f, 0f)),
        MachineDef("FM4", "FM4", Kind.SYNTH,
            listOf("Algo", "Feedbk", "Op1 Rat", "Op1 Lvl", "Op2 Rat", "Op2 Lvl", "Op3 Rat", "Op3 Lvl", "Op4 Rat", "Op4 Lvl", "Vibrato", "Drive"),
            listOf(.05f, .1f, .1f, .85f, .1f, .5f, .17f, .3f, .1f, .2f, 0f, 0f),
            listOf("Op1 Dec", "Op1 Sus", "Op2 Dec", "Op2 Sus", "Op3 Dec", "Op3 Sus", "Op4 Dec", "Op4 Sus",
                   "Attack", "Release", "Detune", "VelSens", "Cutoff", "Reso", "FEnv", "FEnvDec"),
            listOf(.5f, .7f, .4f, .4f, .35f, .2f, .3f, .1f, .02f, .35f, .1f, .5f, 1f, .2f, 0f, .4f)),
        MachineDef("Analog", "ANA", Kind.SYNTH,
            listOf("Osc1", "Osc2", "Tune2", "Fine2", "Mix", "Sub", "Noise", "Cutoff", "Reso", "FEnv", "Drive", "Glide"),
            listOf(0f, 0f, .5f, .55f, .5f, 0f, 0f, .45f, .2f, .75f, 0f, 0f),
            listOf("F Atk", "F Dec", "F Sus", "F Rel", "A Atk", "A Dec", "A Sus", "A Rel",
                   "FiltType", "KeyTrk", "PWM", "Sync", "Unison", "Vel>Filt", "Vel>Amp", "Vibrato"),
            listOf(.02f, .45f, .3f, .4f, .02f, .5f, .8f, .4f, .3f, .5f, 0f, 0f, 0f, .3f, .5f, 0f)),
        MachineDef("Wavetable", "WT", Kind.SYNTH,
            listOf("Table", "Position", "PosEnv", "LFO Dep", "LFO Rate", "Detune", "Unison", "Sub", "Cutoff", "Reso", "FEnv", "Drive"),
            listOf(.01f, .3f, .5f, 0f, .3f, .3f, 0f, 0f, .55f, .2f, .7f, 0f),
            listOf("P Atk", "P Dec", "P Sus", "P Rel", "F Atk", "F Dec", "F Sus", "F Rel",
                   "A Atk", "A Dec", "A Sus", "A Rel", "FiltType", "KeyTrk", "Vel>Amp", "Vibrato"),
            listOf(.02f, .5f, .4f, .4f, .02f, .45f, .3f, .4f, .02f, .5f, .8f, .4f, 0f, .5f, .5f, 0f)),
    )
    /** order + group names for the machine picker */
    val pickerOrder = listOf(0, 1, 2, 3, 4, 5, 14, 15, 16, 20, 6, 7, 8, 13, 21, 9, 11, 10, 23, 24, 12, 22, 17, 18, 19)
    fun group(m: Int) = when (m) {
        in 0..5 -> "Classic drum"; 14, 15, 16 -> "Unusual drum"; 6, 7, 8, 13, 21 -> "Physical model"
        9, 11, 20 -> "Sample"; else -> "Synth"
    }
    val trackParams = listOf("Level", "Pan", "Delay", "Reverb")
    class InsertDef(val name: String, val params: List<String>, val defaults: List<Float>)
    val inserts = listOf(
        InsertDef("Off", listOf(), listOf()),
        InsertDef("Filter", listOf("Cutoff", "Reso", "Mode"), listOf(.6f, .3f, 0f)),
        InsertDef("Drive", listOf("Drive", "Tone", "Output"), listOf(.4f, .6f, .6f)),
        InsertDef("Crush", listOf("Bits", "Rate"), listOf(.5f, .3f)),
        InsertDef("Chorus", listOf("Rate", "Depth", "Delay"), listOf(.3f, .5f, .4f)),
        InsertDef("Phaser", listOf("Rate", "Depth", "Feedbk"), listOf(.3f, .7f, .5f)),
        InsertDef("Comp", listOf("Thresh", "Ratio", "Makeup"), listOf(.6f, .5f, .2f)),
        InsertDef("EQ", listOf("Low", "Mid", "High"), listOf(.5f, .5f, .5f)),
        InsertDef("Trem/Pan", listOf("Rate", "Depth", "Mode"), listOf(.5f, .6f, 0f)),
        InsertDef("Echo", listOf("Time", "Feedbk", "Tone"), listOf(.4f, .4f, .6f)),
        InsertDef("Ring Mod", listOf("Freq"), listOf(.4f)),
        InsertDef("Fold", listOf("Fold", "Symm"), listOf(.3f, .5f)),
        InsertDef("Tape", listOf("Drive", "Wobble", "Tone"), listOf(.3f, .3f, .6f)),
        InsertDef("Width", listOf("Width", "BassMono"), listOf(.6f, .5f)),
        InsertDef("Tape Deck", listOf("Saturate", "Warmth", "Wow", "Flutter", "WowRate", "Age"), listOf(.3f, .4f, .3f, .25f, .4f, .15f)),
        InsertDef("Reverb", listOf("Size", "Damp", "Level"), listOf(.5f, .4f, .3f)),
        InsertDef("Sync Delay", listOf("Time", "Feedbk", "PingPong", "Tone", "Mod"), listOf(.4f, .4f, .6f, .6f, .1f)),
        InsertDef("Auto Filter", listOf("Cutoff", "Reso", "EnvAmt", "LFORate", "LFODep", "Mode"), listOf(.35f, .45f, .75f, .3f, 0f, 0f)),
        InsertDef("Transient", listOf("Attack", "Sustain", "Output"), listOf(.65f, .5f, .5f)),
        InsertDef("Vinyl", listOf("Crackle", "Hiss", "Wear", "Warp"), listOf(.3f, .2f, .3f, .1f)),
        InsertDef("Exciter", listOf("Freq", "Amount", "Air"), listOf(.5f, .3f, .2f)),
        InsertDef("Gate", listOf("Thresh", "Release", "Range"), listOf(.3f, .3f, 1f)),
    )
    /** param index of insert control c (0..5) or mix (c = 6) in slot s - same layout for tracks and master */
    fun insIndex(s: Int, c: Int): Int = when { c == 6 -> 16 + s * 4 + 3; c < 3 -> 16 + s * 4 + c; else -> 40 + s * 4 + (c - 3) }
    /** inverse of insIndex: (slot, control) or null */
    fun insSlot(i: Int, slots: Int): Pair<Int, Int>? = when {
        i in 16 until 16 + slots * 4 -> { val s = (i - 16) / 4; val j = (i - 16) % 4; s to (if (j == 3) 6 else j) }
        i in 40 until 40 + slots * 4 -> { val s = (i - 40) / 4; val j = (i - 40) % 4; if (j == 3) null else s to (3 + j) }
        else -> null
    }
    fun insName(ty: Int, c: Int): String = if (ty <= 0) "" else if (c == 6) "Mix" else inserts[ty].params.getOrElse(c) { "" }
    fun insDefault(ty: Int, c: Int): Float = if (c == 6) 1f else inserts[ty].defaults.getOrElse(c) { .5f }
    private val syncDivs = listOf("1/32", "1/16", "3/32", "1/8", "3/16", "1/4", "3/8", "1/2")
    fun formatInsert(ty: Int, c: Int, v: Float): String = when {
        c == 6 -> "${(v * 100).roundToInt()}%"
        ty == 1 && c == 2 -> if (v < .33f) "LP" else if (v < .66f) "BP" else "HP"
        ty == 17 && c == 5 -> if (v < .33f) "LP" else if (v < .66f) "BP" else "HP"
        ty == 8 && c == 2 -> if (v < .5f) "Trem" else "Pan"
        ty == 7 -> { val db = ((v - .5f) * 24f).roundToInt(); if (db > 0) "+${db}dB" else "${db}dB" }
        ty == 18 && c < 2 -> { val db = ((v - .5f) * 24f).roundToInt(); if (db > 0) "+${db}dB" else "${db}dB" }
        ty == 9 && c == 0 -> "${(10.0 * Math.pow(60.0, v.toDouble())).roundToInt()}ms"
        ty == 13 && c == 0 -> "${(v * 250).roundToInt()}%"
        ty == 16 && c == 0 -> syncDivs[(v * 7.99f).toInt().coerceIn(0, 7)]
        ty == 14 && c == 4 -> String.format("%.2fHz", 0.15 * Math.pow(2.5 / 0.15, v.toDouble()))
        ty == 21 && c == 0 -> "${(-70f + v * 70f).roundToInt()}dB"
        else -> (v * 100).roundToInt().toString()
    }
    val wtNames = listOf("Basic", "PWM", "Sync Saw", "Sync Sine", "Formant", "Vowels", "Harmonic", "Odd Build",
        "Saw Build", "Organ", "Bell", "FM 1:1", "FM 1:2", "FM 1:3", "Wavefold", "Drive",
        "Bit Saw", "Noise Spec", "Chebyshev", "Comb", "Reso Sweep", "Tilt", "PPG Steps", "Octaves",
        "Asym Pulse", "Phase Dist", "Choir", "Glass", "Metallic", "Gaps", "Drift", "Ring")
    val resNames = listOf("1/16", "1/32", "1/64")
    val trackDefaults = listOf(.75f, .5f, 0f, 0f)
    val masterParams = listOf("DlyTime", "DlyFdbk", "DlyTone", "DlyLvl", "RevSize", "RevDamp", "RevLvl", "Drive", "Volume",
        "Comp", "Speed", "Key", "CmpMix")
    val masterDefaults = listOf(.3f, .4f, .6f, .6f, .6f, .4f, .6f, 0f, .8f, .5f, .4f, 0f, 0f)
    val lfoWaves = listOf("Sine", "Triangle", "Saw up", "Saw down", "Square", "S&H", "Random")
    val lfoDivs = listOf("1/32", "1/16", "1/8", "1/4", "1/2", "1 bar", "2 bars", "4 bars", "8 bars")
    fun lfoRate(sync: Boolean, v: Float): String =
        if (sync) lfoDivs[(v * 8.99f).toInt().coerceIn(0, 8)]
        else { val hz = 0.02 * Math.pow(1000.0, v.toDouble()); if (hz < 1) String.format("%.2fHz", hz) else String.format("%.1fHz", hz) }

    /** performance FX library: engine id -> pad label (\n = line break). 11 is the XY filter. */
    val fxLib: List<Pair<Int, String>> = listOf(
        0 to "REPEAT\n1/4", 1 to "REPEAT\n1/8", 2 to "REPEAT\n1/16", 3 to "REPEAT\n1/32", 12 to "REPEAT\n1/8T", 13 to "REPEAT\n1/16T",
        14 to "GLITCH", 4 to "REVERSE", 5 to "TAPE\nSTOP", 15 to "HALF\nSPEED", 6 to "GATE\n1/16", 16 to "PUMP\n1/4",
        7 to "CRUSH", 22 to "DISTORT", 20 to "RING\nMOD", 21 to "FLANGER", 17 to "KILL\nLOW", 18 to "KILL\nMID", 19 to "KILL\nHIGH",
        8 to "DUB\nTHROW", 9 to "FREEZE", 10 to "LO-FI", 23 to "MONO", 24 to "WIDE")
    fun fxName(id: Int) = fxLib.firstOrNull { it.first == id }?.second ?: ""
    fun fxColor(id: Int): Int = when (id) {
        0, 1, 2, 3, 12, 13, 14 -> 0xFFFF6B5A.toInt(); 4, 5, 15 -> 0xFFFFA94D.toInt(); 6, 16 -> 0xFFF5E663.toInt()
        7, 22, 20 -> 0xFF6FE07A.toInt(); 21, 17, 18, 19 -> 0xFF4FD6C8.toInt(); 8, 9 -> 0xFF5AA9FF.toInt(); else -> 0xFFA884FF.toInt()
    }
    val defaultFxSlots = intArrayOf(0, 1, 2, 4, 5, 14, 6, 16, 7, 8, 9, 17)
    val vowels = listOf("A", "E", "I", "O", "U")
    fun vowelName(v: Float) = vowels[(v * 4f + .5f).toInt().coerceIn(0, 4)]

    val conditions: List<String> = buildList {
        addAll(listOf("—", "FILL", "!FILL", "PRE", "!PRE", "NEI", "!NEI", "1ST", "!1ST"))
        for (b in 2..8) for (a in 1..b) add("$a:$b")
    }
    val chords = listOf("—", "maj", "min", "maj7", "min7", "sus4", "5th", "oct", "7")
    val fmRatios = listOf("0.5", "1", "1.5", "2", "2.5", "3", "3.5", "4", "5", "6", "7", "9")
    fun usesSample(m: Int) = m == 9 || m == 11 || m == 20
    val delaySteps = listOf("1/16", "1/8", "3/16", "1/4", "3/8", "1/2", "3/4", "1/1")
    private val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    fun noteName(n: Int) = noteNames[((n % 12) + 12) % 12] + (n / 12 - 1)

    fun paramName(machine: Int, i: Int): String = when {
        i in 24..39 -> machines[machine].params2.getOrElse(i - 24) { "" }
        i >= 16 -> ""
        i >= 12 -> trackParams[i - 12]
        else -> machines[machine].params.getOrElse(i) { "" }
    }
    fun paramDefault(machine: Int, i: Int): Float = when {
        i in 24..39 -> machines[machine].defaults2.getOrElse(i - 24) { .5f }
        i >= 16 -> .5f
        i >= 12 -> trackDefaults[i - 12]
        else -> machines[machine].defaults.getOrElse(i) { 0.5f }
    }
    val fm4Algos = listOf("1 Stack", "2 Y-branch", "3 Dual mod", "4 Two stacks", "5 One→three", "6 Pair+2", "7 Stack+1", "8 Additive")
    val fm4Ratios = listOf("0.5", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "14", "16")
    private fun waveName(v: Float): String { val seg = v * 3f; val n = listOf("Saw", "Sq", "Tri", "Sin"); val i = seg.toInt().coerceIn(0, 3); val f = seg - i
        return if (f < .08f || i == 3) n[i] else if (f > .92f) n[i + 1] else "${n[i]}>${n[i + 1]}" }

    fun formatParam(machine: Int, i: Int, v: Float): String {
        val name = paramName(machine, i)
        return when {
            i == 13 -> { val p = ((v - .5f) * 200).roundToInt(); if (p == 0) "C" else if (p < 0) "L${-p}" else "R$p" }
            (machine == 9 || machine == 20) && i == 0 -> { val s = ((v - .5f) * 48).roundToInt(); if (s > 0) "+$s" else "$s" }
            (machine == 9 || machine == 20) && (i == 4 || i == 8 || i == 10) -> if (v > .5f) "On" else "Off"
            (machine == 9 || machine == 20) && i == 11 -> "${(5.0 * Math.pow(200.0, v.toDouble())).roundToInt()}ms"
            (machine == 9 || machine == 20) && i == 5 -> { val p = ((v - .5f) * 200).roundToInt(); if (p == 0) "Off" else if (p < 0) "LP${-p}" else "HP$p" }
            (machine == 9 || machine == 20) && i == 3 -> if (v >= .99f) "Hold" else (v * 100).roundToInt().toString()
            name == "Ratio" && machine == 4 -> String.format("%.2f", .5f + v * 7.5f)
            machine == 22 && i == 0 -> fm4Algos[(v * 7.99f).toInt().coerceIn(0, 7)]
            machine == 22 && i in 2..9 && i % 2 == 0 -> fm4Ratios[(v * 14.99f).toInt().coerceIn(0, 14)]
            machine == 22 && i == 36 -> if (v >= .99f) "Off" else (v * 100).roundToInt().toString()
            machine == 23 && (i == 0 || i == 1) -> waveName(v)
            machine == 23 && i == 2 -> { val st = ((v - .5f) * 48f).roundToInt(); if (st > 0) "+$st" else "$st" }
            machine == 23 && i == 3 -> { val c = ((v - .5f) * 100f).roundToInt(); if (c > 0) "+${c}c" else "${c}c" }
            machine == 23 && i == 9 -> { val p = ((v - .5f) * 200f).roundToInt(); if (p > 0) "+$p" else "$p" }
            machine == 23 && i == 32 -> listOf("LP12", "LP24", "BP", "HP")[(v * 3.99f).toInt().coerceIn(0, 3)]
            machine == 23 && i == 35 -> if (v > .5f) "On" else "Off"
            machine == 23 && i == 36 -> "${1 + (v * 2.99f).toInt().coerceIn(0, 2)}x"
            machine == 24 && i == 0 -> wtNames[(v * 31.99f).toInt().coerceIn(0, 31)]
            machine == 24 && i == 1 -> String.format("%.1f", 1f + v * 15f)
            machine == 24 && (i == 2 || i == 10) -> { val p = ((v - .5f) * 200f).roundToInt(); if (p > 0) "+$p" else "$p" }
            machine == 24 && i == 6 -> "${1 + (v * 3.99f).toInt().coerceIn(0, 3)}x"
            machine == 24 && i == 36 -> listOf("LP12", "LP24", "BP", "HP")[(v * 3.99f).toInt().coerceIn(0, 3)]
            machine == 11 && i == 4 -> { val st = ((v - .5f) * 48).roundToInt(); if (st > 0) "+$st" else "$st" }
            machine == 11 && i == 8 -> { val p = ((v - .5f) * 200).roundToInt(); if (p == 0) "Stop" else if (p < 0) "<$p" else ">$p" }
            machine == 12 && i == 0 -> fmRatios[(v * 11.99f).toInt().coerceIn(0, 11)]
            machine == 17 && i == 0 -> fmRatios[(v * 11.99f).toInt().coerceIn(0, 11)]
            machine == 18 && i == 0 -> listOf("Saw", "Square", "Reso")[(v * 2.99f).toInt().coerceIn(0, 2)]
            machine == 14 && i == 5 -> if (v > .5f) "On" else "Off"
            machine == 14 && i == 2 -> { val o = ((v - .5f) * 8f); String.format("%+.1f", o) }
            (machine == 16 || machine == 19 || machine == 21) && i == 0 -> vowelName(v)
            (machine == 19 && i == 1) || (machine == 16 && i == 5) -> { val p = ((v - .5f) * 200).roundToInt(); if (p > 0) "+$p" else "$p" }
            else -> (v * 100).roundToInt().toString()
        }
    }
    fun formatMaster(i: Int, v: Float): String = when (i) {
        0 -> delaySteps[(v * 7.99f).toInt().coerceIn(0, 7)]
        9 -> "${(v * 100).roundToInt()}%"
        10 -> "${(30.0 * Math.pow(800.0 / 30.0, v.toDouble())).roundToInt()}ms"
        11 -> { val k = (v * 8f).roundToInt(); if (k == 0) "Self" else "T$k" }
        12 -> if (v <= 0.001f) "Off" else "${(v * 100).roundToInt()}%"
        else -> (v * 100).roundToInt().toString()
    }
}

class StepData {
    var on = false; var vel = 100; var prob = 100; var cond = 0; var ratchet = 1; var chord = 0
    var note = 60; var micro = 0; var len = 1f
    val extra = IntArray(3) { -1 }   // extra chord notes
    val lock = FloatArray(TRACK_PARAMS) { -1f }
    fun copyFrom(o: StepData) {
        on = o.on; vel = o.vel; prob = o.prob; cond = o.cond; ratchet = o.ratchet; chord = o.chord
        note = o.note; micro = o.micro; len = o.len; o.lock.copyInto(lock); o.extra.copyInto(extra)
    }
    fun isDefault() = !on && vel == 100 && prob == 100 && cond == 0 && ratchet == 1 && chord == 0 &&
        note == 60 && micro == 0 && len == 1f && lock.all { it < 0f } && extra.all { it < 0 }
    fun clearExtra() { extra.fill(-1) }
    fun addNote(n: Int): Boolean {
        if (n == note || extra.contains(n)) return true
        val i = extra.indexOf(-1); if (i < 0) return false
        extra[i] = n; return true
    }
    fun noteCount() = 1 + extra.count { it >= 0 }
    fun hasLocks() = lock.any { it >= 0f }
}

class PatternData {
    val len = IntArray(TRACKS) { 16 }
    val res = IntArray(TRACKS)   // 0 = 1/16, 1 = 1/32, 2 = 1/64
    val steps = Array(TRACKS) { Array(MAX_STEPS) { StepData() } }
    fun copyFrom(o: PatternData) {
        o.len.copyInto(len); o.res.copyInto(res)
        for (t in 0 until TRACKS) for (i in 0 until MAX_STEPS) steps[t][i].copyFrom(o.steps[t][i])
    }
}

class TrackData {
    var machine = 0
    val params = FloatArray(TRACK_PARAMS) { .5f }
    var mute = false
    var solo = false
    val insType = IntArray(2)
    var sampleUri: String? = null
    var sampleName: String? = null
    /** folder path (document ids, root first) the sample was browsed from; prev/next stay in this folder */
    var sampleDir: List<String> = listOf()
    var sampleDirName: String? = null
    var slices: IntArray = intArrayOf(0)
    var sliceSens = .6f
    fun setMachineDefaults(m: Int) {
        machine = m
        for (i in 0 until 12) params[i] = Defs.paramDefault(m, i)
        for (i in 24 until 40) params[i] = Defs.paramDefault(m, i)
    }
}

class LfoData {
    var wave = 0; var rate = .4f; var sync = true; var retrig = false
    val dest = IntArray(3) { -1 }
    val depth = FloatArray(3)
}

class Project {
    var name = "untitled"
    var bpm = 120f
    var swing = 50f
    val master = FloatArray(MASTER_PARAMS) { i -> Defs.masterDefaults.getOrElse(i) { if (i in 16 until 32 && (i - 16) % 4 == 3) 1f else .5f } }
    val tracks = Array(TRACKS) { TrackData() }
    val patterns = Array(PATTERNS) { PatternData() }
    val songPat = ArrayList<Int>()
    val songRep = ArrayList<Int>()
    var songMode = false
    var songLoop = true
    val lfos = Array(4) { LfoData() }
    val fxSlots = Defs.defaultFxSlots.copyOf()

    fun pushLfo(k: Int) {
        val l = lfos[k]
        Native.setLfo(k, l.wave, l.rate, l.sync, l.retrig)
        for (d in 0 until 3) Native.setLfoDest(k, d, l.dest[d], l.depth[d])
    }
    /** name of a track parameter, including the insert slots (16..23) */
    fun paramName(t: Int, i: Int): String {
        val sc = Defs.insSlot(i, 2) ?: return Defs.paramName(tracks[t].machine, i)
        val n = Defs.insName(tracks[t].insType[sc.first], sc.second)
        return if (n.isEmpty()) "" else "${if (sc.first == 0) "A" else "B"} $n"
    }
    fun paramDefault(t: Int, i: Int): Float {
        val sc = Defs.insSlot(i, 2) ?: return Defs.paramDefault(tracks[t].machine, i)
        return Defs.insDefault(tracks[t].insType[sc.first], sc.second)
    }
    fun formatParam(t: Int, i: Int, v: Float): String {
        val sc = Defs.insSlot(i, 2) ?: return Defs.formatParam(tracks[t].machine, i, v)
        return Defs.formatInsert(tracks[t].insType[sc.first], sc.second, v)
    }
    // ---------------- master FX chain (master params 16..31)
    val mfxType = IntArray(4)
    fun masterParamName(i: Int): String {
        if (i < Defs.masterParams.size) return Defs.masterParams[i]
        val sc = Defs.insSlot(i, 4) ?: return ""
        val n = Defs.insName(mfxType[sc.first], sc.second)
        return if (n.isEmpty()) "" else "FX${sc.first + 1} $n"
    }
    fun masterParamDefault(i: Int): Float {
        if (i < Defs.masterDefaults.size) return Defs.masterDefaults[i]
        val sc = Defs.insSlot(i, 4) ?: return .5f
        return Defs.insDefault(mfxType[sc.first], sc.second)
    }
    fun formatMasterParam(i: Int, v: Float): String {
        if (i < 16) return Defs.formatMaster(i, v)
        val sc = Defs.insSlot(i, 4) ?: return (v * 100).roundToInt().toString()
        return Defs.formatInsert(mfxType[sc.first], sc.second, v)
    }
    fun setMasterFx(slot: Int, type: Int) {
        mfxType[slot] = type
        for (c in 0..6) { val i = Defs.insIndex(slot, c); master[i] = Defs.insDefault(type, c); Native.setMaster(i, master[i]) }
        Native.setMasterFx(slot, type)
    }
    fun setInsert(t: Int, slot: Int, type: Int) {
        val tr = tracks[t]
        tr.insType[slot] = type
        for (c in 0..6) { val i = Defs.insIndex(slot, c); tr.params[i] = Defs.insDefault(type, c); Native.setParam(t, i, tr.params[i]) }
        Native.setInsert(t, slot, type)
    }
    fun destName(d: Int): String = when {
        d < 0 -> "— none —"
        d < 1000 -> { val t = d / DEST_STRIDE; val i = d % DEST_STRIDE; "T${t + 1} ${paramName(t, i).ifEmpty { "(unused)" }}" }
        else -> "Master ${masterParamName(d - 1000).ifEmpty { "(unused)" }}"
    }

    // ---------------- engine sync
    fun pushStep(p: Int, t: Int, i: Int) {
        val s = patterns[p].steps[t][i]
        pushStepFields(p, t, i)
        for (k in 0 until TRACK_PARAMS) Native.setLock(p, t, i, k, s.lock[k])
    }
    fun pushStepFields(p: Int, t: Int, i: Int) {
        val s = patterns[p].steps[t][i]
        Native.setStep(p, t, i, if (s.on) 1 else 0, s.vel, s.prob, s.cond, s.ratchet, s.chord, s.note, s.micro, s.len,
            s.extra[0], s.extra[1], s.extra[2])
    }
    fun pushSong(startRow: Int = 0) {
        Native.setSong(songPat.toIntArray(), songRep.toIntArray())
        Native.setSongMode(songMode && songPat.isNotEmpty(), songLoop, startRow)
    }
    fun pushPattern(p: Int) {
        for (t in 0 until TRACKS) pushPatternTrack(p, t)
    }
    fun pushPatternTrack(p: Int, t: Int) {
        Native.setLength(p, t, patterns[p].len[t]); Native.setRes(p, t, patterns[p].res[t])
        for (i in 0 until MAX_STEPS) pushStep(p, t, i)
    }
    fun pushTrack(t: Int, withMachine: Boolean) {
        val tr = tracks[t]
        if (withMachine) Native.setMachine(t, tr.machine)
        for (i in 0 until TRACK_PARAMS) Native.setParam(t, i, tr.params[i])
        Native.setMute(t, tr.mute)
        Native.setSolo(t, tr.solo)
        Native.setInsert(t, 0, tr.insType[0]); Native.setInsert(t, 1, tr.insType[1])
        Native.setSlices(t, tr.slices)
    }
    fun pushAll() {
        Native.setBpm(bpm); Native.setSwing(swing)
        for (i in 0 until MASTER_PARAMS) Native.setMaster(i, master[i])
        for (s in 0 until 4) Native.setMasterFx(s, mfxType[s])
        for (t in 0 until TRACKS) pushTrack(t, true)
        // the engine starts from empty patterns, so only non-empty steps need sending
        Native.clearPatterns()
        for (p in 0 until PATTERNS) for (t in 0 until TRACKS) {
            Native.setLength(p, t, patterns[p].len[t]); Native.setRes(p, t, patterns[p].res[t])
            for (i in 0 until MAX_STEPS) if (!patterns[p].steps[t][i].isDefault()) pushStep(p, t, i)
        }
        pushSong()
        for (k in 0 until 4) pushLfo(k)
    }

    // ---------------- JSON
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("format", "tinybox-1"); o.put("name", name); o.put("bpm", bpm.toDouble()); o.put("swing", swing.toDouble())
        o.put("master", JSONArray(master.map { it.toDouble() }))
        val ta = JSONArray()
        for (tr in tracks) {
            val j = JSONObject()
            j.put("machine", tr.machine); j.put("mute", tr.mute); j.put("solo", tr.solo)
            j.put("ins", JSONArray(tr.insType.toList()))
            j.put("params", JSONArray(tr.params.map { it.toDouble() }))
            tr.sampleUri?.let { j.put("sampleUri", it) }
            tr.sampleName?.let { j.put("sampleName", it) }
            if (tr.sampleDir.isNotEmpty()) j.put("sampleDir", JSONArray(tr.sampleDir))
            tr.sampleDirName?.let { j.put("sampleDirName", it) }
            j.put("slices", JSONArray(tr.slices.toList()))
            j.put("sliceSens", tr.sliceSens.toDouble())
            ta.put(j)
        }
        o.put("tracks", ta)
        val pa = JSONArray()
        for (p in patterns) {
            val j = JSONObject()
            j.put("len", JSONArray(p.len.toList()))
            j.put("res", JSONArray(p.res.toList()))
            val sa = JSONArray()
            for (t in 0 until TRACKS) for (i in 0 until MAX_STEPS) {
                val s = p.steps[t][i]
                if (s.isDefault()) continue
                val sj = JSONObject()
                sj.put("t", t); sj.put("i", i); sj.put("on", s.on); sj.put("vel", s.vel); sj.put("prob", s.prob)
                sj.put("cond", s.cond); sj.put("rat", s.ratchet); sj.put("chord", s.chord); sj.put("note", s.note)
                sj.put("micro", s.micro); sj.put("len", s.len.toDouble())
                if (s.extra.any { it >= 0 }) sj.put("ex", JSONArray(s.extra.toList()))
                if (s.hasLocks()) {
                    val la = JSONArray()
                    for (k in 0 until TRACK_PARAMS) if (s.lock[k] >= 0f) la.put(JSONArray(listOf(k, s.lock[k].toDouble())))
                    sj.put("locks", la)
                }
                sa.put(sj)
            }
            j.put("steps", sa)
            pa.put(j)
        }
        o.put("patterns", pa)
        val sa = JSONArray()
        for (k in songPat.indices) sa.put(JSONArray(listOf(songPat[k], songRep[k])))
        o.put("song", sa); o.put("songMode", songMode); o.put("songLoop", songLoop)
        val la = JSONArray()
        for (l in lfos) {
            val j = JSONObject()
            j.put("wave", l.wave); j.put("rate", l.rate.toDouble()); j.put("sync", l.sync); j.put("retrig", l.retrig)
            j.put("dest", JSONArray(l.dest.toList())); j.put("depth", JSONArray(l.depth.map { it.toDouble() }))
            la.put(j)
        }
        o.put("lfos", la)
        o.put("destStride", DEST_STRIDE)
        o.put("mfx", JSONArray(mfxType.toList()))
        o.put("masterVer", 2)
        o.put("fxSlots", JSONArray(fxSlots.toList()))
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Project {
            val pr = Project()
            pr.name = o.optString("name", "untitled")
            pr.bpm = o.optDouble("bpm", 120.0).toFloat()
            pr.swing = o.optDouble("swing", 50.0).toFloat()
            o.optJSONArray("master")?.let { a -> for (i in 0 until minOf(a.length(), MASTER_PARAMS)) pr.master[i] = a.getDouble(i).toFloat() }
            if (o.optInt("masterVer", 1) < 2) {   // older projects: new compressor starts at defaults, off
                for (i in 9 until MASTER_PARAMS) pr.master[i] = if (i < Defs.masterDefaults.size) Defs.masterDefaults[i] else if (i in 16 until 32 && (i - 16) % 4 == 3) 1f else .5f
            }
            o.optJSONArray("mfx")?.let { a -> for (s in 0 until minOf(4, a.length())) pr.mfxType[s] = a.getInt(s).coerceIn(0, Defs.inserts.size - 1) }
            o.optJSONArray("tracks")?.let { ta ->
                for (t in 0 until minOf(ta.length(), TRACKS)) {
                    val j = ta.getJSONObject(t); val tr = pr.tracks[t]
                    tr.machine = j.optInt("machine", 0).coerceIn(0, Defs.machines.size - 1)
                    tr.mute = j.optBoolean("mute", false)
                    tr.solo = j.optBoolean("solo", false)
                    j.optJSONArray("ins")?.let { a -> for (s in 0 until minOf(2, a.length())) tr.insType[s] = a.getInt(s).coerceIn(0, Defs.inserts.size - 1) }
                    j.optJSONArray("params")?.let { a -> for (i in 0 until minOf(a.length(), TRACK_PARAMS)) tr.params[i] = a.getDouble(i).toFloat() }
                    tr.sampleUri = if (j.has("sampleUri")) j.getString("sampleUri") else null
                    tr.sampleName = if (j.has("sampleName")) j.getString("sampleName") else null
                    j.optJSONArray("sampleDir")?.let { a -> tr.sampleDir = List(a.length()) { a.getString(it) } }
                    tr.sampleDirName = if (j.has("sampleDirName")) j.getString("sampleDirName") else null
                    j.optJSONArray("slices")?.let { a -> tr.slices = IntArray(a.length()) { a.getInt(it) } }
                    if (tr.slices.isEmpty()) tr.slices = intArrayOf(0)
                    tr.sliceSens = j.optDouble("sliceSens", .6).toFloat()
                }
            }
            o.optJSONArray("patterns")?.let { pa ->
                for (p in 0 until minOf(pa.length(), PATTERNS)) {
                    val j = pa.getJSONObject(p); val pd = pr.patterns[p]
                    j.optJSONArray("len")?.let { a -> for (t in 0 until minOf(a.length(), TRACKS)) pd.len[t] = a.getInt(t).coerceIn(1, MAX_STEPS) }
                    j.optJSONArray("res")?.let { a -> for (t in 0 until minOf(a.length(), TRACKS)) pd.res[t] = a.getInt(t).coerceIn(0, 2) }
                    j.optJSONArray("steps")?.let { sa ->
                        for (k in 0 until sa.length()) {
                            val sj = sa.getJSONObject(k)
                            val t = sj.getInt("t"); val i = sj.getInt("i")
                            if (t !in 0 until TRACKS || i !in 0 until MAX_STEPS) continue
                            val s = pd.steps[t][i]
                            s.on = sj.optBoolean("on"); s.vel = sj.optInt("vel", 100); s.prob = sj.optInt("prob", 100)
                            s.cond = sj.optInt("cond", 0); s.ratchet = sj.optInt("rat", 1); s.chord = sj.optInt("chord", 0)
                            s.note = sj.optInt("note", 60); s.micro = sj.optInt("micro", 0); s.len = sj.optDouble("len", 1.0).toFloat()
                            sj.optJSONArray("ex")?.let { ea -> for (q in 0 until minOf(3, ea.length())) s.extra[q] = ea.getInt(q) }
                            sj.optJSONArray("locks")?.let { la ->
                                for (q in 0 until la.length()) {
                                    val e = la.getJSONArray(q); val idx = e.getInt(0)
                                    if (idx in 0 until TRACK_PARAMS) s.lock[idx] = e.getDouble(1).toFloat()
                                }
                            }
                        }
                    }
                }
            }
            o.optJSONArray("song")?.let { sa ->
                for (k in 0 until minOf(sa.length(), 64)) {
                    val e = sa.getJSONArray(k)
                    pr.songPat.add(e.getInt(0).coerceIn(0, PATTERNS - 1)); pr.songRep.add(e.getInt(1).coerceIn(1, 64))
                }
            }
            pr.songMode = o.optBoolean("songMode", false)
            pr.songLoop = o.optBoolean("songLoop", true)
            o.optJSONArray("lfos")?.let { la ->
                for (k in 0 until minOf(4, la.length())) {
                    val j = la.getJSONObject(k); val l = pr.lfos[k]
                    l.wave = j.optInt("wave", 0).coerceIn(0, 6); l.rate = j.optDouble("rate", .4).toFloat()
                    l.sync = j.optBoolean("sync", true); l.retrig = j.optBoolean("retrig", false)
                    val oldStride = o.optInt("destStride", 16)
                    j.optJSONArray("dest")?.let { a -> for (d in 0 until minOf(3, a.length())) {
                        val v = a.getInt(d)
                        l.dest[d] = if (v in 0 until 1000 && oldStride != DEST_STRIDE) (v / oldStride) * DEST_STRIDE + v % oldStride else v
                    } }
                    j.optJSONArray("depth")?.let { a -> for (d in 0 until minOf(3, a.length())) l.depth[d] = a.getDouble(d).toFloat() }
                }
            }
            o.optJSONArray("fxSlots")?.let { a -> for (i in 0 until minOf(12, a.length())) pr.fxSlots[i] = a.getInt(i) }
            return pr
        }

        /** A small starter kit + beat so the app makes sound straight away. */
        fun demo(): Project {
            val pr = Project()
            pr.name = "demo"
            val kit = intArrayOf(0, 1, 2, 3, 6, 7, 9, 10)
            for (t in 0 until TRACKS) {
                val tr = pr.tracks[t]
                tr.setMachineDefaults(kit[t])
                for (i in 0 until 4) tr.params[12 + i] = Defs.trackDefaults[i]
            }
            pr.tracks[2].params[13] = .62f
            pr.tracks[4].params[15] = .35f
            pr.tracks[5].params[15] = .45f; pr.tracks[5].params[12] = .55f
            pr.tracks[7].params[14] = .35f; pr.tracks[7].params[15] = .3f; pr.tracks[7].params[12] = .6f
            val p = pr.patterns[0]
            for (i in 0 until 16 step 4) p.steps[0][i].on = true
            p.steps[0][14].apply { on = true; prob = 50; vel = 80 }
            p.steps[1][4].on = true; p.steps[1][12].on = true
            p.steps[1][15].apply { on = true; vel = 50; cond = Defs.conditions.indexOf("4:4") }
            for (i in 0 until 16) p.steps[2][i].apply {
                on = true; vel = if (i % 4 == 2) 110 else 70
                if (i % 2 == 1) { prob = 65; micro = -2 }
            }
            p.steps[2][7].ratchet = 3
            p.steps[3][12].apply { on = true; cond = Defs.conditions.indexOf("2:2") }
            p.steps[4][3].on = true; p.steps[4][10].on = true; p.steps[4][11].apply { on = true; micro = 4; vel = 80; lock[0] = .38f }
            p.steps[5][0].apply { on = true; cond = Defs.conditions.indexOf("1:2") }
            val bass = intArrayOf(36, -1, 36, -1, 39, -1, -1, 36, -1, 43, -1, 36, 41, -1, 39, -1)
            for (i in 0 until 16) if (bass[i] >= 0) p.steps[7][i].apply { on = true; note = bass[i]; len = .75f }
            p.steps[7][0].lock[3] = .6f
            pr.tracks[7].params[3] = .3f; pr.tracks[7].params[5] = .5f; pr.tracks[7].params[8] = .2f; pr.tracks[7].params[9] = .2f
            // pattern B: variation
            pr.patterns[1].copyFrom(p)
            pr.patterns[1].steps[0][10].on = true
            pr.patterns[1].steps[1][4].ratchet = 2
            pr.songPat.addAll(listOf(0, 1)); pr.songRep.addAll(listOf(2, 2))
            return pr
        }
    }
}

