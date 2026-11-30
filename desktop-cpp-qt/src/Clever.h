#ifndef CLEVER_H
#define CLEVER_H

class Clever {
public:
    Clever() = default;

    static void pauseActiveMedia();
    static bool isSystemAudioPlaying();
};

#endif // CLEVER_H
