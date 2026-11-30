#!/usr/bin/env python
# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

import os, shutil
import PyInstaller.__main__

EXCLUDES = [
    "tkinter", "unittest", "pydoc", "OpenSSL", "cryptography",
    "brotlicffi", "html5lib", "lxml", "cchardet", "chardet",
    "simplejson", "pyodide", "js", "win_inet_pton",
]

ARGS = [
    "Program.pyw",
    "--noconfirm",
    "--clean",
    "--onefile",
    "--windowed",
    "--name", "PyVakitci",
    "--icon", "images/cami.ico",
    "--distpath", "dist",
]
for mod in EXCLUDES:
    ARGS.extend(["--exclude-module", mod])

PyInstaller.__main__.run(ARGS)

for f in ["GPLv3_EN.html", "GPLv3_TR.html", "default_settings.ini", "clever.exe", "clever_wiki.html", "sounds"]:
    if os.path.isdir(f):
        shutil.copytree(f, os.path.join("dist", f), dirs_exist_ok=True)
    elif os.path.isfile(f):
        shutil.copy2(f, os.path.join("dist", f))
