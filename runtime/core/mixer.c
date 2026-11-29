/* Software mixer: platforms call mixer_render() from their audio thread (44.1 kHz stereo).
 *
 * Positions are a whole frame counter plus a 16-bit fraction: a single 16.16 value
 * overflowed after 65536 frames (3 s at 22 kHz), so every long sound - the Remora's motor
 * loop, the music - jumped back to its start every 3 seconds (a stutter).
 *
 * Long sounds are streamed from disk, but never by the audio thread: mixer_stream_step()
 * (called by the platform from its own thread) keeps a ring of a few seconds filled ahead,
 * and the mixer only reads that ring. A slow Memory Stick read (busy writing the log or a
 * save) can no longer starve the output. */
#include <stdlib.h>
#include <string.h>
#include "mixer.h"
#include "plat.h"

#define MAX_VOICES 16

/* streamed sounds: a ring of RING_FRAMES filled in CHUNK_FRAMES reads (1.5 s at 22 kHz;
 * the reader tops it up every few milliseconds) */
#define RING_FRAMES 32768
#define CHUNK_FRAMES 4096

typedef struct Voice {
    const plat_sound *snd;
    int id;
    uint32_t pos;      /* whole frames (in-memory: index in the sound; streamed: frames consumed) */
    uint32_t frac;     /* fraction of a frame, 0..65535 */
    uint32_t step_fp;  /* source frames per output frame, 16.16 */
    int loops;         /* remaining extra plays; -1 = forever */
    int volume;        /* 0..100 */
    int active;
    int64_t played_frames;
    /* streaming */
    void *fh;
    int16_t *ring;     /* RING_FRAMES * channels samples */
    int ring_ch;       /* channels the ring was allocated for */
    uint32_t wr;       /* frames written into the ring (total) */
    uint32_t spos;     /* next frame of the file to read */
    int eof;           /* the reader reached the end (no more loops) */
    int busy;          /* the reader is using fh right now (outside the lock) */
    int cerrar;        /* released while busy: the reader closes fh when it is done */
} Voice;

static Voice voices[MAX_VOICES];
static int next_id = 1;
static plat_lock *mix_lock;

void mixer_init(void) { mix_lock = plat_lock_create(); }

void plat_audio_lock(void) { plat_lock_acquire(mix_lock); }
void plat_audio_unlock(void) { plat_lock_release(mix_lock); }

static void voice_release(Voice *v) {
    v->active = 0;
    if (v->fh) {
        if (v->busy) {
            v->cerrar = 1;
        } else {
            plat_file_close(v->fh);
            v->fh = NULL;
        }
    }
}

int plat_audio_play(const plat_sound *s, int loops, int volume) {
    if (!s || (!s->samples && !s->path) || s->frames <= 0) return 0;
    void *fh = NULL;
    if (!s->samples) {
        fh = plat_file_open(s->path);
        if (!fh) return 0;
    }
    plat_audio_lock();
    Voice *v = NULL;
    for (int i = 0; i < MAX_VOICES; i++) {
        if (!voices[i].active && !voices[i].busy) {
            v = &voices[i];
            break;
        }
    }
    if (!v) {
        /* steal the one-shot that has played longest; never an endless loop (the music,
         * the Remora's hum: stealing them silenced them for good), never one being read */
        for (int i = 0; i < MAX_VOICES; i++) {
            if (voices[i].busy || voices[i].loops < 0) continue;
            if (!v || voices[i].played_frames > v->played_frames) v = &voices[i];
        }
    }
    if (!v) {
        plat_audio_unlock();
        if (fh) plat_file_close(fh);
        return 0;
    }
    voice_release(v);
    v->snd = s;
    v->fh = fh;
    v->cerrar = 0;
    if (fh && v->ring && v->ring_ch < s->channels) {
        free(v->ring);
        v->ring = NULL;
    }
    if (fh && !v->ring) {
        v->ring_ch = s->channels;
        v->ring = malloc(sizeof(int16_t) * (size_t)s->channels * RING_FRAMES);
        if (!v->ring) {
            plat_file_close(fh);
            v->fh = NULL;
            plat_audio_unlock();
            return 0;
        }
    }
    v->wr = 0;
    v->spos = 0;
    v->eof = 0;
    v->id = next_id++;
    if (next_id > 0x7fffff) next_id = 1;
    v->pos = 0;
    v->frac = 0;
    v->step_fp = (uint32_t)(((uint64_t)s->rate << 16) / MIXER_RATE);
    v->loops = loops < 0 ? -1 : loops - 1;
    v->volume = volume;
    v->active = 1;
    v->played_frames = 0;
    int id = v->id;
    plat_audio_unlock();
    return id;
}

static Voice *find(int id) {
    for (int i = 0; i < MAX_VOICES; i++) {
        if (voices[i].active && voices[i].id == id) return &voices[i];
    }
    return NULL;
}

void plat_audio_stop(int id) {
    plat_audio_lock();
    Voice *v = find(id);
    if (v) voice_release(v);
    plat_audio_unlock();
}

int plat_audio_playing(int id) {
    plat_audio_lock();
    int r = find(id) != NULL;
    plat_audio_unlock();
    return r;
}

void plat_audio_volume(int id, int vol) {
    plat_audio_lock();
    Voice *v = find(id);
    if (v) v->volume = vol;
    plat_audio_unlock();
}

int plat_audio_position_ms(int id) {
    plat_audio_lock();
    Voice *v = find(id);
    int ms = 0;
    if (v && v->snd->rate > 0) {
        uint32_t f = v->pos;
        if (v->fh && v->snd->frames > 0) f %= (uint32_t)v->snd->frames;
        ms = (int)((int64_t)f * 1000 / v->snd->rate);
    }
    plat_audio_unlock();
    return ms;
}

/* The streaming reader: tops up every streamed voice's ring, one chunk per voice per call.
 * The file is read outside the lock, so the mixer never waits for the Memory Stick. */
void mixer_stream_step(void) {
    for (int vi = 0; vi < MAX_VOICES; vi++) {
        plat_audio_lock();
        Voice *v = &voices[vi];
        if (!v->active || !v->fh || !v->ring || v->eof || v->wr - v->pos > RING_FRAMES - CHUNK_FRAMES) {
            plat_audio_unlock();
            continue;
        }
        const plat_sound *s = v->snd;
        int ch = s->channels;
        int id = v->id;
        void *fh = v->fh;
        uint32_t spos = v->spos;
        uint32_t wr = v->wr;
        int want = s->frames - (int)spos < CHUNK_FRAMES ? s->frames - (int)spos : CHUNK_FRAMES;
        v->busy = 1;
        plat_audio_unlock();
        /* the ring has room for this chunk, and only this thread writes to it */
        static int16_t tmp[CHUNK_FRAMES * 2];
        int got = want > 0 ? plat_file_pread(fh, tmp, want * ch * 2, s->data_offset + (long)spos * ch * 2) : 0;
        int frames = got > 0 ? got / (ch * 2) : 0;
        for (int i = 0; i < frames; i++) {
            uint32_t k = (wr + (uint32_t)i) % RING_FRAMES;
            if (ch == 2) {
                v->ring[k * 2] = tmp[i * 2];
                v->ring[k * 2 + 1] = tmp[i * 2 + 1];
            } else {
                v->ring[k] = tmp[i];
            }
        }
        plat_audio_lock();
        v->busy = 0;
        if (v->cerrar) {
            /* released (or stolen) while reading */
            plat_file_close(fh);
            if (v->fh == fh) v->fh = NULL;
            v->cerrar = 0;
        } else if (v->active && v->id == id) {
            v->wr = wr + (uint32_t)frames;
            v->spos = spos + (uint32_t)frames;
            if (frames <= 0 || (int)v->spos >= s->frames) {
                if (frames > 0 && v->loops != 0) {
                    if (v->loops > 0) v->loops--;
                    v->spos = 0;
                } else {
                    v->eof = 1;
                }
            }
        }
        plat_audio_unlock();
    }
}

void mixer_render(int16_t *out, int frames) {
    static int32_t acc[2 * 1024];
    while (frames > 0) {
        int n = frames > 1024 ? 1024 : frames;
        memset(acc, 0, sizeof(int32_t) * 2 * (size_t)n);
        plat_audio_lock();
        for (int vi = 0; vi < MAX_VOICES; vi++) {
            Voice *v = &voices[vi];
            if (!v->active) continue;
            const plat_sound *s = v->snd;
            int stream = s->samples == NULL;
            if (s->frames <= 0 || (stream && (!v->fh || !v->ring))) {
                voice_release(v);
                continue;
            }
            int vol = v->volume * 256 / 100;
            int ch = s->channels;
            for (int i = 0; i < n; i++) {
                int l, r;
                if (stream) {
                    if (v->pos >= v->wr) {
                        if (v->eof) {
                            voice_release(v);
                            break;
                        }
                        break; /* the reader is behind: a short gap, never a wait */
                    }
                    uint32_t k = v->pos % RING_FRAMES;
                    l = v->ring[k * ch];
                    r = ch == 2 ? v->ring[k * 2 + 1] : l;
                } else {
                    if ((int)v->pos >= s->frames) {
                        if (v->loops != 0) {
                            if (v->loops > 0) v->loops--;
                            v->pos = 0;
                        } else {
                            voice_release(v);
                            break;
                        }
                    }
                    const int16_t *src = s->samples;
                    if (ch == 2) {
                        l = src[v->pos * 2];
                        r = src[v->pos * 2 + 1];
                    } else {
                        l = r = src[v->pos];
                    }
                }
                acc[i * 2] += (l * vol) >> 8;
                acc[i * 2 + 1] += (r * vol) >> 8;
                v->frac += v->step_fp;
                v->pos += v->frac >> 16;
                v->frac &= 0xffff;
            }
            v->played_frames += n;
        }
        plat_audio_unlock();
        for (int i = 0; i < n * 2; i++) {
            int32_t x = acc[i];
            out[i] = (int16_t)(x > 32767 ? 32767 : (x < -32768 ? -32768 : x));
        }
        out += n * 2;
        frames -= n;
    }
}
