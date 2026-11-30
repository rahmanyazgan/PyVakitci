#!/usr/bin/env python
# -*- coding: utf-8 -*-

import os

if __name__ == "__main__":
    os.system("pyinstaller --noconfirm --onefile --windowed --hidden-import=win32api --hidden-import=win32con --name PyVakitci --icon images/cami.ico Program.pyw")
