#!/usr/bin/env python
# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

import os, sys
from cx_Freeze import setup, Executable

includes = ["atexit", "PyQt5"]

includefiles = []
for f in ["GPLv3_EN.html", "GPLv3_TR.html", "default_settings.ini", "ontanimli_ayarlar.ini", "sounds", "ses_dosyalari"]:
    if os.path.exists(f):
        includefiles.append(f)

excludes = [
    "tkinter",
    "unittest",
    "pydoc",
    "OpenSSL",
    "cryptography",
    "brotlicffi",
    "html5lib",
    "lxml",
    "cchardet",
    "chardet",
    "simplejson",
    "pyodide",
    "js",
    "win_inet_pton",
]
packages = ["modules"]
path = []

base = None
if sys.platform == "win32":
    base = "gui"

icon_path = "images/cami.ico" if os.path.exists("images/cami.ico") else "resimler/cami.ico"

exe = Executable(
    script = "main.py",
    base = base,
    target_name = "PyVakitci.exe",
    icon = icon_path,
)

setup(
    author = "Rahman Yazgan",
    author_email = 'rahmanyazgan@gmail.com',
    name = "PyVakitci",
    version = "1.8",
    description = "Displays prayer times according to Diyanet data for all countries. Plays adhan and prayer audio.",
    options = {"build_exe": {"includes": includes,
                             "include_files": includefiles,
                             "excludes": excludes,
                             "packages": packages,
                             "path": path,
                             "zip_include_packages": "*", 
                             "zip_exclude_packages": ""
                             }
               },
    executables = [exe]
)
