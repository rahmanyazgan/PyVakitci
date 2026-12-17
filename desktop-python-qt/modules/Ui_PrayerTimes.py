# -*- coding: utf-8 -*-

# Form implementation generated from reading ui file 'PrayerTimes.ui'

from PyQt5 import QtCore, QtGui, QtWidgets


class Ui_Dialog(object):
    def setupUi(self, Dialog):
        Dialog.setObjectName("Dialog")
        Dialog.resize(740, 560)
        Dialog.setMinimumSize(QtCore.QSize(720, 520))
        font = QtGui.QFont()
        font.setFamily("Arial")
        font.setPointSize(10)
        Dialog.setFont(font)

        self.verticalLayout = QtWidgets.QVBoxLayout(Dialog)
        self.verticalLayout.setContentsMargins(10, 10, 10, 10)
        self.verticalLayout.setSpacing(8)
        self.verticalLayout.setObjectName("verticalLayout")

        self.topBarLayout = QtWidgets.QHBoxLayout()
        self.topBarLayout.setSpacing(8)
        self.topBarLayout.setObjectName("topBarLayout")

        self.titleLabel = QtWidgets.QLabel(Dialog)
        title_font = QtGui.QFont()
        title_font.setFamily("Arial")
        title_font.setPointSize(12)
        title_font.setBold(True)
        self.titleLabel.setFont(title_font)
        self.titleLabel.setObjectName("titleLabel")
        self.topBarLayout.addWidget(self.titleLabel)

        self.topBarLayout.addStretch(1)

        self.monthComboBox = QtWidgets.QComboBox(Dialog)
        self.monthComboBox.setMinimumWidth(160)
        combo_font = QtGui.QFont()
        combo_font.setFamily("Arial")
        combo_font.setPointSize(10)
        combo_font.setBold(True)
        self.monthComboBox.setFont(combo_font)
        self.monthComboBox.setObjectName("monthComboBox")
        self.topBarLayout.addWidget(self.monthComboBox)

        self.verticalLayout.addLayout(self.topBarLayout)

        self.tableView = QtWidgets.QTableView(Dialog)
        self.tableView.setFont(font)
        self.tableView.setEditTriggers(QtWidgets.QAbstractItemView.NoEditTriggers)
        self.tableView.setAlternatingRowColors(True)
        self.tableView.setSelectionMode(QtWidgets.QAbstractItemView.SingleSelection)
        self.tableView.setSelectionBehavior(QtWidgets.QAbstractItemView.SelectRows)
        self.tableView.setCornerButtonEnabled(False)
        self.tableView.setObjectName("tableView")
        self.tableView.horizontalHeader().setDefaultSectionSize(85)
        self.tableView.horizontalHeader().setMinimumSectionSize(70)
        self.tableView.horizontalHeader().setStretchLastSection(True)
        self.verticalLayout.addWidget(self.tableView)

        self.retranslateUi(Dialog)
        QtCore.QMetaObject.connectSlotsByName(Dialog)

    def retranslateUi(self, Dialog):
        _translate = QtCore.QCoreApplication.translate
        Dialog.setWindowTitle(_translate("Dialog", "Yıllık Vakitler (diyanet.gov.tr)"))
