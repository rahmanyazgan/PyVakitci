#!/usr/bin/env python
# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3
# Version: 1.8
# Platform: Windows

import sys
from PyQt5 import QtCore, QtGui, QtWidgets
from modules.PyVakitci import PyVakitci

class Program:
    """Main application lifecycle controller."""
    version = 1.8
    
    def __init__(self):
        self.settingsPath = QtCore.QDir.homePath() + "/.PyVakitci-" + str(self.version)
        self.settingsFile = self.settingsPath + "/ayarlar.ini"
        self.settings = QtCore.QSettings(self.settingsFile, QtCore.QSettings.IniFormat)
        
        # Backward compatibility aliases
        self.ayarlarKonum = self.settingsPath
        self.ayarDosyasi = self.settingsFile
        
        self.start()
        
    def start(self):
        """Initialize main window and timer."""
        self.pyvakitci = PyVakitci()

        if not self.pyvakitci.sistem_tepsisinde_baslat_checkBox.isChecked():
            self.pyvakitci.show()

        if self.pyvakitci.besmele_ile_basla_checkBox.isChecked():
            self.pyvakitci.besmeleyleBasla()
            
        self.startTimer()
    
    def startTimer(self):
        """Periodic restart timer to keep audio resources fresh."""
        self.programTimer = QtCore.QTimer()
        self.programTimer.timeout.connect(self.runProgram)
        self.programTimer.start(3600000) # 3600000 ms = 1 hour
        
    def runProgram(self):
        """Refresh prayer times instance if not during prayer call."""
        self.getTimes()
        
        if self.currentTime in self.prayerTimes.values():
            return
        else:
            try:
                if hasattr(self.pyvakitci, "trayIcon") and self.pyvakitci.trayIcon:
                    self.pyvakitci.trayIcon.hide()
                if hasattr(self.pyvakitci, "timerSaat") and self.pyvakitci.timerSaat.isActive():
                    self.pyvakitci.timerSaat.stop()
                if hasattr(self.pyvakitci, "timerLabel") and self.pyvakitci.timerLabel.isActive():
                    self.pyvakitci.timerLabel.stop()
            except Exception:
                pass
            is_visible = self.pyvakitci.isVisible()
            self.pyvakitci.deleteLater()
            self.pyvakitci = PyVakitci()
            if is_visible:
                self.pyvakitci.show()
            
    def getTimes(self):
        """Read prayer times from INI settings."""
        self.currentTime = QtCore.QTime().currentTime().toString("hh:mm")
        self.saat = self.currentTime
        
        self.prayerTimes = {}
        self.prayerTimes["imsak"] = self.settings.value("Vakitler/imsak")
        self.prayerTimes["gunes"] = self.settings.value("Vakitler/gunes")
        self.prayerTimes["ogle"] = self.settings.value("Vakitler/ogle")
        self.prayerTimes["ikindi"] = self.settings.value("Vakitler/ikindi")
        self.prayerTimes["aksam"] = self.settings.value("Vakitler/aksam")
        self.prayerTimes["yatsi"] = self.settings.value("Vakitler/yatsi")
        self.prayerTimes["sela"] = self.settings.value("Vakitler/sela")
        self.saatler = self.prayerTimes

    # Backward compatibility aliases
    def baslat(self): return self.start()
    def zamanlayiciyiBaslat(self): return self.startTimer()
    def programiCalistir(self): return self.runProgram()
    def saatleriAl(self): return self.getTimes()

def main():
    """Main application entry point."""
    # Prevent multiple application instances using QSharedMemory
    shared_memory = QtCore.QSharedMemory("a0bde891-444c-4ffe-99bb-117c4de5dc70")

    if not shared_memory.create(512, QtCore.QSharedMemory.ReadWrite):
        shared_memory.attach()
        shared_memory.detach()
        if not shared_memory.create(512, QtCore.QSharedMemory.ReadWrite):
            print("Application is already running.")
            sys.exit(0)
    
    app = QtWidgets.QApplication(sys.argv)
    prog = Program()
    QtWidgets.QApplication.setQuitOnLastWindowClosed(False)
    sys.exit(app.exec_())

if __name__ == "__main__":
    main()

