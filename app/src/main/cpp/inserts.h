// TinyBox - per-track insert effects (2 slots per track)
// params (all 0..1): p[0..2] = controls 1-3, p[3] = mix, px[0..2] = controls 4-6
#pragma once
#include "dsp.h"
#include <vector>
#include <atomic>
#include <cstring>

enum InsertType {
    INS_OFF = 0, INS_FILTER, INS_DRIVE, INS_CRUSH, INS_CHORUS, INS_PHASER, INS_COMP, INS_EQ,
    INS_TREM, INS_ECHO, INS_RING, INS_FOLD, INS_TAPE, INS_WIDTH,
    INS_TAPEDECK, INS_REVERB, INS_SYNCDLY, INS_AUTOFILT, INS_TRANSIENT, INS_VINYL, INS_EXCITER, INS_GATE,
    INS_COUNT
};

// samples per 1/16 step, updated by the engine every block (for tempo-synced inserts)
inline std::atomic<float> g_insertSps{6000.f};

struct MiniVerb {
    std::vector<float> c[8], a[4]; int ci[8] = {0}, ai[4] = {0}; float cs[8] = {0};
    void prepare(float sr) {
        const int cl[4] = {1116, 1188, 1277, 1356}, al[2] = {556, 441};
        float k = sr / 44100.f * 0.8f;
        for (int i = 0; i < 4; ++i) { c[i].assign((int)(cl[i] * k), 0.f); c[i + 4].assign((int)((cl[i] + 23) * k), 0.f); }
        for (int i = 0; i < 2; ++i) { a[i].assign((int)(al[i] * k), 0.f); a[i + 2].assign((int)((al[i] + 23) * k), 0.f); }
    }
    void clear() { for (auto &v : c) std::fill(v.begin(), v.end(), 0.f); for (auto &v : a) std::fill(v.begin(), v.end(), 0.f); for (float &x : cs) x = 0; }
    inline void tick(float in, float fb, float damp, float &oL, float &oR) {
        oL = oR = 0.f;
        for (int i = 0; i < 8; ++i) {
            float o = c[i][ci[i]]; cs[i] = o * (1.f - damp) + cs[i] * damp;
            c[i][ci[i]] = in + cs[i] * fb; if (++ci[i] >= (int)c[i].size()) ci[i] = 0;
            if (i < 4) oL += o; else oR += o;
        }
        for (int i = 0; i < 4; ++i) {
            float &x = i < 2 ? oL : oR;
            float bo = a[i][ai[i]]; float o = -x + bo; a[i][ai[i]] = x + bo * 0.5f; if (++ai[i] >= (int)a[i].size()) ai[i] = 0; x = o;
        }
    }
};

struct Insert {
    std::atomic<int> type{0};
    int lastType = -1;
    float sr = 48000.f;
    SVF fl, fr, eqLoL, eqLoR, eqHiL, eqHiR;
    OnePole tl, tr;
    std::vector<float> bl, br; int w = 0;
    float lfo = 0.f, env = 0.f, crL = 0.f, crR = 0.f; int crC = 0;
    float apL[6] = {0}, apR[6] = {0}, fbL = 0.f, fbR = 0.f, ringPh = 0.f;
    int ctr = 0; float lastP[4] = {-1, -1, -1, -1};
    // tape deck / vinyl / dynamics state
    OnePole preL, preR, deL, deR, hissF, dropF, flutN; SVF bumpL, bumpR;
    float wowPh = 0, flPh = 0, drift = 0, driftT = 0, ageG = 1.f, ageT = 0, envF = 0, envS = 0, gateG = 0, crackle = 0;
    Rng rng{2024};
    MiniVerb verb;

    static constexpr int BUF = 65536; // ~1.36 s at 48 kHz

    void prepare(float s) {
        sr = s;
        bl.assign(BUF, 0.f); br.assign(BUF, 0.f);
        verb.prepare(s);
        reset();
    }
    void reset() {
        fl.reset(); fr.reset(); eqLoL.reset(); eqLoR.reset(); eqHiL.reset(); eqHiR.reset();
        tl.z = tr.z = 0.f;
        std::fill(bl.begin(), bl.end(), 0.f); std::fill(br.begin(), br.end(), 0.f);
        w = 0; lfo = 0; env = 0; crL = crR = 0; crC = 0; fbL = fbR = 0; ringPh = 0;
        std::memset(apL, 0, sizeof(apL)); std::memset(apR, 0, sizeof(apR));
        for (float &x : lastP) x = -1.f;
        preL.z = preR.z = deL.z = deR.z = hissF.z = dropF.z = flutN.z = 0.f; bumpL.reset(); bumpR.reset();
        wowPh = flPh = drift = driftT = 0; ageG = 1.f; ageT = 0; envF = envS = 0; gateG = 0; crackle = 0;
        verb.clear();
    }
    inline float readBuf(const std::vector<float> &b, float d) const {
        float rp = (float)w - d; while (rp < 0) rp += BUF;
        int i0 = (int)rp & (BUF - 1); float f = rp - std::floor(rp); int i1 = (i0 + 1) & (BUF - 1);
        return b[i0] + (b[i1] - b[i0]) * f;
    }
    static inline float allpass(float x, float &z, float a) { float y = -a * x + z; z = x + a * y; return y; }

    void process(float *L, float *R, int n, const float *p, const float *px) {
        const int t = type.load(std::memory_order_relaxed);
        if (t != lastType) { reset(); lastType = t; }
        if (t <= INS_OFF || t >= INS_COUNT) return;
        const float mix = clampf(p[3], 0.f, 1.f);
        if (mix <= 0.f) return;
        // coefficient updates (only when params moved)
        bool chg = p[0] != lastP[0] || p[1] != lastP[1] || p[2] != lastP[2];
        if (chg) {
            for (int i = 0; i < 3; ++i) lastP[i] = p[i];
            switch (t) {
                case INS_FILTER: { float fc = expo(p[0], 30.f, 18000.f), q = 0.6f + p[1] * 10.f; fl.set(fc, q, sr); fr.set(fc, q, sr); break; }
                case INS_DRIVE: tl.setLP(expo(p[1], 800.f, 18000.f), sr); tr.a = tl.a; break;
                case INS_ECHO: tl.setLP(expo(p[2], 600.f, 16000.f), sr); tr.a = tl.a; break;
                case INS_TAPE: tl.setLP(expo(p[2], 1500.f, 18000.f), sr); tr.a = tl.a; break;
                case INS_TAPEDECK:
                    preL.setLP(2500.f, sr); preR.a = deL.a = deR.a = preL.a;
                    bumpL.set(95.f, 1.1f, sr); bumpR.set(95.f, 1.1f, sr);
                    hissF.setLP(9000.f, sr); dropF.setLP(3.f, sr); flutN.setLP(12.f, sr);
                    break;
                case INS_AUTOFILT: break;
                case INS_VINYL: hissF.setLP(5000.f, sr); break;
                case INS_EXCITER: fl.set(expo(p[0], 1000.f, 10000.f), 0.7f, sr); fr.set(expo(p[0], 1000.f, 10000.f), 0.7f, sr); break;
                case INS_WIDTH: fl.set(150.f, 0.7f, sr); break;
                case INS_EQ: eqLoL.set(220.f, 0.6f, sr); eqLoR.set(220.f, 0.6f, sr); eqHiL.set(3500.f, 0.6f, sr); eqHiR.set(3500.f, 0.6f, sr); break;
                default: break;
            }
        }
        for (int i = 0; i < n; ++i) {
            const float dl = L[i], dr = R[i];
            float wl = dl, wr = dr;
            switch (t) {
                case INS_FILTER: {
                    float a, b, c;
                    fl.proc(dl, a, b, c); wl = p[2] < 0.33f ? a : (p[2] < 0.66f ? b * fl.k : c);
                    fr.proc(dr, a, b, c); wr = p[2] < 0.33f ? a : (p[2] < 0.66f ? b * fr.k : c);
                    break;
                }
                case INS_DRIVE: {
                    float g = 1.f + p[0] * 20.f, o = 0.2f + p[2] * 1.2f;
                    wl = tl.lp(softclip(dl * g)) * o; wr = tr.lp(softclip(dr * g)) * o;
                    break;
                }
                case INS_CRUSH: {
                    float levels = std::pow(2.f, 1.f + (1.f - p[0]) * 13.f);
                    int hold = 1 + (int)(p[1] * 31.f);
                    if (++crC >= hold) { crC = 0; crL = std::round(dl * levels) / levels; crR = std::round(dr * levels) / levels; }
                    wl = crL; wr = crR;
                    break;
                }
                case INS_CHORUS: {
                    lfo += expo(p[0], 0.05f, 5.f) / sr; if (lfo >= 1.f) lfo -= 1.f;
                    float base = (0.004f + p[2] * 0.02f) * sr, dep = p[1] * 0.004f * sr;
                    bl[w] = dl; br[w] = dr;
                    wl = readBuf(bl, base + dep * std::sin(kTwoPi * lfo));
                    wr = readBuf(br, base + dep * std::sin(kTwoPi * (lfo + 0.25f)));
                    w = (w + 1) & (BUF - 1);
                    break;
                }
                case INS_PHASER: {
                    lfo += expo(p[0], 0.03f, 6.f) / sr; if (lfo >= 1.f) lfo -= 1.f;
                    float m = 0.5f + 0.5f * std::sin(kTwoPi * lfo);
                    float fc = expo(0.15f + m * p[1] * 0.8f, 100.f, 8000.f);
                    float tn = std::tan(kPi * fc / sr), a = (1.f - tn) / (1.f + tn);
                    float fb = p[2] * 0.85f;
                    float xl = dl + fbL * fb, xr = dr + fbR * fb;
                    for (int k = 0; k < 6; ++k) { xl = allpass(xl, apL[k], a); xr = allpass(xr, apR[k], a); }
                    fbL = xl; fbR = xr;
                    wl = (dl + xl) * 0.7f; wr = (dr + xr) * 0.7f;
                    break;
                }
                case INS_COMP: {
                    float x = std::max(std::fabs(dl), std::fabs(dr));
                    env += (x - env) * (x > env ? 0.004f : 0.0002f);
                    float thr = -40.f + p[0] * 40.f, ratio = expo(p[1], 1.f, 20.f);
                    float lvl = 20.f * std::log10(env + 1e-9f), over = lvl - thr;
                    float gr = over > 0.f ? over * (1.f - 1.f / ratio) : 0.f;
                    float g = std::pow(10.f, (p[2] * 24.f - gr) / 20.f);
                    wl = dl * g; wr = dr * g;
                    break;
                }
                case INS_EQ: {
                    auto gdb = [](float v) { return std::pow(10.f, (v - 0.5f) * 24.f / 20.f); };
                    float gl = gdb(p[0]), gm = gdb(p[1]), gh = gdb(p[2]);
                    float lo = eqLoL.lp(dl), hi = eqHiL.hp(dl); wl = lo * gl + (dl - lo - hi) * gm + hi * gh;
                    lo = eqLoR.lp(dr); hi = eqHiR.hp(dr); wr = lo * gl + (dr - lo - hi) * gm + hi * gh;
                    break;
                }
                case INS_TREM: {
                    lfo += expo(p[0], 0.1f, 20.f) / sr; if (lfo >= 1.f) lfo -= 1.f;
                    float s = std::sin(kTwoPi * lfo);
                    if (p[2] < 0.5f) { float g = 1.f - p[1] * (0.5f - 0.5f * s); wl = dl * g; wr = dr * g; }
                    else { float pan = 0.5f + 0.5f * s * p[1]; wl = dl * std::cos(pan * kPi * 0.5f) * 1.414f; wr = dr * std::sin(pan * kPi * 0.5f) * 1.414f; }
                    break;
                }
                case INS_ECHO: {
                    float d = expo(p[0], 0.01f, 0.6f) * sr;
                    float el = readBuf(bl, d), er = readBuf(br, d);
                    float fb = p[1] * 0.9f;
                    bl[w] = dl + tl.lp(el) * fb; br[w] = dr + tr.lp(er) * fb;
                    w = (w + 1) & (BUF - 1);
                    wl = dl + el; wr = dr + er;
                    break;
                }
                case INS_RING: {
                    ringPh += expo(p[0], 20.f, 2000.f) / sr; if (ringPh >= 1.f) ringPh -= 1.f;
                    float c = std::sin(kTwoPi * ringPh); wl = dl * c; wr = dr * c;
                    break;
                }
                case INS_TAPE: {   // saturation + wow/flutter + tone
                    lfo += 0.6f / sr; if (lfo >= 1.f) lfo -= 1.f;
                    env += 7.3f / sr; if (env >= 1.f) env -= 1.f;
                    float d = (0.003f + p[1] * 0.004f * (0.5f + 0.5f * std::sin(kTwoPi * lfo)) + p[1] * 0.0004f * std::sin(kTwoPi * env)) * sr;
                    float g = 1.f + p[0] * 6.f, gn = softclip(g);
                    bl[w] = softclip(dl * g) / gn; br[w] = softclip(dr * g) / gn;
                    wl = tl.lp(readBuf(bl, d)); wr = tr.lp(readBuf(br, d));
                    w = (w + 1) & (BUF - 1);
                    break;
                }
                case INS_WIDTH: {
                    float mid = (dl + dr) * 0.5f, side = (dl - dr) * 0.5f * (p[0] * 2.5f);
                    // bass stays mono below ~150 Hz when Bass Mono is up
                    float sideLow = fl.lp(side);
                    side -= sideLow * p[1];
                    wl = mid + side; wr = mid - side;
                    break;
                }
                case INS_TAPEDECK: {
                    // 1 saturation  2 warmth  3 wow  4 flutter  5 wow rate  6 age
                    const float sat = p[0], warm = p[1], wow = p[2], flut = px[0], wowRate = expo(px[1], 0.15f, 2.5f), age = px[2];
                    // wow: slow sine + random drift; flutter: faster sine + filtered noise
                    wowPh += wowRate / sr; if (wowPh >= 1.f) wowPh -= 1.f;
                    flPh += (6.5f + age * 4.f) / sr; if (flPh >= 1.f) flPh -= 1.f;
                    if (--driftT <= 0.f) { driftT = sr * 0.25f; drift = rng.next(); }
                    float dn = flutN.lp(rng.next());
                    float d = 0.006f * sr + wow * wow * 40.f * (std::sin(kTwoPi * wowPh) + 0.4f * dropF.lp(drift))
                            + flut * 2.f * (0.7f * std::sin(kTwoPi * flPh) + dn * 3.f);
                    // record path: pre-emphasis -> asymmetric tape saturation -> de-emphasis
                    // drive rises from almost clean (g 0.25) to heavy; normalised to unity small-signal gain
                    float g = 0.25f + sat * sat * 6.f, bias = 0.12f * sat, tb = std::tanh(g * bias);
                    float gn = 1.f / (g * (1.f - tb * tb));
                    float k = sat * 1.5f;
                    float xl = dl + k * (dl - preL.lp(dl)), xr = dr + k * (dr - preR.lp(dr));
                    xl = (std::tanh(g * (xl + bias)) - std::tanh(g * bias)) * gn;
                    xr = (std::tanh(g * (xr + bias)) - std::tanh(g * bias)) * gn;
                    xl = deL.lp(xl) + (xl - deL.lp(xl)) / (1.f + k); xr = deR.lp(xr) + (xr - deR.lp(xr)) / (1.f + k);
                    bl[w] = xl; br[w] = xr;
                    float yl = readBuf(bl, d), yr = readBuf(br, d);
                    w = (w + 1) & (BUF - 1);
                    // playback: head bump + softened top, age = more HF loss, hiss and level wobble
                    yl += bumpL.bp(yl) * warm * 0.6f; yr += bumpR.bp(yr) * warm * 0.6f;
                    if (ctr++ % 64 == 0) { float fc = expo(1.f - warm * 0.45f - age * 0.4f, 3500.f, 20000.f); tl.setLP(fc, sr); tr.a = tl.a; }
                    yl = tl.lp(yl); yr = tr.lp(yr);
                    if (age > 0.f) {
                        if (--ageT <= 0.f) { ageT = sr * 0.1f; env = 1.f - std::fabs(rng.next()) * age * 0.12f; }
                        ageG += (env - ageG) * 0.0005f;
                        float hiss = hissF.lp(rng.next()) * age * 0.006f;
                        yl = yl * ageG + hiss; yr = yr * ageG + hiss;
                    }
                    wl = yl; wr = yr;
                    break;
                }
                case INS_REVERB: {
                    float in = (dl + dr) * 0.5f * 0.05f, rl, rr;
                    verb.tick(in, 0.72f + p[0] * 0.26f, p[1] * 0.7f, rl, rr);
                    wl = dl + rl * (0.5f + p[2]); wr = dr + rr * (0.5f + p[2]);
                    break;
                }
                case INS_SYNCDLY: {
                    // 1 time  2 feedback  3 ping-pong  4 tone  5 modulation
                    static const float kSteps[8] = {0.5f, 1.f, 1.5f, 2.f, 3.f, 4.f, 6.f, 8.f};
                    float sps = g_insertSps.load(std::memory_order_relaxed);
                    float target = std::min((float)BUF - 64.f, kSteps[std::clamp((int)(p[0] * 7.99f), 0, 7)] * sps);
                    env += (target - env) * 0.0005f;   // smoothed delay time
                    lfo += 0.4f / sr; if (lfo >= 1.f) lfo -= 1.f;
                    float d = std::max(16.f, env + px[1] * 25.f * std::sin(kTwoPi * lfo));
                    if (ctr++ % 64 == 0) { tl.setLP(expo(px[0], 800.f, 16000.f), sr); tr.a = tl.a; }
                    float el = readBuf(bl, d), er = readBuf(br, d);
                    float fb = p[1] * 0.92f, pp = p[2];
                    float inL = dl * (1.f - pp * 0.5f) + dr * pp * 0.5f, inR = dr * (1.f - pp);
                    bl[w] = inL + tl.lp(lerpf(el, er, pp)) * fb; br[w] = inR + tr.lp(lerpf(er, el, pp)) * fb;
                    w = (w + 1) & (BUF - 1);
                    wl = dl + el; wr = dr + er;
                    break;
                }
                case INS_AUTOFILT: {
                    // 1 cutoff 2 reso 3 env amount 4 lfo rate 5 lfo depth 6 mode
                    float x = std::max(std::fabs(dl), std::fabs(dr));
                    envF += (x - envF) * (x > envF ? 0.01f : 0.0005f);
                    lfo += expo(px[0], 0.05f, 15.f) / sr; if (lfo >= 1.f) lfo -= 1.f;
                    if (ctr++ % 16 == 0) {
                        float oct = (p[2] - 0.5f) * 2.f * 6.f * std::min(1.f, envF * 3.f) + px[1] * 3.f * std::sin(kTwoPi * lfo);
                        float fc = expo(p[0], 40.f, 16000.f) * std::pow(2.f, oct), q = 0.6f + p[1] * 10.f;
                        fl.set(fc, q, sr); fr.set(fc, q, sr);
                    }
                    float a, b, c;
                    fl.proc(dl, a, b, c); wl = px[2] < 0.33f ? a : (px[2] < 0.66f ? b * fl.k : c);
                    fr.proc(dr, a, b, c); wr = px[2] < 0.33f ? a : (px[2] < 0.66f ? b * fr.k : c);
                    break;
                }
                case INS_TRANSIENT: {
                    // 1 attack (+-) 2 sustain (+-) 3 output
                    float x = std::max(std::fabs(dl), std::fabs(dr));
                    envF += (x - envF) * (x > envF ? 0.05f : 0.001f);
                    envS += (x - envS) * (x > envS ? 0.002f : 0.0003f);
                    float tr0 = std::max(0.f, envF - envS) / (envF + 1e-4f);      // 0..1 during attacks
                    float gdb = (p[0] - 0.5f) * 24.f * tr0 + (p[1] - 0.5f) * 24.f * (1.f - tr0);
                    float gg = std::pow(10.f, gdb / 20.f) * (0.5f + p[2]);
                    wl = dl * gg; wr = dr * gg;
                    break;
                }
                case INS_VINYL: {
                    // 1 crackle 2 hiss 3 wear 4 warp
                    lfo += 0.55f / sr; if (lfo >= 1.f) lfo -= 1.f;      // 33 rpm warp
                    float d = 0.004f * sr + px[0] * 20.f * std::sin(kTwoPi * lfo);
                    bl[w] = dl; br[w] = dr;
                    float yl = readBuf(bl, d), yr = readBuf(br, d);
                    w = (w + 1) & (BUF - 1);
                    if (ctr++ % 64 == 0) { float fc = expo(1.f - p[2] * 0.75f, 2500.f, 18000.f); tl.setLP(fc, sr); tr.a = tl.a; fl.set(30.f + p[2] * 200.f, 0.7f, sr); fr.set(30.f + p[2] * 200.f, 0.7f, sr); }
                    yl = fl.hp(tl.lp(yl)); yr = fr.hp(tr.lp(yr));
                    float cr = 0.f;
                    if (rng.uni() < p[0] * p[0] * 0.0015f) crackle = rng.next() * (0.2f + p[0] * 0.5f);
                    cr = crackle; crackle *= 0.6f;
                    float hiss = hissF.lp(rng.next()) * p[1] * 0.02f;
                    wl = yl + cr + hiss; wr = yr + cr * 0.8f + hiss;
                    break;
                }
                case INS_EXCITER: {
                    // 1 freq 2 amount 3 air
                    float hl = fl.hp(dl), hr = fr.hp(dr);
                    float g = 1.f + p[1] * 10.f;
                    wl = dl + softclip(hl * g) * p[1] * 0.5f + hl * p[2] * 0.6f;
                    wr = dr + softclip(hr * g) * p[1] * 0.5f + hr * p[2] * 0.6f;
                    break;
                }
                case INS_GATE: {
                    // 1 threshold 2 release 3 range
                    float x = std::max(std::fabs(dl), std::fabs(dr));
                    float thr = std::pow(10.f, (-70.f + p[0] * 70.f) / 20.f);
                    float target = x > thr ? 1.f : 0.f;
                    float rel = 1.f / (expo(p[1], 0.005f, 1.f) * sr);
                    gateG += target > gateG ? (target - gateG) * 0.2f : -std::min(gateG, rel);
                    float gg = 1.f - p[2] * (1.f - gateG);
                    wl = dl * gg; wr = dr * gg;
                    break;
                }
                case INS_FOLD: {
                    float a = 1.f + p[0] * 8.f, sym = (p[1] - 0.5f);
                    wl = std::sin((dl + sym) * a * kPi * 0.5f) * 0.7f; wr = std::sin((dr + sym) * a * kPi * 0.5f) * 0.7f;
                    break;
                }
                default: break;
            }
            L[i] = dl + (wl - dl) * mix; R[i] = dr + (wr - dr) * mix;
        }
    }
};
