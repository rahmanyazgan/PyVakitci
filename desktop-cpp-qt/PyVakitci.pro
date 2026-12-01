QT       += core gui widgets network sql multimedia

greaterThan(QT_MAJOR_VERSION, 4): QT += widgets

CONFIG += c++17

TARGET = PyVakitci
TEMPLATE = app

SOURCES += \
    src/main.cpp \
    src/MainWindow.cpp \
    src/PrayerVisuals.cpp \
    src/Weather.cpp \
    src/PrayerTimes.cpp \
    src/Calverter.cpp \
    src/DiyanetCountries.cpp \
    src/Themes.cpp \
    src/MediaController.cpp \
    src/HttpClient.cpp \
    src/Dialogs.cpp \
    src/Localization.cpp

HEADERS += \
    src/MainWindow.h \
    src/PrayerVisuals.h \
    src/Weather.h \
    src/PrayerTimes.h \
    src/Calverter.h \
    src/DiyanetCountries.h \
    src/Themes.h \
    src/MediaController.h \
    src/HttpClient.h \
    src/Dialogs.h \
    src/Localization.h

RESOURCES += \
    resources/resources.qrc

RC_ICONS = resources/cami.ico

win32: LIBS += -luser32 -lwininet
