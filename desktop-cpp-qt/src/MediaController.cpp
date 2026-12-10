#include "MediaController.h"
#include <QtGlobal>

#ifdef Q_OS_WIN
#include <windows.h>
#include <mmdeviceapi.h>
#include <endpointvolume.h>
#elif defined(Q_OS_LINUX)
#include <QProcess>
#include <QRegularExpression>
#include <QStandardPaths>
#endif

bool MediaController::isSystemAudioPlaying() {
#ifdef Q_OS_WIN
    CoInitialize(nullptr);
    IMMDeviceEnumerator* enumerator = nullptr;
    IMMDevice* device = nullptr;
    IAudioMeterInformation* meter = nullptr;
    float peak = 0.0f;

    HRESULT hr = CoCreateInstance(__uuidof(MMDeviceEnumerator), nullptr, CLSCTX_ALL,
                                  __uuidof(IMMDeviceEnumerator), reinterpret_cast<void**>(&enumerator));
    if (SUCCEEDED(hr) && enumerator) {
        hr = enumerator->GetDefaultAudioEndpoint(eRender, eConsole, &device);
        if (SUCCEEDED(hr) && device) {
            hr = device->Activate(__uuidof(IAudioMeterInformation), CLSCTX_ALL,
                                  nullptr, reinterpret_cast<void**>(&meter));
            if (SUCCEEDED(hr) && meter) {
                meter->GetPeakValue(&peak);
                meter->Release();
            }
            device->Release();
        }
        enumerator->Release();
    }
    return peak > 0.0001f;
#else
    return false;
#endif
}

void MediaController::pauseActiveMedia() {
#ifdef Q_OS_WIN
    // 1. Pause classic Winamp if open and playing (IPC_ISPLAYING == 1)
    HWND hwnd = FindWindowW(L"Winamp v1.x", nullptr);
    if (hwnd && SendMessageW(hwnd, WM_USER, 0, 104) == 1) {
        SendMessageW(hwnd, WM_COMMAND, 40046, 0);
    }

    // 2. Pause active system media (Spotify, Browser, VLC, etc.) if audio is playing
    if (isSystemAudioPlaying()) {
        keybd_event(VK_MEDIA_PLAY_PAUSE, 0, KEYEVENTF_EXTENDEDKEY, 0);
        keybd_event(VK_MEDIA_PLAY_PAUSE, 0, KEYEVENTF_EXTENDEDKEY | KEYEVENTF_KEYUP, 0);
    }
#elif defined(Q_OS_LINUX)
    const QString playerctl = QStandardPaths::findExecutable("playerctl");
    if (!playerctl.isEmpty()) {
        QProcess proc;
        proc.start(playerctl, {"-a", "pause"});
        proc.waitForFinished(3000);
        return;
    }

    const QString dbusSend = QStandardPaths::findExecutable("dbus-send");
    if (!dbusSend.isEmpty()) {
        QProcess listProc;
        listProc.start(dbusSend, {
            "--session",
            "--dest=org.freedesktop.DBus",
            "--type=method_call", "--print-reply",
            "/org/freedesktop/DBus",
            "org.freedesktop.DBus.ListNames"
        });
        if (listProc.waitForFinished(3000)) {
            const QString out = QString::fromUtf8(listProc.readAllStandardOutput());
            static const QRegularExpression re("\"(org\\.mpris\\.MediaPlayer2\\.[^\"]+)\"");
            auto it = re.globalMatch(out);
            while (it.hasNext()) {
                const QString service = it.next().captured(1);
                QProcess pauseProc;
                pauseProc.start(dbusSend, {
                    "--session",
                    "--type=method_call",
                    "--dest=" + service,
                    "/org/mpris/MediaPlayer2",
                    "org.mpris.MediaPlayer2.Player.Pause"
                });
                pauseProc.waitForFinished(2000);
            }
        }
    }
#endif
}
