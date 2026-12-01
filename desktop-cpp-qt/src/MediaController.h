#ifndef MEDIACONTROLLER_H
#define MEDIACONTROLLER_H

class MediaController {
public:
    MediaController() = default;

    static void pauseActiveMedia();
    static bool isSystemAudioPlaying();
};

#endif // MEDIACONTROLLER_H
