# -*- coding: utf-8 -*-

# Hazırlayan : Rahman Yazgan (rahmanyazgan@gmail.com)
# Lisans : GPL v.3

import re
import shutil
import subprocess
import sys

if sys.platform == "win32":
    import ctypes
    from ctypes import wintypes, POINTER, byref, c_void_p, c_int, c_float

    class _GUID(ctypes.Structure):
        _fields_ = [
            ("Data1", wintypes.DWORD),
            ("Data2", wintypes.WORD),
            ("Data3", wintypes.WORD),
            ("Data4", ctypes.c_ubyte * 8),
        ]

        def __init__(self, l, w1, w2, b1, b2, b3, b4, b5, b6, b7, b8):
            super().__init__(l, w1, w2, (ctypes.c_ubyte * 8)(b1, b2, b3, b4, b5, b6, b7, b8))

    _CLSID_MMDeviceEnumerator = _GUID(0xBCDE0395, 0xE52F, 0x467C, 0x8E, 0x3D, 0xC4, 0x57, 0x92, 0x91, 0x69, 0x2E)
    _IID_IMMDeviceEnumerator = _GUID(0xA95664D2, 0x9614, 0x4F35, 0xA7, 0x46, 0xDE, 0x8D, 0xB6, 0x36, 0x17, 0xE6)
    _IID_IAudioMeterInformation = _GUID(0xC02216F6, 0x8C67, 0x4B5B, 0x9D, 0x00, 0xD0, 0x08, 0xE7, 0x3E, 0x00, 0x64)


class MediaController:
    @staticmethod
    def is_system_audio_playing():
        if sys.platform != "win32":
            return False

        enum = c_void_p()
        dev = c_void_p()
        meter = c_void_p()
        try:
            ole32 = ctypes.oledll.ole32
            ole32.CoInitialize(None)
            if ole32.CoCreateInstance(byref(_CLSID_MMDeviceEnumerator), None, 1, byref(_IID_IMMDeviceEnumerator), byref(enum)) != 0 or not enum:
                return False

            vt_enum = ctypes.cast(ctypes.cast(enum, POINTER(c_void_p))[0], POINTER(c_void_p))
            get_endpoint = ctypes.WINFUNCTYPE(ctypes.HRESULT, c_void_p, c_int, c_int, POINTER(c_void_p))(vt_enum[4])
            if get_endpoint(enum, 0, 1, byref(dev)) != 0 or not dev:
                return False

            vt_dev = ctypes.cast(ctypes.cast(dev, POINTER(c_void_p))[0], POINTER(c_void_p))
            activate = ctypes.WINFUNCTYPE(ctypes.HRESULT, c_void_p, POINTER(_GUID), wintypes.DWORD, c_void_p, POINTER(c_void_p))(vt_dev[3])
            if activate(dev, byref(_IID_IAudioMeterInformation), 1, None, byref(meter)) != 0 or not meter:
                return False

            vt_meter = ctypes.cast(ctypes.cast(meter, POINTER(c_void_p))[0], POINTER(c_void_p))
            get_peak = ctypes.WINFUNCTYPE(ctypes.HRESULT, c_void_p, POINTER(c_float))(vt_meter[3])
            peak = c_float(0.0)
            if get_peak(meter, byref(peak)) == 0:
                return peak.value > 0.0001
        except Exception:
            pass
        finally:
            for ptr in (meter, dev, enum):
                if ptr and ptr.value:
                    vt = ctypes.cast(ctypes.cast(ptr, POINTER(c_void_p))[0], POINTER(c_void_p))
                    ctypes.WINFUNCTYPE(wintypes.ULONG, c_void_p)(vt[2])(ptr)
        return False

    @staticmethod
    def _pause_linux():
        try:
            if shutil.which("playerctl"):
                subprocess.run(
                    ["playerctl", "-a", "pause"],
                    timeout=3,
                    check=False,
                    stdout=subprocess.DEVNULL,
                    stderr=subprocess.DEVNULL,
                )
                return

            if shutil.which("dbus-send"):
                res = subprocess.run(
                    [
                        "dbus-send", "--session",
                        "--dest=org.freedesktop.DBus",
                        "--type=method_call", "--print-reply",
                        "/org/freedesktop/DBus",
                        "org.freedesktop.DBus.ListNames",
                    ],
                    capture_output=True,
                    text=True,
                    timeout=3,
                    check=False,
                )
                for service in re.findall(r'"(org\.mpris\.MediaPlayer2\.[^"]+)"', res.stdout or ""):
                    subprocess.run(
                        [
                            "dbus-send", "--session",
                            "--type=method_call",
                            f"--dest={service}",
                            "/org/mpris/MediaPlayer2",
                            "org.mpris.MediaPlayer2.Player.Pause",
                        ],
                        timeout=2,
                        check=False,
                        stdout=subprocess.DEVNULL,
                        stderr=subprocess.DEVNULL,
                    )
        except Exception:
            pass

    @staticmethod
    def pause():
        if sys.platform == "win32":
            user32 = ctypes.windll.user32

            # 1. Klasik Winamp açıksa ve çalıyorsa (IPC_ISPLAYING == 1) duraklat
            hwnd = user32.FindWindowW("Winamp v1.x", None)
            if hwnd and user32.SendMessageW(hwnd, 0x0400, 0, 104) == 1:
                user32.SendMessageW(hwnd, 0x0111, 40046, 0)

            # 2. Sistemde aktif çalan herhangi bir medya varsa (Spotify, Tarayıcı, VLC vb.) duraklat
            if MediaController.is_system_audio_playing():
                user32.keybd_event(0xB3, 0, 1, 0)
                user32.keybd_event(0xB3, 0, 3, 0)
        elif sys.platform.startswith("linux"):
            MediaController._pause_linux()
