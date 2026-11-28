#ifndef MIXER_H
#define MIXER_H
#include <stdint.h>

#define MIXER_RATE 44100

void mixer_init(void);
/* Mix `frames` stereo frames of all active voices into out (interleaved L/R). */
/* tops up the streamed sounds (reads the disk); call from a thread other than the audio one */
void mixer_stream_step(void);
void mixer_render(int16_t *out, int frames);

#endif
