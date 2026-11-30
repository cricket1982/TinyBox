// TinyBox - built-in wavetables (generated at start-up, band-limited per octave)
#pragma once
#include "dsp.h"
#include <vector>
#include <complex>
#include <mutex>

namespace wt {

constexpr int kTables = 32;
constexpr int kFrames = 16;
constexpr int kGen = 2048;          // generation resolution (single cycle)
constexpr int kLevels = 8;          // mip levels: lengths 1024, 512, 256, 128, 64, 64, 64, 64
constexpr int kLevelLen[kLevels] = {1024, 512, 256, 128, 64, 64, 64, 64};
constexpr int kLevelHarm[kLevels] = {511, 255, 127, 63, 31, 15, 7, 3};
constexpr int kFrameSize = 1024 + 512 + 256 + 128 + 64 * 4;   // floats per frame, all levels
constexpr int kLevelOfs[kLevels] = {0, 1024, 1536, 1792, 1920, 1984, 2048, 2112};

struct Bank {
    std::vector<float> data;   // [table][frame][levels...]
    inline const float *frame(int t, int f, int level) const {
        return data.data() + ((size_t)(t * kFrames + f) * kFrameSize) + kLevelOfs[level];
    }
};

// in-place radix-2 complex FFT (sign -1 forward, +1 inverse, no scaling)
inline void fft(std::vector<std::complex<double>> &a, int sign) {
    const int n = (int)a.size();
    for (int i = 1, j = 0; i < n; ++i) {
        int bit = n >> 1;
        for (; j & bit; bit >>= 1) j ^= bit;
        j ^= bit;
        if (i < j) std::swap(a[i], a[j]);
    }
    for (int len = 2; len <= n; len <<= 1) {
        double ang = sign * 2.0 * 3.14159265358979323846 / len;
        std::complex<double> wl(std::cos(ang), std::sin(ang));
        for (int i = 0; i < n; i += len) {
            std::complex<double> w(1.0, 0.0);
            for (int j = 0; j < len / 2; ++j) {
                auto u = a[i + j], v = a[i + j + len / 2] * w;
                a[i + j] = u + v; a[i + j + len / 2] = u - v;
                w *= wl;
            }
        }
    }
}

inline const char *const kNames[kTables] = {
    "Basic", "PWM", "Sync Saw", "Sync Sine", "Formant", "Vowels", "Harmonic", "Odd Build",
    "Saw Build", "Organ", "Bell", "FM 1:1", "FM 1:2", "FM 1:3", "Wavefold", "Drive",
    "Bit Saw", "Noise Spec", "Chebyshev", "Comb", "Reso Sweep", "Tilt", "PPG Steps", "Octaves",
    "Asym Pulse", "Phase Dist", "Choir", "Glass", "Metallic", "Gaps", "Drift", "Ring"};

// spectral helper: build one cycle from harmonic amplitudes (sine phase)
inline void additive(float *out, const std::vector<float> &amp) {
    for (int i = 0; i < kGen; ++i) out[i] = 0.f;
    for (size_t h = 1; h < amp.size(); ++h) {
        if (amp[h] == 0.f) continue;
        for (int i = 0; i < kGen; ++i) out[i] += amp[h] * std::sin(kTwoPi * (float)h * i / kGen);
    }
}

inline float formantGain(float hz, const float *F) {
    float g = 0.f;
    for (int k = 0; k < 3; ++k) { float bw = 60.f + F[k] * 0.08f; float d = (hz - F[k]) / bw; g += (k == 0 ? 1.f : k == 1 ? 0.6f : 0.35f) / (1.f + d * d); }
    return g;
}

/** time-domain single cycle for table t at morph position m (0..1) */
inline void generate(int t, float m, float *g, Rng &rng) {
    const int N = kGen;
    auto ph = [&](int i) { return (float)i / N; };
    switch (t) {
        case 0: for (int i = 0; i < N; ++i) { // sine -> tri -> saw -> square
            float x = ph(i), s = std::sin(kTwoPi * x), tri = 1.f - 4.f * std::fabs(x - 0.5f), saw = 2.f * x - 1.f, sq = x < 0.5f ? 1.f : -1.f;
            float seg = m * 3.f;
            g[i] = seg < 1.f ? lerpf(s, -tri, seg) : seg < 2.f ? lerpf(-tri, saw, seg - 1.f) : lerpf(saw, sq, seg - 2.f); } break;
        case 1: { float pw = 0.5f - m * 0.46f; for (int i = 0; i < N; ++i) g[i] = ph(i) < pw ? 1.f : -1.f; } break;
        case 2: { float r = 1.f + m * 7.f; for (int i = 0; i < N; ++i) { float x = ph(i) * r; x -= std::floor(x); g[i] = 2.f * x - 1.f; } } break;
        case 3: { float r = 1.f + m * 7.f; for (int i = 0; i < N; ++i) g[i] = std::sin(kTwoPi * ph(i) * r); } break;
        case 4: { // formant pulses: windowed sine burst at a sweeping formant
            float fr = 2.f + m * 14.f;
            for (int i = 0; i < N; ++i) { float x = ph(i); float w = std::exp(-x * 6.f); g[i] = std::sin(kTwoPi * x * fr) * w; } } break;
        case 5: { // vowels a-e-i-o-u on a 110 Hz voice
            static const float V[5][3] = {{730, 1090, 2440}, {530, 1840, 2480}, {270, 2290, 3010}, {570, 840, 2410}, {300, 870, 2240}};
            float p = m * 3.999f; int v0 = (int)p; float f = p - v0; float F[3];
            for (int k = 0; k < 3; ++k) F[k] = lerpf(V[v0][k], V[v0 + 1][k], f);
            std::vector<float> a(64, 0.f); for (int h = 1; h < 64; ++h) a[h] = formantGain(110.f * h, F) / std::sqrt((float)h);
            additive(g, a); } break;
        case 6: { // single harmonic sweeping 1..24 with neighbours
            float hh = 1.f + m * 23.f; std::vector<float> a(40, 0.f);
            for (int h = 1; h < 40; ++h) { float d = h - hh; a[h] = std::exp(-d * d * 2.f); } additive(g, a); } break;
        case 7: { int n = 1 + (int)(m * 30.f); std::vector<float> a(64, 0.f); for (int h = 1, k = 0; k < n && h < 64; h += 2, ++k) a[h] = 1.f / h; additive(g, a); } break;
        case 8: { int n = 1 + (int)(m * 40.f); std::vector<float> a(64, 0.f); for (int h = 1; h <= n && h < 64; ++h) a[h] = 1.f / h; additive(g, a); } break;
        case 9: { // drawbar registrations
            static const float D[4][9] = {{8, 8, 8, 0, 0, 0, 0, 0, 0}, {8, 8, 8, 8, 0, 0, 0, 0, 0}, {8, 0, 8, 0, 0, 6, 0, 0, 8}, {8, 8, 8, 8, 8, 8, 8, 8, 8}};
            static const int H[9] = {1, 3, 2, 4, 6, 8, 10, 12, 16};   // 16' 5 1/3' 8' 4' 2 2/3' 2' 1 3/5' 1 1/3' 1'
            float p = m * 2.999f; int r0 = (int)p; float f = p - r0; std::vector<float> a(20, 0.f);
            for (int k = 0; k < 9; ++k) a[H[k]] += lerpf(D[r0][k], D[r0 + 1][k], f) / 8.f;
            // the 16' bar is one octave down: treat fundamental as h=1 and shift others
            additive(g, a); } break;
        case 10: { std::vector<float> a(64, 0.f); a[1] = 1.f; int pk[] = {3, 7, 11, 17, 23, 31};
            for (int k = 0; k < 6; ++k) { int h = pk[k]; float c = (float)k / 5.f; a[h] = std::exp(-(c - m) * (c - m) * 6.f) * 0.8f + 0.1f; } additive(g, a); } break;
        case 11: case 12: case 13: { float r = (float)(t - 10); float I = m * 8.f; for (int i = 0; i < N; ++i) g[i] = std::sin(kTwoPi * ph(i) + I * std::sin(kTwoPi * ph(i) * r)); } break;
        case 14: { float a = 1.f + m * 7.f; for (int i = 0; i < N; ++i) g[i] = std::sin(std::sin(kTwoPi * ph(i)) * a * kPi * 0.5f); } break;
        case 15: { float a = 1.f + m * 20.f; for (int i = 0; i < N; ++i) g[i] = std::tanh(std::sin(kTwoPi * ph(i)) * a); } break;
        case 16: { float lv = std::pow(2.f, 6.f - m * 5.f); for (int i = 0; i < N; ++i) g[i] = std::round((2.f * ph(i) - 1.f) * lv) / lv; } break;
        case 17: { Rng r((uint32_t)(77 + (int)(m * 15.f + 0.5f) * 13)); std::vector<float> a(128, 0.f); for (int h = 1; h < 128; ++h) a[h] = r.uni() / std::sqrt((float)h); additive(g, a); } break;
        case 18: { // Chebyshev polynomials T1..T8 blend
            float n = 1.f + m * 7.f; int n0 = (int)n; float f = n - n0;
            for (int i = 0; i < N; ++i) { float x = std::cos(kTwoPi * ph(i)); float th = std::acos(clampf(x, -1.f, 1.f)); g[i] = lerpf(std::cos(n0 * th), std::cos((n0 + 1) * th), f); } } break;
        case 19: { float k = 2.f + m * 14.f; std::vector<float> a(96, 0.f); for (int h = 1; h < 96; ++h) a[h] = (1.f / h) * std::fabs(std::cos(kPi * h / k)); additive(g, a); } break;
        case 20: { float c = 2.f + m * 40.f; std::vector<float> a(96, 0.f); for (int h = 1; h < 96; ++h) { float d = (h - c) / 2.5f; a[h] = (1.f / h) + 1.2f / (1.f + d * d) / std::sqrt(c); } additive(g, a); } break;
        case 21: { float tilt = 0.4f + m * 2.2f; std::vector<float> a(128, 0.f); for (int h = 1; h < 128; ++h) a[h] = std::pow((float)h, -tilt); additive(g, a); } break;
        case 22: { int step = (int)(m * 7.99f); Rng r((uint32_t)(900 + step)); std::vector<float> a(64, 0.f);
            for (int h = 1; h < 64; ++h) a[h] = ((h % (step + 2)) == 1 ? 1.f : r.uni() * 0.3f) / h; additive(g, a); } break;
        case 23: { std::vector<float> a(128, 0.f); for (int o = 0; o < 4; ++o) { float w = std::exp(-std::pow((o / 3.f) - m, 2.f) * 4.f); int f0 = 1 << o; for (int h = f0; h < 128; h += f0) a[h] += w / (h / (float)f0) * 0.6f; } additive(g, a); } break;
        case 24: { float d = 0.05f + m * 0.45f; for (int i = 0; i < N; ++i) { float x = ph(i); g[i] = x < d ? 1.f - x / d * 2.f : -1.f + (x - d) / (1.f - d) * 0.6f; } } break;
        case 25: { float k = 0.5f - m * 0.48f; for (int i = 0; i < N; ++i) { float p = ph(i); float w = p < k ? p * 0.5f / k : 0.5f + (p - k) * 0.5f / (1.f - k); g[i] = -std::cos(kTwoPi * w); } } break;
        case 26: { // choir: two vowel formant sets + odd/even
            static const float F1[3] = {600, 1000, 2600}, F2[3] = {350, 2000, 2800}; float F[3];
            for (int k = 0; k < 3; ++k) F[k] = lerpf(F1[k], F2[k], m);
            std::vector<float> a(80, 0.f); for (int h = 1; h < 80; ++h) a[h] = formantGain(150.f * h, F) * (h % 2 ? 1.f : 0.6f) / std::pow((float)h, 0.3f);
            additive(g, a); } break;
        case 27: { std::vector<float> a(128, 0.f); for (int k = 1; k * k < 128; ++k) a[k * k] = std::exp(-(float)k * (1.2f - m)) + 0.05f; a[1] = 1.f; additive(g, a); } break;
        case 28: { static const int P[] = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53};
            std::vector<float> a(64, 0.f); a[1] = 0.6f; for (int k = 0; k < 16; ++k) { float c = k / 15.f; a[P[k]] = std::exp(-(c - m) * (c - m) * 8.f) * 0.7f; } additive(g, a); } break;
        case 29: { int k = 2 + (int)(m * 10.f); std::vector<float> a(96, 0.f); for (int h = 1; h < 96; ++h) a[h] = (h % k == 0 || h == 1) ? 1.f / std::sqrt((float)h) : 0.f; additive(g, a); } break;
        case 30: { // smooth morph through 4 random spectra
            float p = m * 2.999f; int s0 = (int)p; float f = p - s0; Rng r0((uint32_t)(4000 + s0)), r1((uint32_t)(4001 + s0));
            std::vector<float> a(64, 0.f); for (int h = 1; h < 64; ++h) a[h] = lerpf(r0.uni(), r1.uni(), f) / h; additive(g, a); } break;
        default: { float r = 1.f + std::round(m * 11.f); for (int i = 0; i < N; ++i) g[i] = std::sin(kTwoPi * ph(i)) * std::sin(kTwoPi * ph(i) * r); } break;
    }
    (void)rng;
}

inline const Bank &bank() {
    static Bank b;
    static std::once_flag once;
    std::call_once(once, [] {
        b.data.assign((size_t)kTables * kFrames * kFrameSize, 0.f);
        std::vector<float> g(kGen);
        std::vector<std::complex<double>> X(kGen), Y;
        Rng rng(1);
        for (int t = 0; t < kTables; ++t) for (int f = 0; f < kFrames; ++f) {
            generate(t, (float)f / (kFrames - 1), g.data(), rng);
            for (int i = 0; i < kGen; ++i) X[i] = std::complex<double>(g[i], 0.0);
            fft(X, -1);
            X[0] = 0.0;   // remove DC
            // normalise so the full-band frame peaks at 1
            float scale = 1.f;
            for (int L = 0; L < kLevels; ++L) {
                const int n = kLevelLen[L], H = kLevelHarm[L];
                Y.assign(n, std::complex<double>(0.0, 0.0));
                for (int h = 1; h <= H && h < kGen / 2; ++h) {
                    Y[h] = X[h] * ((double)n / kGen);
                    Y[n - h] = X[kGen - h] * ((double)n / kGen);
                }
                fft(Y, +1);
                float *dst = b.data.data() + ((size_t)(t * kFrames + f) * kFrameSize) + kLevelOfs[L];
                if (L == 0) { double pk = 1e-9; for (int i = 0; i < n; ++i) pk = std::max(pk, std::fabs(Y[i].real() / n)); scale = (float)(1.0 / pk); }
                for (int i = 0; i < n; ++i) dst[i] = (float)(Y[i].real() / n) * scale;
            }
        }
    });
    return b;
}

/** read table t at morph position pos (0..15) and phase ph, choosing the mip level from the step size dt */
inline float read(const Bank &b, int t, float pos, float ph, float dt) {
    float maxH = 0.45f / std::max(dt, 1e-6f);
    int L = 0; while (L < kLevels - 1 && kLevelHarm[L] > maxH) ++L;
    const int n = kLevelLen[L];
    int f0 = std::clamp((int)pos, 0, kFrames - 1), f1 = std::min(f0 + 1, kFrames - 1);
    float ff = pos - (float)f0;
    float x = ph * n; int i0 = (int)x; float fr = x - i0; i0 &= (n - 1); int i1 = (i0 + 1) & (n - 1);
    const float *a = b.frame(t, f0, L), *c = b.frame(t, f1, L);
    float va = a[i0] + (a[i1] - a[i0]) * fr, vc = c[i0] + (c[i1] - c[i0]) * fr;
    return va + (vc - va) * ff;
}

} // namespace wt
