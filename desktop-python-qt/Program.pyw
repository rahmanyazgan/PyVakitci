#!/usr/bin/python3
# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3
# Version: 1.8
# Platform: Cross-platform (Windows, Linux)

import sys
from PyQt5 import QtCore, QtGui, QtWidgets
from modules.PyVakitci import PyVakitci


class Program:
    """Main application lifecycle controller."""
    version = 1.8

    def __init__(self):
        self.start()

    def start(self):
        self.pyvakitci = PyVakitci()

        if not self.pyvakitci.sistem_tepsisinde_baslat_checkBox.isChecked():
            self.pyvakitci.show()

        if self.pyvakitci.besmele_ile_basla_checkBox.isChecked():
            self.pyvakitci.start_with_basmala()

    def baslat(self):
        return self.start()


def main():
    """Main application entry point."""
    shared_memory = QtCore.QSharedMemory("a0bde891-444c-4ffe-99bb-117c4de5dc70")

    if not shared_memory.create(512, QtCore.QSharedMemory.ReadWrite):
        shared_memory.attach()
        shared_memory.detach()
        if not shared_memory.create(512, QtCore.QSharedMemory.ReadWrite):
            print("Application is already running.")
            sys.exit(0)

    app = QtWidgets.QApplication(sys.argv)
    app.setApplicationName("PyVakitci")
    app.setApplicationDisplayName("PyVakitci")
    app.setWindowIcon(QtGui.QIcon(":/resimler/cami.ico"))
    prog = Program()  # noqa: F841
    QtWidgets.QApplication.setQuitOnLastWindowClosed(False)
    sys.exit(app.exec_())


if __name__ == "__main__":
    main()
