# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

from PyQt5 import QtWidgets, QtGui, QtCore
from modules.Ui_About import Ui_Dialog
from modules.Localization import tr

class About(QtWidgets.QDialog, Ui_Dialog):
    """About dialog displaying application info and links."""

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setupUi(self)
        self.setWindowTitle(tr("hakkinda"))
        self.tabWidget.setTabText(0, tr("hakkinda"))
        self.tabWidget.setTabText(1, tr("bilgilendirme"))
        
        self.hakkinda_label.linkActivated.connect(self.openUrl)
        self.hata_bildirimi_label.linkActivated.connect(self.openUrl)
    
    def openUrl(self, url):
        """Open web URL in default system browser."""
        QtGui.QDesktopServices.openUrl(QtCore.QUrl(url))

    def siteyeGir(self, url):
        """Backward-compatible alias for openUrl."""
        self.openUrl(url)

# Backward compatibility alias
Hakkinda = About
