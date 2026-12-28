#!/usr/bin/python3
# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3
# Version: 1.8
# Platform: Cross-platform (Windows, Linux)

import datetime
import os
import platform
import re
import shutil
import subprocess
import sys
import threading
import urllib.request

from PyQt5 import QtCore, QtGui, QtMultimedia, QtWidgets

from modules.Calverter import Calverter
from modules.DiyanetCountries import DiyanetCountries
from modules.GetCities import GetCities
from modules.GetDistricts import GetDistricts
from modules.Localization import (
    LANGUAGES,
    detect_system_language,
    format_current_prayer,
    format_remaining_time,
    get_language,
    get_license_file,
    set_language,
    tr,
)
from modules.MediaController import MediaController
from modules.MonthlyPrayerTimes import MonthlyPrayerTimes
from modules.NetworkClient import NetworkClient
from modules.PrayerTimes import PrayerTimes
from modules.PrayerVisuals import PrayerClockWidget, SkyWidget
from modules.ReligiousDays import (
    ReligiousDaysDialog,
    ensure_religious_days_table,
    get_religious_day_for_date,
)
from modules.Themes import THEMES
from modules.Ui_PyVakitci import Ui_MainWindow
from modules.Weather import WeatherWidget

HIJRI_MONTHS_MAP = {
    "tr": ["Muharrem", "Safer", "Rebiülevvel", "Rebiülahir", "Cemaziyelevvel", "Cemaziyelahir",
           "Receb", "Şaban", "Ramazan", "Şevval", "Zilkade", "Zilhicce"],
    "en": ["Muharram", "Safar", "Rabi' I", "Rabi' II", "Jumada I", "Jumada II",
           "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"],
    "de": ["Muharram", "Safar", "Rabi' I", "Rabi' II", "Dschumada I", "Dschumada II",
           "Radschab", "Scha'ban", "Ramadan", "Schawwal", "Dhu l-qa'da", "Dhu l-hiddscha"],
    "ru": ["Мухаррам", "Сафар", "Раби аль-авваль", "Раби ас-сани", "Джумада аль-уля", "Джумада ас-сания",
           "Раджаб", "Шабан", "Рамадан", "Шавваль", "Зу-ль-када", "Зу-ль-хиджа"],
    "zh": ["穆哈兰姆月", "色法尔月", "赖比尔·敖外鲁月", "赖比尔·阿色尼月", "主马达·敖外鲁月", "主马达·阿色尼月",
           "热哲卜月", "舍尔邦月", "赖买丹月", "闪瓦鲁月", "都尔喀尔德月", "都尔黑哲月"],
    "ja": ["ムハッラム", "サファル", "ラビー・アル＝アウワル", "ラビー・アッ＝サーニー", "ジュマーダー・アル＝ウーラー", "ジュマーダー・アッ＝サーニー",
           "ラジャブ", "シャアバーン", "ラマダーン", "シャウワール", "ズー・アル＝カアダ", "ズー・アル＝ヒッジャ"],
    "hi": ["मुहर्रम", "सफ़र", "रबीउल अव्वल", "रबीउल आख़िर", "जुमादुल ऊला", "जुमादुल आख़िरा",
           "रजब", "शाबान", "रमज़ान", "शव्वाल", "ज़ुल क़ादा", "ज़ुल हिज्जा"],
    "it": ["Muharram", "Safar", "Rabi' I", "Rabi' II", "Jumada I", "Jumada II",
           "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"],
    "es": ["Muharram", "Safar", "Rabi' I", "Rabi' II", "Yumada I", "Yumada II",
           "Rayab", "Sha'ban", "Ramadán", "Shawwal", "Du al-Qa'da", "Du al-Hiyya"],
    "fr": ["Mouharram", "Safar", "Rabia al-awal", "Rabia al-thani", "Joumada al-oula", "Joumada al-akhira",
           "Rajab", "Chaabane", "Ramadan", "Chawwal", "Dhou al-qi'da", "Dhou al-hijja"],
    "bn": ["মুহররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি", "জমাদিউল আউয়াল", "জমাদিউস সানি",
           "রজব", "শাবান", "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ"],
    "pt": ["Muharram", "Safar", "Rabi' I", "Rabi' II", "Jumada I", "Jumada II",
           "Rajab", "Sha'ban", "Ramadã", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"],
    "nb": ["Muharram", "Safar", "Rabi al-awwal", "Rabi al-thani", "Jumada al-ula", "Jumada al-akhira",
           "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu al-qada", "Dhu al-hijja"],
    "sv": ["Muharram", "Safar", "Rabi al-awwal", "Rabi al-thani", "Jumada al-ula", "Jumada al-akhira",
           "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu al-qada", "Dhu al-hijja"],
    "nl": ["Muharram", "Safar", "Rabi al-awwal", "Rabi al-thani", "Djoemada al-oela", "Djoemada al-achira",
           "Radjab", "Sja'ban", "Ramadan", "Sjawwal", "Dhoe al-qa'da", "Dhoe al-hidjja"],
    "az": ["Məhərrəm", "Səfər", "Rəbiüləvvəl", "Rəbiülaxır", "Cəmadiyələvvəl", "Cəmadiyəlaxır",
           "Rəcəb", "Şaban", "Ramazan", "Şəvval", "Zilqədə", "Zilhiccə"],
    "id": ["Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadil Awal", "Jumadil Akhir",
           "Rajab", "Syaban", "Ramadan", "Syawal", "Zulkaidah", "Zulhijah"],
    "ko": ["무하람", "사파르", "라비 알아왈", "라비 알사니", "주마다 알울라", "주마다 알사니야",
           "라잡", "샤반", "라마단", "샤왈", "둘카다", "둘히자"],
}

_FIXED_HIJRI_RELIGIOUS_DAYS = {
    (3, 11): "Mevlid Kandili",
    (7, 1): "Üç Aylar'ın Başlangıcı",
    (7, 26): "Miraç Kandili",
    (8, 14): "Berat Kandili",
    (9, 1): "Ramazan'ın Başlangıcı",
    (9, 26): "Kadir Gecesi",
    (9, 29): "Arefe",
    (10, 1): "Ramazan Bayramı (1. gün)",
    (10, 2): "Ramazan Bayramı (2. gün)",
    (10, 3): "Ramazan Bayramı (3. gün)",
    (12, 9): "Arefe",
    (12, 10): "Kurban Bayramı (1. gün)",
    (12, 11): "Kurban Bayramı (2. gün)",
    (12, 12): "Kurban Bayramı (3. gün)",
    (12, 13): "Kurban Bayramı (4. gün)",
    (1, 1): "Hicri Yılbaşı",
    (1, 10): "Aşure Günü",
}


class PyVakitci(QtWidgets.QMainWindow, Ui_MainWindow):
    """Main window for the PyVakitci desktop prayer times application."""

    working_dir = ""
    diyanet_countries = None
    districts = None
    cities = None
    rlock = None
    database_file = None
    version = 1.8

    def __init__(self):
        super().__init__()
        self.setupUi(self)

        self.tabWidget.setUsesScrollButtons(False)
        self.tabWidget.tabBar().setExpanding(False)

        self.player = QtMultimedia.QMediaPlayer()

        self.init_variables()
        self.setup_modern_ui()
        self.setup_settings_and_weather_tabs()
        self.connect_signals()
        self.apply_fusion_style()
        self.prepare_working_dir()
        self.setup_regional_settings()
        self.center_on_screen()
        self.reset_default_sounds()
        self.apply_settings()
        self.retranslate_ui_dynamic()
        self.update_tray_icon()
        self.update_hijri_date()
        self.check_for_updates()
        self.start_clock_timer()
        self.init_multimedia()
        self.setup_sound_preview_buttons()

    def init_multimedia(self, file_path=""):
        if file_path:
            content = QtMultimedia.QMediaContent(QtCore.QUrl.fromLocalFile(file_path))
        else:
            content = QtMultimedia.QMediaContent()
        self.player.setMedia(content)

    def init_variables(self):
        self.volume = 0
        self.country = "TÜRKİYE"
        self.city = ""
        self.district = ""

        if getattr(sys, "frozen", False):
            exe_dir = os.path.dirname(sys.executable).replace(os.sep, "/")
            res_dir = os.path.normpath(os.path.join(exe_dir, "..", "Resources")).replace(os.sep, "/")
            self.app_dir = res_dir if os.path.exists(res_dir + "/sounds") else exe_dir
        else:
            self.app_dir = os.path.dirname(os.path.dirname(os.path.abspath(__file__))).replace(os.sep, "/")

        self.sounds_dir = (
            self.app_dir + "/sounds/"
            if os.path.exists(self.app_dir + "/sounds")
            else self.app_dir + "/ses_dosyalari/"
        )
        self.temp_path = QtCore.QDir.tempPath()
        self.settings_dir = QtCore.QDir.homePath() + "/.PyVakitci-" + str(self.version)
        self.settings_file = self.settings_dir + "/ayarlar.ini"

        self.diyanet_url = DiyanetCountries.BASE_URL
        GetCities.settingsFile = self.settings_file
        GetDistricts.settingsFile = self.settings_file

        self.default_settings_file = (
            self.app_dir + "/default_settings.ini"
            if os.path.exists(self.app_dir + "/default_settings.ini")
            else self.app_dir + "/ontanimli_ayarlar.ini"
        )

        self.settings = QtCore.QSettings(self.settings_file, QtCore.QSettings.IniFormat)
        self.default_settings = QtCore.QSettings(self.default_settings_file, QtCore.QSettings.IniFormat)

        saved_lang = self.settings.value("Ayarlar/dil", detect_system_language())
        set_language(saved_lang)
        self.language = saved_lang

        PyVakitci.diyanet_countries = DiyanetCountries()

        self.license_file = get_license_file(self.app_dir)
        self.basmala_file = self.sounds_dir + "besmele.mp3"

        loc = QtCore.QLocale(get_language())
        self.current_date_str = loc.toString(QtCore.QDate.currentDate(), "d MMMM yyyy")
        PrayerTimes.current_date = QtCore.QDate.currentDate().toString("dd.MM.yyyy")

        self.notification_shown = False
        self.religious_day_notified = False

        self.window_flag = self.windowFlags()
        self.notification_timer = None
        self.links = {}
        self.selected_location = ""

        self.preview_player = QtMultimedia.QMediaPlayer()
        self.play_icon = QtWidgets.QApplication.style().standardIcon(QtWidgets.QStyle.SP_MediaPlay)
        self.stop_icon = QtWidgets.QApplication.style().standardIcon(QtWidgets.QStyle.SP_MediaStop)
        self.active_preview_btn = None
        self.preview_player.mediaStatusChanged.connect(self._on_preview_status_changed)

        self.active_theme = "varsayilan"
        self.theme_actions = {}
        self.ui_mode = "saat"
        self._last_active_prayer = "imsak"

        self.rlock = threading.RLock()

    def connect_signals(self):
        # Rebuild View menu cleanly
        self.menuGorunum.clear()

        # 1. Interface layout mode (4 view options)
        self.ui_mode_group = QtWidgets.QActionGroup(self)
        self.ui_mode_group.setExclusive(True)

        self.action_prayer_clock = QtWidgets.QAction("⏱️ Vakit Saati", self)
        self.action_prayer_clock.setCheckable(True)
        self.action_prayer_clock.triggered.connect(lambda: self.apply_ui_mode("saat", save=True))

        self.action_sky_view = QtWidgets.QAction("🌙 Cam Kartlar", self)
        self.action_sky_view.setCheckable(True)
        self.action_sky_view.triggered.connect(lambda: self.apply_ui_mode("gokyuzu", save=True))

        self.action_modern_cards = QtWidgets.QAction("📋 Modern Kartlar", self)
        self.action_modern_cards.setCheckable(True)
        self.action_modern_cards.triggered.connect(lambda: self.apply_ui_mode("kartlar", save=True))

        self.action_classic_view = QtWidgets.QAction("🏛️ Klasik", self)
        self.action_classic_view.setCheckable(True)
        self.action_classic_view.triggered.connect(lambda: self.apply_ui_mode("klasik", save=True))

        for act in (self.action_prayer_clock, self.action_sky_view, self.action_modern_cards, self.action_classic_view):
            self.ui_mode_group.addAction(act)
            self.menuGorunum.addAction(act)

        self.menuGorunum.addSeparator()

        # 2. Color theme submenu
        self.menu_theme = QtWidgets.QMenu("Renk Teması", self.menuGorunum)
        self.theme_action_group = QtWidgets.QActionGroup(self)
        self.theme_action_group.setExclusive(True)

        for theme_key, theme_data in THEMES.items():
            action = QtWidgets.QAction(theme_data["name"], self)
            action.setCheckable(True)
            if theme_key == "varsayilan":
                action.setChecked(True)
            action.triggered.connect(lambda checked, k=theme_key: self.apply_theme(k, save=True))
            self.theme_action_group.addAction(action)
            self.menu_theme.addAction(action)
            self.theme_actions[theme_key] = action

        self.menuGorunum.addMenu(self.menu_theme)

        # 3. Window style submenu
        self.menu_window_style = QtWidgets.QMenu("Pencere Stili", self.menuGorunum)
        self.style_action_group = QtWidgets.QActionGroup(self)
        self.style_action_group.setExclusive(True)

        available_styles = {k.lower() for k in QtWidgets.QStyleFactory.keys()}

        self.actionFusion.setText("Fusion (Modern)")
        self.actionFusion.setCheckable(True)
        self.actionFusion.setChecked(True)
        self.actionFusion.triggered.connect(self.apply_fusion_style)

        self.actionWindowsVista.setText("Windows Vista")
        self.actionWindowsVista.setCheckable(True)
        self.actionWindowsVista.triggered.connect(self.apply_windows_vista_style)

        self.actionWindowsXP.setText("Klasik Windows")
        self.actionWindowsXP.setCheckable(True)
        self.actionWindowsXP.triggered.connect(self.apply_windows_classic_style)

        style_options = [
            (self.actionFusion, "fusion"),
            (self.actionWindowsVista, "windowsvista"),
            (self.actionWindowsXP, "windows"),
        ]
        for style_action, style_key in style_options:
            if style_key == "fusion" or style_key in available_styles:
                style_action.setFont(QtGui.QFont())
                self.style_action_group.addAction(style_action)
                self.menu_window_style.addAction(style_action)

        self.menuGorunum.addMenu(self.menu_window_style)

        # Menu, tray, and control signals
        self.actionCikis.triggered.connect(self.quit_app)
        self.actionVakitleriGoster.triggered.connect(self.show_prayer_times_popup)
        self.actionLisans.triggered.connect(self.open_license)
        self.actionHakkinda.triggered.connect(self.show_about_dialog)
        self.actionQtHakkinda.triggered.connect(QtWidgets.QApplication.aboutQt)
        self.ikon_goster_checkBox.stateChanged.connect(self.update_tray_icon)
        self.her_zaman_ustte_checkBox.stateChanged.connect(self.toggle_always_on_top)

        for cb in (
            self.sabah_ezani_oku_checkBox,
            self.ogle_ezani_oku_checkBox,
            self.ikindi_ezani_oku_checkBox,
            self.aksam_ezani_oku_checkBox,
            self.yatsi_ezani_oku_checkBox,
        ):
            cb.stateChanged.connect(self.update_dua_checkbox_state)

        self.erken_uyari_checkBox.stateChanged.connect(self.update_early_warning_state)
        self.vakitleri_guncelle_pushButton.clicked.connect(self.save_diyanet_monthly_times)
        self.vakitleri_goster_pushButton.clicked.connect(self.show_monthly_times_dialog)
        self.dini_gunler_pushButton.clicked.connect(self.show_religious_days_dialog)
        self.bolgesel_ayarlar_kaydet_pushButton.clicked.connect(self.save_settings)
        self.bolgesel_ayarlar_varsayilan_pushButton.clicked.connect(self.reset_default_settings)
        self.ayarlar_kaydet_pushButton.clicked.connect(self.save_settings)
        self.ayarlar_varsayilan_pushButton.clicked.connect(self.reset_default_settings)

        sound_pickers = [
            (self.sabah_toolButton, self.sabah_lineEdit),
            (self.ogle_toolButton, self.ogle_lineEdit),
            (self.ikindi_toolButton, self.ikindi_lineEdit),
            (self.aksam_toolButton, self.aksam_lineEdit),
            (self.yatsi_toolButton, self.yatsi_lineEdit),
            (self.dua_toolButton, self.dua_lineEdit),
            (self.sela_toolButton, self.sela_lineEdit),
            (self.uyari_toolButton, self.uyari_lineEdit),
        ]
        for btn, line_edit in sound_pickers:
            btn.clicked.connect(lambda _=False, le=line_edit: self.browse_sound_file(le))

        self.ses_kaydet_pushButton.clicked.connect(self.save_settings)
        self.ses_varsayilan_pushButton.clicked.connect(self.reset_default_sounds)
        self.trayIcon.activated.connect(self.on_tray_icon_activated)
        self.site_11_label.setOpenExternalLinks(False)
        self.site_11_label.linkActivated.connect(self.open_religious_days_page)
        self.pushButton_android.clicked.connect(self.open_risale_android)
        self.pushButton_ios.clicked.connect(self.open_risale_ios)
        self.horizontalSlider.valueChanged.connect(self.on_volume_changed)
        self.tabWidget.currentChanged.connect(self._on_tab_changed)

    def open_religious_days_page(self, _url=""):
        primary = "https://vakithesaplama.diyanet.gov.tr/icerik.php?icerik=153"
        fallback = f"https://vakithesaplama.diyanet.gov.tr/dinigunler.php?yil={QtCore.QDate.currentDate().year()}"
        self.open_url(primary if self.check_connection(primary) else fallback)

    def open_risale_android(self):
        self.open_url("https://play.google.com/store/apps/details?id=com.nesil.risalei_nur&hl=tr&gl=US")

    def open_risale_ios(self):
        self.open_url("https://apps.apple.com/az/app/risale-i-nur-k%C3%BClliyat%C4%B1-s%C3%B6z/id814437480")

    def update_tray_icon(self):
        if self.ikon_goster_checkBox.isChecked() and QtWidgets.QSystemTrayIcon.isSystemTrayAvailable():
            self.trayIcon.show()
            self.sistem_tepsisinde_baslat_checkBox.setEnabled(True)
            if self.sistem_tepsisinde_baslat_checkBox.isChecked():
                self.hide()
            else:
                self.show()
        else:
            self.sistem_tepsisinde_baslat_checkBox.setEnabled(False)
            self.sistem_tepsisinde_baslat_checkBox.setChecked(False)
            self.trayIcon.hide()
            self.show()

    def center_on_screen(self):
        screen = QtWidgets.QDesktopWidget().screenGeometry()
        self.move((screen.width() - self.geometry().width()) // 2, (screen.height() - self.geometry().height()) // 2)

    def prepare_working_dir(self):
        if not QtCore.QDir.exists(QtCore.QDir(self.settings_dir)):
            QtCore.QDir(QtCore.QDir.homePath()).mkpath(".PyVakitci-" + str(self.version))

        self.working_dir = self.settings_dir
        new_db = self.working_dir + "/pyvakitci.db"
        legacy_db = self.working_dir + "/diyanet.db"
        if not os.path.exists(new_db) and os.path.exists(legacy_db):
            try:
                os.replace(legacy_db, new_db)
            except OSError:
                pass
        PyVakitci.database_file = new_db
        ensure_religious_days_table(PyVakitci.database_file)

    def copy_default_settings(self):
        source = (
            self.app_dir + "/default_settings.ini"
            if os.path.exists(self.app_dir + "/default_settings.ini")
            else self.app_dir + "/ontanimli_ayarlar.ini"
        )
        dest = self.temp_path + "/default_settings.ini"
        if QtCore.QFile.exists(QtCore.QFile(source)):
            shutil.copy(source, dest)
        self.default_settings_file = dest

    def show_update_dialog(self, release_notes, version):
        msg_box = QtWidgets.QMessageBox()
        icon = QtGui.QIcon()
        icon.addPixmap(QtGui.QPixmap(":resimler/cami.ico"), QtGui.QIcon.Normal, QtGui.QIcon.Off)
        msg_box.setWindowIcon(icon)
        msg_box.setIcon(QtWidgets.QMessageBox.Question)
        msg_box.setWindowTitle("Güncelleme")

        yes_btn = QtWidgets.QPushButton("Yeni Kurulum (23 mb)")
        no_btn = QtWidgets.QPushButton("Güncelleme (2 mb)")
        cancel_cb = QtWidgets.QCheckBox("Bir Daha Gösterme")

        msg_box.addButton(yes_btn, QtWidgets.QMessageBox.YesRole)
        msg_box.addButton(no_btn, QtWidgets.QMessageBox.NoRole)
        msg_box.addButton(cancel_cb, QtWidgets.QMessageBox.RejectRole)
        msg_box.setDefaultButton(no_btn)

        version_str = str(version)
        msg_box.setText(
            "PyVakitci programının yeni sürümü mevcut.\n\n"
            f"PyVakitci {version_str} sürümündeki yenilikler:\n\n"
            f"{release_notes}\n\n"
            f"PyVakitci {version_str} sürümünü indirmek ister misiniz?"
        )
        msg_box.exec_()

        clicked = msg_box.clickedButton()
        if clicked == yes_btn:
            self.open_url("https://goo.gl/cPxj3s")
        elif clicked == no_btn:
            self.open_url("https://goo.gl/QBySgt")
        elif clicked == cancel_cb:
            self.otomatik_guncellestir_checkBox.setChecked(False)
            self.save_settings()

    def check_for_updates(self):
        if self.otomatik_guncellestir_checkBox.isChecked():
            url = "https://sourceforge.net/projects/pyvakitci2011/files/"
            file_url = "https://master.dl.sourceforge.net/project/pyvakitci2011"
            if self.check_connection(url):
                try:
                    resp = urllib.request.urlopen(file_url + "/Version", timeout=5)
                    remote_version = float(resp.read())
                    if self.version < remote_version:
                        notes_resp = urllib.request.urlopen(file_url + "/SurumNotlari", timeout=5)
                        release_notes = notes_resp.read().decode("utf-8")
                        self.show_update_dialog(release_notes, remote_version)
                except Exception:
                    pass

    def on_tray_icon_activated(self, reason):
        """Toggle main window visibility when tray icon is clicked."""
        if reason in (QtWidgets.QSystemTrayIcon.Trigger, QtWidgets.QSystemTrayIcon.DoubleClick):
            try:
                if self.isVisible() and not self.isMinimized():
                    self.hide()
                else:
                    self.tabWidget.setCurrentIndex(0)
                    self.showNormal()
                    self.activateWindow()
            except AttributeError:
                pass

    def apply_fusion_style(self):
        self.change_window_style("Fusion")

    def apply_windows_classic_style(self):
        self.change_window_style("Windows")

    def apply_windows_vista_style(self):
        self.change_window_style("windowsvista")

    def change_window_style(self, look_and_feel):
        style = QtWidgets.QStyleFactory.create(look_and_feel)
        if style is None:
            look_and_feel = "Fusion"
            style = QtWidgets.QStyleFactory.create(look_and_feel)
        self.window_style = look_and_feel
        if style is not None:
            QtWidgets.QApplication.setStyle(style)
        if hasattr(self, "actionFusion"):
            if look_and_feel == "Fusion":
                self.actionFusion.setChecked(True)
            elif look_and_feel == "windowsvista":
                self.actionWindowsVista.setChecked(True)
            elif look_and_feel == "Windows":
                self.actionWindowsXP.setChecked(True)
        if hasattr(self, "active_theme") and self.active_theme in THEMES:
            QtWidgets.QApplication.instance().setStyleSheet(THEMES[self.active_theme]["qss"])
        if hasattr(self, "settings") and self.settings is not None:
            self.settings.setValue("Ayarlar/gorunum", self.window_style)

    def setup_modern_ui(self):
        # 1. Animated 24-hour prayer clock dial widget
        self.prayer_clock_widget = PrayerClockWidget(self.pyvakitci_tab)
        self.prayer_clock_widget.setGeometry(QtCore.QRect(10, 8, 306, 378))
        self.prayer_clock_widget.hide()

        # 2. Dynamic sky & glass cards widget
        self.sky_widget = SkyWidget(self.pyvakitci_tab)
        self.sky_widget.setGeometry(QtCore.QRect(10, 8, 306, 378))
        self.sky_widget.show()

        # 3. Modern cards panel
        self.modern_panel = QtWidgets.QWidget(self.pyvakitci_tab)
        self.modern_panel.setGeometry(QtCore.QRect(10, 8, 306, 378))
        self.modern_panel.setObjectName("modern_panel")
        self.modern_panel.hide()

        # 30 FPS smooth animation timer
        self.anim_timer = QtCore.QTimer(self)
        self.anim_timer.timeout.connect(self._on_animation_tick)
        self.anim_timer.start(33)

        # Header location & date/time card
        self.modern_top_card = QtWidgets.QFrame(self.modern_panel)
        self.modern_top_card.setGeometry(QtCore.QRect(2, 2, 302, 74))
        self.modern_top_card.setObjectName("modern_ust_kart")

        self.modern_country_label = QtWidgets.QLabel(self.modern_top_card)
        self.modern_country_label.setGeometry(QtCore.QRect(14, 12, 145, 16))
        self.modern_country_label.setObjectName("modern_ulke_label")

        self.modern_city_label = QtWidgets.QLabel(self.modern_top_card)
        self.modern_city_label.setGeometry(QtCore.QRect(14, 29, 155, 24))
        self.modern_city_label.setObjectName("modern_sehir_label")

        self.modern_religious_day_label = QtWidgets.QLabel(self.modern_top_card)
        self.modern_religious_day_label.setGeometry(QtCore.QRect(14, 53, 155, 16))
        self.modern_religious_day_label.setObjectName("modern_dini_gun_label")

        self.modern_clock_label = QtWidgets.QLabel(self.modern_top_card)
        self.modern_clock_label.setGeometry(QtCore.QRect(140, 12, 148, 17))
        self.modern_clock_label.setAlignment(QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter)
        self.modern_clock_label.setObjectName("modern_saat_label")

        self.modern_gregorian_label = QtWidgets.QLabel(self.modern_top_card)
        self.modern_gregorian_label.setGeometry(QtCore.QRect(140, 33, 148, 17))
        self.modern_gregorian_label.setAlignment(QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter)
        self.modern_gregorian_label.setObjectName("modern_miladi_label")

        self.modern_hijri_label = QtWidgets.QLabel(self.modern_top_card)
        self.modern_hijri_label.setGeometry(QtCore.QRect(120, 51, 168, 17))
        self.modern_hijri_label.setAlignment(QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter)
        self.modern_hijri_label.setObjectName("modern_hicri_label")

        # Active prayer & countdown card
        self.modern_countdown_card = QtWidgets.QFrame(self.modern_panel)
        self.modern_countdown_card.setGeometry(QtCore.QRect(2, 82, 302, 68))
        self.modern_countdown_card.setObjectName("modern_sayac_kart")

        self.modern_prayer_status_label = QtWidgets.QLabel(self.modern_countdown_card)
        self.modern_prayer_status_label.setGeometry(QtCore.QRect(14, 12, 165, 20))
        self.modern_prayer_status_label.setObjectName("modern_vakit_durum_label")

        self.modern_remaining_title_label = QtWidgets.QLabel(self.modern_countdown_card)
        self.modern_remaining_title_label.setGeometry(QtCore.QRect(14, 36, 165, 18))
        self.modern_remaining_title_label.setObjectName("modern_kalan_baslik_label")

        self.modern_remaining_time_label = QtWidgets.QLabel(self.modern_countdown_card)
        self.modern_remaining_time_label.setGeometry(QtCore.QRect(168, 12, 120, 44))
        self.modern_remaining_time_label.setAlignment(QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter)
        self.modern_remaining_time_label.setObjectName("modern_kalan_sure_label")

        # Six prayer time row cards
        prayer_defs = [
            ("imsak", "İmsak"),
            ("gunes", "Güneş"),
            ("ogle", "Öğle"),
            ("ikindi", "İkindi"),
            ("aksam", "Akşam"),
            ("yatsi", "Yatsı"),
        ]
        self.modern_prayer_rows = {}
        start_y, row_height, row_step = 156, 34, 37

        for idx, (key, title) in enumerate(prayer_defs):
            y = start_y + idx * row_step
            row_frame = QtWidgets.QFrame(self.modern_panel)
            row_frame.setGeometry(QtCore.QRect(2, y, 302, row_height))
            row_frame.setProperty("vakitSatiri", "true")
            row_frame.setProperty("aktif", "false")

            name_lbl = QtWidgets.QLabel(title, row_frame)
            name_lbl.setGeometry(QtCore.QRect(14, 0, 100, row_height))
            name_lbl.setAlignment(QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter)
            name_lbl.setProperty("vakitAd", "true")
            name_lbl.setProperty("aktif", "false")

            badge_lbl = QtWidgets.QLabel("AKTİF", row_frame)
            badge_lbl.setGeometry(QtCore.QRect(122, 8, 56, 18))
            badge_lbl.setAlignment(QtCore.Qt.AlignCenter)
            badge_lbl.setProperty("vakitBadge", "true")
            badge_lbl.hide()

            time_lbl = QtWidgets.QLabel("--:--", row_frame)
            time_lbl.setGeometry(QtCore.QRect(195, 0, 93, row_height))
            time_lbl.setAlignment(QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter)
            time_lbl.setProperty("vakitSaat", "true")
            time_lbl.setProperty("aktif", "false")

            self.modern_prayer_rows[key] = {
                "frame": row_frame,
                "name": name_lbl,
                "badge": badge_lbl,
                "time": time_lbl,
            }

    def _create_weather_tab_icon(self):
        pix = QtGui.QPixmap(64, 64)
        pix.fill(QtCore.Qt.transparent)
        p = QtGui.QPainter(pix)
        p.setRenderHint(QtGui.QPainter.Antialiasing)
        p.setRenderHint(QtGui.QPainter.SmoothPixmapTransform)

        bg_grad = QtGui.QLinearGradient(0, 0, 0, 64)
        bg_grad.setColorAt(0.0, QtGui.QColor("#38bdf8"))
        bg_grad.setColorAt(1.0, QtGui.QColor("#0284c7"))
        p.setPen(QtCore.Qt.NoPen)
        p.setBrush(bg_grad)
        p.drawRoundedRect(QtCore.QRectF(4, 4, 56, 56), 14, 14)

        sun_grad = QtGui.QRadialGradient(24, 24, 14)
        sun_grad.setColorAt(0.0, QtGui.QColor("#fef08a"))
        sun_grad.setColorAt(0.7, QtGui.QColor("#facc15"))
        sun_grad.setColorAt(1.0, QtGui.QColor("#eab308"))
        p.setBrush(sun_grad)
        p.drawEllipse(QtCore.QPointF(24, 24), 11, 11)

        p.setBrush(QtGui.QColor("#ffffff"))
        cloud = QtGui.QPainterPath()
        cloud.setFillRule(QtCore.Qt.WindingFill)
        cloud.addRoundedRect(QtCore.QRectF(16, 31, 34, 15), 7.5, 7.5)
        cloud.addEllipse(QtCore.QPointF(26, 29), 9, 9)
        cloud.addEllipse(QtCore.QPointF(37, 27), 10, 10)
        p.drawPath(cloud)
        p.end()

        icon = QtGui.QIcon()
        icon.addPixmap(pix, QtGui.QIcon.Normal, QtGui.QIcon.Off)
        return icon

    def setup_settings_and_weather_tabs(self):
        # 1) Move Regional Settings into the Settings tab as a sub-tab
        self.bolgesel_ayarlar_groupBox.setParent(self.ayarlar_tab)

        self.settings_subtab_group = QtWidgets.QButtonGroup(self.ayarlar_tab)
        self.settings_subtab_group.setExclusive(True)

        self.btn_general_settings = QtWidgets.QPushButton("⚙️ Genel Ayarlar", self.ayarlar_tab)
        self.btn_general_settings.setGeometry(QtCore.QRect(13, 6, 148, 27))
        self.btn_general_settings.setCheckable(True)
        self.btn_general_settings.setChecked(True)
        self.btn_general_settings.setCursor(QtCore.Qt.PointingHandCursor)
        self.btn_general_settings.setProperty("ayarAltSekme", "true")

        self.btn_regional_settings = QtWidgets.QPushButton("🌍 Bölgesel Ayarlar", self.ayarlar_tab)
        self.btn_regional_settings.setGeometry(QtCore.QRect(166, 6, 148, 27))
        self.btn_regional_settings.setCheckable(True)
        self.btn_regional_settings.setCursor(QtCore.Qt.PointingHandCursor)
        self.btn_regional_settings.setProperty("ayarAltSekme", "true")

        self.settings_subtab_group.addButton(self.btn_general_settings, 0)
        self.settings_subtab_group.addButton(self.btn_regional_settings, 1)
        self.btn_general_settings.clicked.connect(lambda: self._switch_settings_subtab(0))
        self.btn_regional_settings.clicked.connect(lambda: self._switch_settings_subtab(1))

        self.ayarlar_groupBox.setTitle("")
        self.bolgesel_ayarlar_groupBox.setTitle("")

        settings_font = QtGui.QFont("Arial", 11)
        self.bolgesel_ayarlar_groupBox.setFont(settings_font)
        for widget in (
            self.bolgesel_ayarlar_ulke_label,
            self.bolgesel_ayarlar_sehir_label,
            self.bolgesel_ayarlar_ilce_label,
            self.ulkeler_comboBox,
            self.sehirler_comboBox,
            self.ilceler_comboBox,
            self.bolgesel_ayarlar_varsayilan_pushButton,
            self.bolgesel_ayarlar_kaydet_pushButton,
        ):
            widget.setFont(settings_font)

        common_rect = QtCore.QRect(13, 38, 301, 348)
        self.ayarlar_groupBox.setMinimumSize(QtCore.QSize(280, 348))
        self.ayarlar_groupBox.setGeometry(common_rect)
        self.bolgesel_ayarlar_groupBox.setMinimumSize(QtCore.QSize(280, 348))
        self.bolgesel_ayarlar_groupBox.setGeometry(common_rect)

        # General settings layout
        self.otomatik_calistir_checkBox.setGeometry(QtCore.QRect(10, 12, 285, 22))
        self.ikon_goster_checkBox.setGeometry(QtCore.QRect(10, 36, 285, 22))
        self.sistem_tepsisinde_baslat_checkBox.setGeometry(QtCore.QRect(10, 60, 285, 22))
        self.otomatik_guncellestir_checkBox.setGeometry(QtCore.QRect(10, 84, 285, 22))
        self.her_zaman_ustte_checkBox.setGeometry(QtCore.QRect(10, 108, 285, 22))
        self.besmele_ile_basla_checkBox.setGeometry(QtCore.QRect(10, 132, 285, 22))
        self.medya_duraklat_checkBox.setGeometry(QtCore.QRect(10, 156, 285, 22))
        self.medya_duraklat_checkBox.setToolTip(tr("medya_duraklat"))
        self.erken_uyari_checkBox.setGeometry(QtCore.QRect(10, 180, 225, 22))
        self.erken_uyari_spinBox.setGeometry(QtCore.QRect(240, 181, 42, 21))
        self.erken_uyari_sela_checkBox.setGeometry(QtCore.QRect(10, 204, 225, 22))
        self.erken_uyari_sela_spinBox.setGeometry(QtCore.QRect(240, 205, 42, 21))
        self.hicri_gun_ekle_checkBox.setGeometry(QtCore.QRect(10, 228, 225, 22))
        self.hicri_tarih_gun_ekle_spinBox.setGeometry(QtCore.QRect(240, 228, 42, 21))
        self.vakitleri_goster_pushButton.setGeometry(QtCore.QRect(15, 254, 130, 25))
        self.dini_gunler_pushButton.setGeometry(QtCore.QRect(152, 254, 130, 25))
        self.vakitleri_guncelle_pushButton.setGeometry(QtCore.QRect(15, 283, 267, 25))
        self.ayarlar_varsayilan_pushButton.setGeometry(QtCore.QRect(15, 313, 130, 27))
        self.ayarlar_kaydet_pushButton.setGeometry(QtCore.QRect(152, 313, 130, 27))

        # Regional settings layout
        self.bolgesel_ayarlar_ulke_label.setGeometry(QtCore.QRect(15, 28, 65, 23))
        self.ulkeler_comboBox.setGeometry(QtCore.QRect(80, 25, 205, 28))
        self.bolgesel_ayarlar_sehir_label.setGeometry(QtCore.QRect(15, 73, 65, 23))
        self.sehirler_comboBox.setGeometry(QtCore.QRect(80, 70, 205, 28))
        self.bolgesel_ayarlar_ilce_label.setGeometry(QtCore.QRect(15, 118, 65, 23))
        self.ilceler_comboBox.setGeometry(QtCore.QRect(80, 115, 205, 28))

        self.language_label = QtWidgets.QLabel(self.bolgesel_ayarlar_groupBox)
        self.language_label.setGeometry(QtCore.QRect(15, 163, 65, 23))
        self.language_label.setFont(QtGui.QFont("Arial", 10))
        self.language_label.setObjectName("bolgesel_ayarlar_dil_label")
        self.language_label.setText(tr("dil"))

        self.language_combo = QtWidgets.QComboBox(self.bolgesel_ayarlar_groupBox)
        self.language_combo.setGeometry(QtCore.QRect(80, 160, 205, 28))
        self.language_combo.setFont(QtGui.QFont("Arial", 9))
        self.language_combo.setObjectName("dil_comboBox")
        for code, name in LANGUAGES.items():
            self.language_combo.addItem(name, code)
        lang_idx = list(LANGUAGES.keys()).index(self.language) if self.language in LANGUAGES else 0
        self.language_combo.setCurrentIndex(lang_idx)
        self.language_combo.currentIndexChanged.connect(self.on_language_changed)

        self.bolgesel_ayarlar_varsayilan_pushButton.setGeometry(QtCore.QRect(15, 313, 130, 27))
        self.bolgesel_ayarlar_kaydet_pushButton.setGeometry(QtCore.QRect(152, 313, 130, 27))

        self._switch_settings_subtab(0)

        # 2) Weather widget in tab 2
        self.weather_widget = WeatherWidget(self.bolgesel_ayarlar_tab, cache_dir=self.settings_dir)
        self.weather_widget.setGeometry(QtCore.QRect(10, 8, 306, 378))
        self.weather_widget.auto_sync_changed.connect(self._on_weather_auto_sync_changed)
        self.weather_widget.show()

        self.tabWidget.setTabIcon(1, self._create_weather_tab_icon())
        self.tabWidget.setTabToolTip(0, tr("tab_saat"))
        self.tabWidget.setTabToolTip(1, tr("tab_hava"))
        self.tabWidget.setTabToolTip(2, tr("tab_ayarlar"))
        self.tabWidget.setTabToolTip(3, tr("tab_ses"))
        self.tabWidget.setTabToolTip(4, tr("tab_linkler"))

    def _on_weather_auto_sync_changed(self, enabled):
        self.prepare_working_dir()
        if not hasattr(self, "settings") or self.settings is None or self.settings.fileName() != self.settings_file:
            self.settings = QtCore.QSettings(self.settings_file, QtCore.QSettings.IniFormat)
        self.settings.setValue("Ayarlar/weather_auto_sync", "true" if enabled else "false")
        self.settings.sync()

    def _switch_settings_subtab(self, index):
        if index == 0:
            self.btn_general_settings.setChecked(True)
            self.ayarlar_groupBox.show()
            self.bolgesel_ayarlar_groupBox.hide()
        else:
            self.btn_regional_settings.setChecked(True)
            self.ayarlar_groupBox.hide()
            self.bolgesel_ayarlar_groupBox.show()

    def _on_animation_tick(self):
        if not self.isVisible() or self.isMinimized():
            return
        active_tab = self.tabWidget.currentIndex()
        if active_tab == 0:
            if self.ui_mode == "saat" and hasattr(self, "prayer_clock_widget"):
                self.prayer_clock_widget.step_animation()
            elif self.ui_mode == "gokyuzu" and hasattr(self, "sky_widget"):
                self.sky_widget.step_animation()
        elif active_tab == 1 and hasattr(self, "weather_widget"):
            self.weather_widget.step_animation()

    def apply_ui_mode(self, mode, save=False):
        if mode not in ("saat", "gokyuzu", "kartlar", "modern", "klasik"):
            mode = "saat"
        if mode == "modern":
            mode = "kartlar"
        self.ui_mode = mode

        self.bilgiler_groupBox.hide()
        self.namaz_vakitleri_groupBox.hide()
        self.modern_panel.hide()
        if hasattr(self, "prayer_clock_widget"):
            self.prayer_clock_widget.hide()
        if hasattr(self, "sky_widget"):
            self.sky_widget.hide()

        if mode == "saat":
            if hasattr(self, "prayer_clock_widget"):
                self.prayer_clock_widget.show()
            if hasattr(self, "action_prayer_clock"):
                self.action_prayer_clock.setChecked(True)
        elif mode == "gokyuzu":
            if hasattr(self, "sky_widget"):
                self.sky_widget.show()
            if hasattr(self, "action_sky_view"):
                self.action_sky_view.setChecked(True)
        elif mode == "kartlar":
            self.modern_panel.show()
            if hasattr(self, "action_modern_cards"):
                self.action_modern_cards.setChecked(True)
        else:
            self.bilgiler_groupBox.show()
            self.namaz_vakitleri_groupBox.show()
            if hasattr(self, "action_classic_view"):
                self.action_classic_view.setChecked(True)

        self._sync_visual_widgets()

        if save and hasattr(self, "settings") and self.settings is not None:
            self.settings.setValue("Ayarlar/arayuz_modu", self.ui_mode)

    def _sync_visual_widgets(self):
        prayer_times = {
            "imsak": getattr(PrayerTimes, "fajr", "--:--"),
            "gunes": getattr(PrayerTimes, "sunrise", "--:--"),
            "ogle": getattr(PrayerTimes, "dhuhr", "--:--"),
            "ikindi": getattr(PrayerTimes, "asr", "--:--"),
            "aksam": getattr(PrayerTimes, "maghrib", "--:--"),
            "yatsi": getattr(PrayerTimes, "isha", "--:--"),
        }
        active_key = getattr(self, "_last_active_prayer", "imsak") or "imsak"
        next_lbl = getattr(self, "sonraki_vakit_label", None)
        next_str = next_lbl.text() if next_lbl else ""
        remaining_str = self.kalan_sure_label.text() if hasattr(self, "kalan_sure_label") else "00:00:00"
        parts = remaining_str.split(":")
        if len(parts) == 3 and len(parts[0]) == 1:
            remaining_str = "0" + remaining_str

        time_str = QtCore.QTime.currentTime().toString("hh:mm:ss")
        self.current_time = time_str
        gregorian = getattr(self, "display_date", "") or QtCore.QDate.currentDate().toString("d MMMM yyyy")
        hijri = getattr(self, "hijri_date", "")
        rel_lbl = getattr(self, "dini_gun_label", None)
        rel_str = rel_lbl.text() if rel_lbl else ""
        country = getattr(self, "country", "") or "TÜRKİYE"
        city = getattr(self, "city", "") or ""
        location = getattr(self, "selected_location", "") or getattr(self, "district", "") or city
        theme = getattr(self, "active_theme", "varsayilan")

        if hasattr(self, "prayer_clock_widget"):
            self.prayer_clock_widget.update_data(
                country, city, location, gregorian, hijri, rel_str,
                time_str, active_key, next_str, remaining_str, prayer_times, theme,
            )
        if hasattr(self, "sky_widget"):
            self.sky_widget.update_data(
                country, city, location, gregorian, hijri, rel_str,
                time_str, active_key, next_str, remaining_str, prayer_times, theme,
            )
        if hasattr(self, "weather_widget"):
            self.weather_widget.set_theme(theme)

    def _update_modern_prayer_rows(self, active_key):
        self._last_active_prayer = active_key
        self._sync_visual_widgets()

        if not hasattr(self, "modern_prayer_rows"):
            return

        values = {
            "imsak": PrayerTimes.fajr,
            "gunes": PrayerTimes.sunrise,
            "ogle": PrayerTimes.dhuhr,
            "ikindi": PrayerTimes.asr,
            "aksam": PrayerTimes.maghrib,
            "yatsi": PrayerTimes.isha,
        }

        for key, widgets in self.modern_prayer_rows.items():
            widgets["time"].setText(values.get(key) or "--:--")
            active_str = "true" if key == active_key else "false"

            if widgets["frame"].property("aktif") != active_str:
                widgets["frame"].setProperty("aktif", active_str)
                widgets["name"].setProperty("aktif", active_str)
                widgets["time"].setProperty("aktif", active_str)
                widgets["badge"].hide()

                for w in (widgets["frame"], widgets["name"], widgets["time"]):
                    w.style().unpolish(w)
                    w.style().polish(w)
                    w.update()

    def set_link_colors(self, color):
        link_labels = [
            self.site_01_label, self.site_04_label, self.site_05_label,
            self.site_06_label, self.site_07_label, self.site_11_label,
            self.site_12_label,
        ]
        for lbl in link_labels:
            txt = lbl.text()
            if "color:" in txt:
                new_txt = re.sub(r"color:\s*#[0-9a-fA-F]+", f"color:{color}", txt)
            else:
                new_txt = re.sub(r'(<span style="[^"]*)"', rf'\1 color:{color};"', txt)
            lbl.setText(new_txt)

    def apply_theme(self, theme_key, save=False):
        if theme_key not in THEMES:
            theme_key = "varsayilan"
        self.active_theme = theme_key
        QtWidgets.QApplication.instance().setStyleSheet(THEMES[theme_key]["qss"])

        # Blue links on default light theme, white links on dark themes
        self.set_link_colors("#0000ff" if theme_key == "varsayilan" else "#ffffff")

        if theme_key in self.theme_actions:
            self.theme_actions[theme_key].setChecked(True)

        if save and hasattr(self, "settings") and self.settings is not None:
            self.settings.setValue("Ayarlar/tema", self.active_theme)

        self._sync_visual_widgets()

    def build_startup_vbs(self, enable):
        """Generate VBScript to create or remove Windows Startup shortcut."""
        win_dir = self.app_dir.replace("/", "\\")
        if enable:
            target = os.path.abspath(sys.executable if getattr(sys, "frozen", False) else sys.argv[0])
            return (
                "sub CreateShortcut()\n"
                "  dim shell, startupDir, shortcut\n"
                '  set shell = CreateObject("WScript.Shell")\n'
                '  startupDir = shell.SpecialFolders("Startup")\n'
                '  set shortcut = shell.CreateShortcut(startupDir + "\\PyVakitci.lnk")\n'
                f'  shortcut.TargetPath = "{target}"\n'
                "  shortcut.WindowStyle = 1\n"
                f'  shortcut.WorkingDirectory = "{win_dir}\\"\n'
                "  shortcut.Save\n"
                "end sub\n"
                "call CreateShortcut()\n"
            )
        return (
            "sub DeleteShortcut()\n"
            "  dim shortcut, fso, shell\n"
            '  Set shell = CreateObject("WScript.Shell")\n'
            '  shortcut = shell.SpecialFolders("Startup") + "\\PyVakitci.lnk"\n'
            '  Set fso = CreateObject("Scripting.FileSystemObject")\n'
            "  If fso.FileExists(shortcut) Then\n"
            "    fso.DeleteFile(shortcut)\n"
            "  End If\n"
            "end sub\n"
            "call DeleteShortcut()\n"
        )

    def configure_autostart(self):
        os_name = platform.system()
        if os_name == "Windows":
            try:
                win_ver = int(platform.version().split(".")[0])
            except Exception:
                win_ver = 10

            if win_ver >= 6:
                self.run_vbs_script(self.build_startup_vbs(self.otomatik_calistir_checkBox.isChecked()))
            else:
                import winreg
                exe_path = os.path.abspath(sys.executable if getattr(sys, "frozen", False) else sys.argv[0])
                reg_path = os.path.join("Software", "Microsoft", "Windows", "CurrentVersion", "Run")
                key_ex = winreg.OpenKeyEx(winreg.HKEY_LOCAL_MACHINE, reg_path, 0, winreg.KEY_ALL_ACCESS)
                if self.otomatik_calistir_checkBox.isChecked():
                    winreg.SetValueEx(key_ex, "PyVakitci", 0, winreg.REG_SZ, exe_path)
                else:
                    try:
                        winreg.DeleteValue(key_ex, "PyVakitci")
                    except Exception:
                        pass
                winreg.CloseKey(key_ex)

        elif os_name == "Linux":
            autostart_dir = os.path.expanduser("~/.config/autostart")
            desktop_file = os.path.join(autostart_dir, "pyvakitci.desktop")
            try:
                if self.otomatik_calistir_checkBox.isChecked():
                    os.makedirs(autostart_dir, exist_ok=True)
                    if getattr(sys, "frozen", False):
                        exec_cmd = f'"{os.path.abspath(sys.executable)}"'
                    else:
                        exec_cmd = f'"{sys.executable}" "{os.path.abspath(sys.argv[0])}"'
                    icon_path = os.path.join(self.app_dir, "images", "cami.png")
                    content = (
                        "[Desktop Entry]\n"
                        "Type=Application\n"
                        "Name=PyVakitci\n"
                        f"Exec={exec_cmd}\n"
                        f"Path={self.app_dir}\n"
                        f"Icon={icon_path}\n"
                        "X-GNOME-Autostart-enabled=true\n"
                    )
                    with open(desktop_file, "w", encoding="utf-8") as f:
                        f.write(content)
                elif os.path.exists(desktop_file):
                    os.remove(desktop_file)
            except OSError:
                pass

    def run_vbs_script(self, script_content):
        vbs_path = self.temp_path + "/pyvakitci.vbs"
        try:
            with open(vbs_path, "w", encoding="utf-8") as f:
                f.write(script_content)
            if QtCore.QFile.exists(QtCore.QFile(vbs_path)):
                subprocess.run(["wscript.exe", "//B", "//Nologo", vbs_path], timeout=5, check=False)
                QtCore.QFile(vbs_path).remove()
        except Exception:
            pass

    def start_with_basmala(self):
        if self.besmele_ile_basla_checkBox.isChecked():
            self.play_sound_file(self.basmala_file)

    def besmeleyleBasla(self):
        """Backward-compatible alias for start_with_basmala."""
        self.start_with_basmala()

    def toggle_always_on_top(self):
        was_visible = self.isVisible()
        state = self.windowState()
        if self.her_zaman_ustte_checkBox.isChecked():
            if self.window_flag is None:
                self.window_flag = self.windowFlags()
            self.setWindowFlags(self.window_flag | QtCore.Qt.WindowStaysOnTopHint)
        elif self.window_flag is not None:
            self.setWindowFlags(self.window_flag & ~QtCore.Qt.WindowStaysOnTopHint)

        if was_visible:
            self.show()
            self.setWindowState(state)

    def update_dua_checkbox_state(self):
        any_adhan = any(
            cb.isChecked()
            for cb in (
                self.sabah_ezani_oku_checkBox,
                self.ogle_ezani_oku_checkBox,
                self.ikindi_ezani_oku_checkBox,
                self.aksam_ezani_oku_checkBox,
                self.yatsi_ezani_oku_checkBox,
            )
        )
        self.dua_oku_checkBox.setEnabled(any_adhan)
        if not any_adhan:
            self.dua_oku_checkBox.setChecked(False)

    def update_early_warning_state(self):
        self.erken_uyari_spinBox.setEnabled(self.erken_uyari_checkBox.isChecked())
        self.uyari_sesi_checkBox.setEnabled(True)

    def browse_sound_file(self, line_edit):
        file_path, _ = QtWidgets.QFileDialog.getOpenFileName(
            self, "Aç", "", "Ses Dosyaları (*.mp3 *.ogg *.wma *.wav)"
        )
        if file_path:
            line_edit.setText(file_path)

    def toggle_mute(self):
        if self.volume is None:
            self.volume = self.horizontalSlider.value()
            self.horizontalSlider.setValue(0)
        else:
            self.horizontalSlider.setValue(self.volume)
            self.volume = None

    def on_volume_changed(self):
        self.volume = self.horizontalSlider.value()
        self.player.setVolume(self.volume)
        self.preview_player.setVolume(self.volume)

    def setup_sound_preview_buttons(self):
        rows = [
            (self.sabah_lineEdit, self.sabah_toolButton, self.sabah_ezani_oku_checkBox, 18),
            (self.ogle_lineEdit, self.ogle_toolButton, self.ogle_ezani_oku_checkBox, 56),
            (self.ikindi_lineEdit, self.ikindi_toolButton, self.ikindi_ezani_oku_checkBox, 94),
            (self.aksam_lineEdit, self.aksam_toolButton, self.aksam_ezani_oku_checkBox, 132),
            (self.yatsi_lineEdit, self.yatsi_toolButton, self.yatsi_ezani_oku_checkBox, 170),
            (self.dua_lineEdit, self.dua_toolButton, self.dua_oku_checkBox, 208),
            (self.sela_lineEdit, self.sela_toolButton, self.sela_oku_checkBox, 248),
            (self.uyari_lineEdit, self.uyari_toolButton, self.uyari_sesi_checkBox, 288),
        ]

        self.sound_play_buttons = []
        for line_edit, add_btn, check_box, y in rows:
            line_edit.setGeometry(QtCore.QRect(65, y - 1, 135, 25))
            add_btn.setGeometry(QtCore.QRect(205, y, 40, 23))

            play_btn = QtWidgets.QToolButton(self.ses_dosyalari_tab)
            play_btn.setGeometry(QtCore.QRect(248, y, 35, 23))
            play_btn.setIcon(self.play_icon)
            play_btn.setToolTip(tr("btn_oynat"))
            play_btn.setCursor(QtCore.Qt.PointingHandCursor)
            play_btn.clicked.connect(lambda _=False, le=line_edit, b=play_btn: self.toggle_sound_preview(le, b))
            play_btn.show()
            self.sound_play_buttons.append(play_btn)

            check_box.setGeometry(QtCore.QRect(292, y + 2, 21, 20))

    def toggle_sound_preview(self, line_edit, btn):
        if self.active_preview_btn == btn:
            self.preview_player.stop()
            btn.setIcon(self.play_icon)
            btn.setToolTip(tr("btn_oynat"))
            self.active_preview_btn = None
            return

        if self.active_preview_btn is not None:
            self.active_preview_btn.setIcon(self.play_icon)
            self.active_preview_btn.setToolTip(tr("btn_oynat"))
            self.preview_player.stop()
            self.active_preview_btn = None

        file_path = line_edit.text().strip()
        if not file_path or not os.path.exists(file_path):
            QtWidgets.QMessageBox.warning(self, "Hata", "Ses dosyası bulunamadı:\n" + file_path, "Tamam")
            return

        self.preview_player.setMedia(QtMultimedia.QMediaContent(QtCore.QUrl.fromLocalFile(file_path)))
        self.preview_player.setVolume(self.horizontalSlider.value())
        self.preview_player.play()
        btn.setIcon(self.stop_icon)
        btn.setToolTip(tr("btn_durdur"))
        self.active_preview_btn = btn

    def _on_preview_status_changed(self, status):
        if status in (QtMultimedia.QMediaPlayer.EndOfMedia, QtMultimedia.QMediaPlayer.StoppedState):
            if self.active_preview_btn is not None:
                self.active_preview_btn.setIcon(self.play_icon)
                self.active_preview_btn.setToolTip(tr("btn_oynat"))
                self.active_preview_btn = None

    def _on_tab_changed(self, index):
        if self.tabWidget.widget(index) != self.ses_dosyalari_tab and self.active_preview_btn is not None:
            self.preview_player.stop()
            self.active_preview_btn.setIcon(self.play_icon)
            self.active_preview_btn.setToolTip(tr("btn_oynat"))
            self.active_preview_btn = None

    def start_clock_timer(self):
        self.clock_timer = QtCore.QTimer()
        self.clock_timer.timeout.connect(self.update_clock)
        self.clock_timer.start(600)

    def update_clock(self):
        self.current_time = QtCore.QTime.currentTime().toString("hh:mm:ss")
        self.saat_label.setText(self.current_time)
        self.modern_clock_label.setText(self.current_time)

        loc = QtCore.QLocale(get_language())
        self.display_date = loc.toString(QtCore.QDate.currentDate(), "d MMMM yyyy")
        self.miladi_tarih.setText(self.display_date)
        self.modern_gregorian_label.setText(self.display_date)
        self._sync_visual_widgets()

        if self.current_date_str != self.display_date:
            self.current_date_str = self.display_date
            self.religious_day_notified = False
            self.update_hijri_date()
            self.fetch_prayer_times()

    def compute_hijri_date(self):
        extra_days = self.hicri_tarih_gun_ekle_spinBox.value() if self.hicri_gun_ekle_checkBox.isChecked() else 0
        db_hijri = (PrayerTimes.hijri_date or "").strip()
        self._applied_db_hijri = db_hijri

        if extra_days == 0 and db_hijri:
            self.hijri_date = db_hijri
            parts = db_hijri.split()
            if len(parts) >= 3:
                self.hijri_day = parts[0].lstrip("0") or parts[0]
                self.hijri_month = " ".join(parts[1:-1])
                self.hijri_year = parts[-1]
            else:
                self.hijri_day = ""
                self.hijri_month = ""
                self.hijri_year = ""
            return

        target_date = QtCore.QDate.currentDate().addDays(extra_days)

        hijri_months = HIJRI_MONTHS_MAP.get(get_language(), HIJRI_MONTHS_MAP["tr"])
        calverter = Calverter()
        jd = calverter.gregorian_to_jd(target_date.year(), target_date.month(), target_date.day())
        h_year, h_month, h_day = calverter.jd_to_islamic(jd)

        self.hijri_year = str(h_year)
        self.hijri_month = str(hijri_months[h_month - 1])
        self.hijri_day = str(h_day)
        self.hijri_date = f"{self.hijri_day} {self.hijri_month} {self.hijri_year}"

    def update_hijri_date(self):
        self.compute_hijri_date()
        self.hicri_tarih.setText(self.hijri_date)
        self.modern_hijri_label.setText(self.hijri_date)
        self.check_religious_days()

    def _resolve_hijri_month_number(self, month_name):
        norm = (month_name or "").strip().lower()
        if not norm:
            return None
        if norm == "recep":
            return 7
        for months in HIJRI_MONTHS_MAP.values():
            for idx, m in enumerate(months, 1):
                if m.lower() == norm:
                    return idx
        return None

    def check_religious_days(self):
        extra_days = self.hicri_tarih_gun_ekle_spinBox.value() if self.hicri_gun_ekle_checkBox.isChecked() else 0
        target_qdate = QtCore.QDate.currentDate().addDays(extra_days)
        target_date = datetime.date(target_qdate.year(), target_qdate.month(), target_qdate.day())

        religious_day = get_religious_day_for_date(self.database_file, target_date)
        if religious_day is None:
            # Fallback only for years outside the 2026-2035 Diyanet table
            try:
                h_day = int(self.hijri_day)
                h_year = int(self.hijri_year)
            except (TypeError, ValueError):
                h_day, h_year = None, None
            h_month = self._resolve_hijri_month_number(self.hijri_month)
            matches = []
            if h_day and h_month and h_year:
                fixed = _FIXED_HIJRI_RELIGIOUS_DAYS.get((h_month, h_day))
                if fixed:
                    matches.append(fixed)
                if h_month == 7 and 1 <= h_day <= 7 and target_date.weekday() == 3:
                    matches.append("Regaib Kandili")
            religious_day = " / ".join(matches)

        if religious_day:
            self.dini_gun_label.setText(f"<font color='#0174DF' size='3'>{religious_day}</font>")
            self.modern_religious_day_label.setText("✦ " + religious_day)
            if not self.religious_day_notified:
                self.show_notification("Dini Günler ve Geceler", f"\n{self.hijri_date} - {religious_day}")
                self.religious_day_notified = True
        else:
            self.dini_gun_label.clear()
            self.modern_religious_day_label.clear()

    def clear_labels(self):
        self.ulke_label.clear()
        self.sehir_label.clear()
        PrayerTimes.times = ""
        PrayerTimes.hijri_date = ""
        self.namaz_vakti_label.clear()
        self.imsak_saat_label.clear()
        self.gunes_saat_label.clear()
        self.ogle_saat_label.clear()
        self.ikindi_saat_label.clear()
        self.aksam_saat_label.clear()
        self.yatsi_saat_label.clear()
        self.sonraki_vakit_label.clear()
        self.kalan_sure_label.clear()
        if hasattr(self, "modern_country_label"):
            self.modern_country_label.clear()
            self.modern_city_label.clear()
            self.modern_prayer_status_label.clear()
            self.modern_remaining_title_label.clear()
            self.modern_remaining_time_label.setText("--:--:--")
            for widgets in self.modern_prayer_rows.values():
                widgets["time"].setText("--:--")
                widgets["badge"].hide()
                widgets["frame"].setProperty("aktif", "false")
                widgets["name"].setProperty("aktif", "false")
                widgets["time"].setProperty("aktif", "false")
            self._last_active_prayer = None

    def setup_regional_settings(self):
        self.clear_labels()
        self.ulkeler_comboBox.blockSignals(True)
        self.ulkeler_comboBox.clear()
        self.sehirler_comboBox.clear()

        for country in sorted(self.diyanet_countries.countries):
            self.ulkeler_comboBox.addItem(country)
        self.ulkeler_comboBox.blockSignals(False)

        self.ulkeler_comboBox.currentIndexChanged.connect(self.on_country_changed)
        self.sehirler_comboBox.currentIndexChanged.connect(self.on_city_changed)

    @staticmethod
    def _parse_int_setting(val, default=0):
        if val is None:
            return default
        if isinstance(val, bool):
            return 2 if val else 0
        if isinstance(val, str):
            v = val.strip().lower()
            if v in ("true", "1"):
                return 2
            if v in ("false", "0"):
                return 0
        try:
            return int(float(val))
        except (ValueError, TypeError):
            return default

    def load_settings(self):
        try:
            style = self.settings.value("Ayarlar/gorunum")
            if style:
                self.change_window_style(style)
            else:
                self.apply_fusion_style()

            saved_theme = self.settings.value("Ayarlar/tema")
            if not saved_theme or saved_theme not in THEMES:
                saved_theme = "varsayilan"
            self.apply_theme(saved_theme, save=False)

            saved_mode = self.settings.value("Ayarlar/arayuz_modu")
            if saved_mode not in ("saat", "gokyuzu", "kartlar", "modern", "klasik"):
                saved_mode = "saat"
            self.apply_ui_mode(saved_mode, save=False)

            country_idx = self._parse_int_setting(self.settings.value("Ayarlar/ulke"), 190)
            city_idx = self._parse_int_setting(self.settings.value("Ayarlar/sehir"), 77)
            district_idx = self._parse_int_setting(self.settings.value("Ayarlar/ilce"), 17)

            # Migration compatibility from legacy default (ulke=186, sehir=-1)
            if country_idx == 186 and city_idx < 0:
                tr_idx = self.ulkeler_comboBox.findText("TÜRKİYE")
                if tr_idx >= 0:
                    country_idx = tr_idx

            if self.ulkeler_comboBox.currentIndex() == country_idx:
                self.on_country_changed()
            else:
                self.ulkeler_comboBox.setCurrentIndex(country_idx)

            if self.sehirler_comboBox.count() > 0:
                if city_idx < 0 or city_idx >= self.sehirler_comboBox.count():
                    ist_idx = self.sehirler_comboBox.findText("İSTANBUL")
                    city_idx = ist_idx if ist_idx >= 0 else 0
                if self.sehirler_comboBox.currentIndex() == city_idx:
                    if self.ilceler_comboBox.count() == 0:
                        self.on_city_changed()
                else:
                    self.sehirler_comboBox.setCurrentIndex(city_idx)

            if self.ilceler_comboBox.count() > 0:
                if district_idx < 0 or district_idx >= self.ilceler_comboBox.count():
                    ist_dist_idx = self.ilceler_comboBox.findText("İSTANBUL")
                    district_idx = ist_dist_idx if ist_dist_idx >= 0 else 0
                self.ilceler_comboBox.setCurrentIndex(district_idx)

            # Load checkbox states
            checkbox_settings = [
                ("Ayarlar/otomatik_calistir", self.otomatik_calistir_checkBox, 2),
                ("Ayarlar/otomatik_guncelle", self.otomatik_guncellestir_checkBox, 2),
                ("Ayarlar/her_zaman_ustte", self.her_zaman_ustte_checkBox, 0),
                ("Ayarlar/besmele_ile_basla", self.besmele_ile_basla_checkBox, 2),
                ("Ayarlar/medya_duraklat", self.medya_duraklat_checkBox, 0),
                ("Ayarlar/sabah_ezani_oku", self.sabah_ezani_oku_checkBox, 2),
                ("Ayarlar/ogle_ezani_oku", self.ogle_ezani_oku_checkBox, 2),
                ("Ayarlar/ikindi_ezani_oku", self.ikindi_ezani_oku_checkBox, 2),
                ("Ayarlar/aksam_ezani_oku", self.aksam_ezani_oku_checkBox, 2),
                ("Ayarlar/yatsi_ezani_oku", self.yatsi_ezani_oku_checkBox, 2),
                ("Ayarlar/sela_oku", self.sela_oku_checkBox, 2),
                ("Ayarlar/dua_oku", self.dua_oku_checkBox, 2),
                ("Ayarlar/erken_uyari", self.erken_uyari_checkBox, 2),
                ("Ayarlar/erken_uyari_sela", self.erken_uyari_sela_checkBox, 2),
                ("Ayarlar/hicri_gun_ilave", self.hicri_gun_ekle_checkBox, 2),
            ]
            for key, cb, default_val in checkbox_settings:
                cb.setChecked(self._parse_int_setting(self.settings.value(key), default_val) == 2)

            self.configure_autostart()

            show_tray = self._parse_int_setting(self.settings.value("Ayarlar/ikon_goster"), 2)
            if show_tray == 0:
                self.ikon_goster_checkBox.setChecked(False)
                self.sistem_tepsisinde_baslat_checkBox.setEnabled(False)
                self.sistem_tepsisinde_baslat_checkBox.setChecked(False)
                self.trayIcon.hide()
            elif show_tray == 2:
                self.ikon_goster_checkBox.setChecked(True)
                self.sistem_tepsisinde_baslat_checkBox.setEnabled(True)
                self.trayIcon.show()

            start_in_tray = self._parse_int_setting(self.settings.value("Ayarlar/sistem_tepsisinde_baslat"), 0)
            self.sistem_tepsisinde_baslat_checkBox.setChecked(start_in_tray == 2)

            self.erken_uyari_spinBox.setValue(self._parse_int_setting(self.settings.value("Ayarlar/erken_uyari_suresi"), 45))
            self.erken_uyari_sela_spinBox.setValue(self._parse_int_setting(self.settings.value("Ayarlar/erken_uyari_suresi_sela"), 55))

            early_warning = self._parse_int_setting(self.settings.value("Ayarlar/erken_uyari"), 2)
            play_warning = self._parse_int_setting(self.settings.value("Ayarlar/uyari_sesi_cal"), 2)
            self.uyari_sesi_checkBox.setChecked(early_warning == 2 and play_warning == 2)

            self.hicri_tarih_gun_ekle_spinBox.setValue(self._parse_int_setting(self.settings.value("Ayarlar/ilave_gun_sayisi"), 0))

            weather_auto_sync = str(self.settings.value("Ayarlar/weather_auto_sync", "false")).strip().lower() in ("true", "1", "2")
            if hasattr(self, "weather_widget") and self.weather_widget:
                self.weather_widget.set_auto_sync(weather_auto_sync)

            volume_val = self._parse_int_setting(self.settings.value("Ses_Ayarlari/ses_ayari"), 30)
            self.horizontalSlider.setValue(volume_val)
            self.volume = self.horizontalSlider.value()

            sound_fields = [
                ("Ses_Ayarlari/sabah", self.sabah_lineEdit),
                ("Ses_Ayarlari/ogle", self.ogle_lineEdit),
                ("Ses_Ayarlari/ikindi", self.ikindi_lineEdit),
                ("Ses_Ayarlari/aksam", self.aksam_lineEdit),
                ("Ses_Ayarlari/yatsi", self.yatsi_lineEdit),
                ("Ses_Ayarlari/dua", self.dua_lineEdit),
                ("Ses_Ayarlari/uyari", self.uyari_lineEdit),
                ("Ses_Ayarlari/sela", self.sela_lineEdit),
            ]
            for key, line_edit in sound_fields:
                self._apply_sound_path(line_edit, self.settings.value(key))

        except TypeError:
            if QtCore.QFile.exists(self.settings_file):
                QtWidgets.QMessageBox.information(
                    self,
                    "Bilgilendirme",
                    "Ayar dosyasında bozukluk tespit edildiğinden silindi. \n\nAyarlarınızı yaptıktan sonra kaydetmelisiniz.",
                    QtWidgets.QMessageBox.Ok,
                )
                QtCore.QFile(self.settings_file).remove()
                self.reset_default_settings()

    @staticmethod
    def _apply_sound_path(line_edit, sound_file):
        if sound_file and isinstance(sound_file, str) and len(sound_file) > 0:
            line_edit.setText(sound_file)

    def reset_default_settings(self):
        self.clear_labels()
        self.statusbar.clearMessage()
        self.copy_default_settings()
        self.settings = QtCore.QSettings(self.default_settings_file, QtCore.QSettings.IniFormat)

        if QtCore.QFile.exists(QtCore.QFile(self.default_settings_file)):
            if QtCore.QFile.exists(QtCore.QFile(self.settings_file)):
                QtCore.QFile(self.settings_file).remove()
            self.load_settings()
            self.fetch_prayer_times()

    def reset_default_sounds(self):
        self.sabah_lineEdit.setText(self.sounds_dir + "sabah_saba.mp3")
        self.ogle_lineEdit.setText(self.sounds_dir + "ogle_rast.mp3")
        self.ikindi_lineEdit.setText(self.sounds_dir + "ikindi_hicaz.mp3")
        self.aksam_lineEdit.setText(self.sounds_dir + "aksam_segah.mp3")
        self.yatsi_lineEdit.setText(self.sounds_dir + "yatsi_ussak.mp3")
        self.dua_lineEdit.setText(self.sounds_dir + "ezan_duasi.mp3")
        self.uyari_lineEdit.setText(self.sounds_dir + "uyari.mp3")
        self.sela_lineEdit.setText(self.sounds_dir + "sela.mp3")

    def apply_settings(self):
        if QtCore.QFile.exists(QtCore.QFile(self.settings_file)):
            self.settings = QtCore.QSettings(self.settings_file, QtCore.QSettings.IniFormat)
            self.load_settings()
            self.fetch_prayer_times()
        else:
            self.settings = QtCore.QSettings(self.default_settings_file, QtCore.QSettings.IniFormat)
            self.reset_default_sounds()
            self.reset_default_settings()

    def save_settings(self):
        QtWidgets.QApplication.setOverrideCursor(QtCore.Qt.WaitCursor)
        self.prepare_working_dir()
        self.settings = QtCore.QSettings(self.settings_file, QtCore.QSettings.IniFormat)

        self.settings.setValue("Ayarlar/gorunum", self.window_style)
        self.settings.setValue("Ayarlar/tema", self.active_theme)
        self.settings.setValue("Ayarlar/arayuz_modu", self.ui_mode)
        self.settings.setValue("Ayarlar/ulke", self.ulkeler_comboBox.currentIndex())
        self.settings.setValue("Ayarlar/sehir", self.sehirler_comboBox.currentIndex())
        self.settings.setValue("Ayarlar/ilce", self.ilceler_comboBox.currentIndex())
        self.settings.setValue("Ayarlar/otomatik_calistir", self.otomatik_calistir_checkBox.checkState())
        self.configure_autostart()
        self.settings.setValue("Ayarlar/ikon_goster", self.ikon_goster_checkBox.checkState())
        self.settings.setValue("Ayarlar/sistem_tepsisinde_baslat", self.sistem_tepsisinde_baslat_checkBox.checkState())
        self.settings.setValue("Ayarlar/otomatik_guncelle", self.otomatik_guncellestir_checkBox.checkState())
        self.check_for_updates()
        self.settings.setValue("Ayarlar/her_zaman_ustte", self.her_zaman_ustte_checkBox.checkState())
        self.settings.setValue("Ayarlar/besmele_ile_basla", self.besmele_ile_basla_checkBox.checkState())
        self.settings.setValue("Ayarlar/medya_duraklat", self.medya_duraklat_checkBox.checkState())
        self.settings.setValue("Ayarlar/sabah_ezani_oku", self.sabah_ezani_oku_checkBox.checkState())
        self.settings.setValue("Ayarlar/ogle_ezani_oku", self.ogle_ezani_oku_checkBox.checkState())
        self.settings.setValue("Ayarlar/ikindi_ezani_oku", self.ikindi_ezani_oku_checkBox.checkState())
        self.settings.setValue("Ayarlar/aksam_ezani_oku", self.aksam_ezani_oku_checkBox.checkState())
        self.settings.setValue("Ayarlar/yatsi_ezani_oku", self.yatsi_ezani_oku_checkBox.checkState())
        self.settings.setValue("Ayarlar/dua_oku", self.dua_oku_checkBox.checkState())
        self.settings.setValue("Ayarlar/sela_oku", self.sela_oku_checkBox.checkState())
        self.settings.setValue("Ayarlar/uyari_sesi_cal", self.uyari_sesi_checkBox.checkState())
        self.settings.setValue("Ayarlar/erken_uyari", self.erken_uyari_checkBox.checkState())
        self.settings.setValue("Ayarlar/erken_uyari_suresi", self.erken_uyari_spinBox.text())
        self.settings.setValue("Ayarlar/erken_uyari_sela", self.erken_uyari_sela_checkBox.checkState())
        self.settings.setValue("Ayarlar/erken_uyari_suresi_sela", self.erken_uyari_sela_spinBox.text())
        self.settings.setValue("Ayarlar/hicri_gun_ilave", self.hicri_gun_ekle_checkBox.checkState())
        self.settings.setValue("Ayarlar/ilave_gun_sayisi", self.hicri_tarih_gun_ekle_spinBox.text())
        if hasattr(self, "weather_widget") and self.weather_widget:
            self.settings.setValue("Ayarlar/weather_auto_sync", "true" if self.weather_widget.auto_sync_enabled else "false")
        self.settings.setValue("Ses_Ayarlari/sabah", self.sabah_lineEdit.text())
        self.settings.setValue("Ses_Ayarlari/ogle", self.ogle_lineEdit.text())
        self.settings.setValue("Ses_Ayarlari/ikindi", self.ikindi_lineEdit.text())
        self.settings.setValue("Ses_Ayarlari/aksam", self.aksam_lineEdit.text())
        self.settings.setValue("Ses_Ayarlari/yatsi", self.yatsi_lineEdit.text())
        self.settings.setValue("Ses_Ayarlari/dua", self.dua_lineEdit.text())
        self.settings.setValue("Ses_Ayarlari/uyari", self.uyari_lineEdit.text())
        self.settings.setValue("Ses_Ayarlari/sela", self.sela_lineEdit.text())
        self.settings.setValue("Ses_Ayarlari/ses_ayari", self.horizontalSlider.value())
        self.volume = self.horizontalSlider.value()

        self.update_hijri_date()
        QtWidgets.QApplication.setOverrideCursor(QtCore.Qt.ArrowCursor)
        self.fetch_prayer_times()

    def refresh_database(self):
        PrayerTimes.db_location_matched = True
        if hasattr(self, "label_timer") and self.label_timer.isActive():
            self.label_timer.stop()
        self.save_diyanet_monthly_times()

    def update_location_info(self):
        self.country = self.ulkeler_comboBox.currentText()
        self.city = self.sehirler_comboBox.currentText()
        self.district = self.ilceler_comboBox.currentText()

        self.ulke_label.setText(self.country)
        if self.district:
            self.selected_location = self.district
            if self.city and self.city != self.country and self.city != self.district:
                self.sehir_label.setText(self.district)
                self.sehir_label.setToolTip(f"{self.city} / {self.district}")
                self.modern_country_label.setText(f"{self.country} • {self.city}")
                self.modern_city_label.setText(self.district)
                self.modern_city_label.setToolTip(f"{self.city} / {self.district}")
            else:
                self.sehir_label.setText(self.district)
                self.sehir_label.setToolTip(self.district)
                self.modern_country_label.setText(self.country)
                self.modern_city_label.setText(self.district)
                self.modern_city_label.setToolTip(self.district)
        else:
            self.selected_location = self.city
            self.sehir_label.setText(self.city)
            self.sehir_label.setToolTip(self.city)
            self.modern_country_label.setText(self.country)
            self.modern_city_label.setText(self.city)
            self.modern_city_label.setToolTip(self.city)

        PrayerTimes.country = self.diyanet_countries.countries.get(self.country)
        PrayerTimes.city = self.cities.get(self.city) if (self.city and self.cities) else None

        if self.district and self.districts and self.links:
            PrayerTimes.district = self.districts.get(self.district)
            PrayerTimes.link = self.links.get(self.district)
        else:
            PrayerTimes.district = None
            PrayerTimes.link = None

        PrayerTimes.selected_city = self.selected_location
        if hasattr(self, "weather_widget"):
            self.weather_widget.set_location(
                self.country, self.city, self.selected_location, getattr(self, "active_theme", "varsayilan")
            )

    def fetch_prayer_times(self):
        self.clear_labels()
        self.statusbar.clearMessage()

        self.update_location_info()
        PrayerTimes.current_date = QtCore.QDate.currentDate().toString("dd.MM.yyyy")
        db_exists = (
            bool(self.database_file)
            and QtCore.QFile.exists(self.database_file)
            and QtCore.QFile(self.database_file).size() > 0
        )

        if (self.country and self.city) or db_exists:
            if not db_exists:
                self.save_diyanet_monthly_times()

            if db_exists or (self.ulkeler_comboBox.currentIndex() >= 0 and self.sehirler_comboBox.currentIndex() >= 0):
                if not self.rlock._is_owned():
                    worker = PrayerTimes(self, self.selected_location)
                    worker.start()

            if hasattr(self, "label_timer") and self.label_timer.isActive():
                self.label_timer.stop()
            self.label_timer = QtCore.QTimer()
            self.label_timer.timeout.connect(self.update_prayer_labels)
            self.label_timer.start(500)

    def save_daily_times_to_ini(self):
        if PrayerTimes.times:
            self.settings.setValue("Vakitler/imsak", PrayerTimes.fajr)
            self.settings.setValue("Vakitler/gunes", PrayerTimes.sunrise)
            self.settings.setValue("Vakitler/ogle", PrayerTimes.dhuhr)
            self.settings.setValue("Vakitler/ikindi", PrayerTimes.asr)
            self.settings.setValue("Vakitler/aksam", PrayerTimes.maghrib)
            self.settings.setValue("Vakitler/yatsi", PrayerTimes.isha)
            self.settings.setValue("Vakitler/sela", self.erken_uyari_sela_spinBox.text())

    def update_prayer_labels(self):
        hour_min = QtCore.QTime.currentTime().toString("hh:mm")
        self.current_time = QtCore.QTime.currentTime().toString("hh:mm:ss")
        self.current_hour_min = hour_min

        if PrayerTimes.times:
            db_loc = PrayerTimes.db_location
            if db_loc and PrayerTimes.normalize_location(db_loc) != PrayerTimes.normalize_location(self.selected_location):
                self.selected_location = db_loc
                self.sehir_label.setText(db_loc)
                self.modern_city_label.setText(db_loc)
                if hasattr(self, "weather_widget"):
                    self.weather_widget.set_location(
                        self.country, self.city or db_loc, db_loc, getattr(self, "active_theme", "varsayilan")
                    )

            self.statusbar.showMessage(tr("kaynak"))
            self.save_daily_times_to_ini()
            if getattr(self, "_applied_db_hijri", None) != (PrayerTimes.hijri_date or "").strip():
                self.update_hijri_date()

            try:
                f, s, d, a, m, i = (
                    PrayerTimes.fajr, PrayerTimes.sunrise, PrayerTimes.dhuhr,
                    PrayerTimes.asr, PrayerTimes.maghrib, PrayerTimes.isha,
                )
                red = lambda t: f"<font color='#FF0000'>{t}</font>"

                if "00:00" <= hour_min < f:
                    self.set_prayer_label_data(
                        f, s, d, a, m, red(i),
                        format_current_prayer("yatsi"), format_remaining_time("imsak"), "yatsi",
                    )
                if f <= hour_min < s:
                    self.set_prayer_label_data(
                        red(f), s, d, a, m, i,
                        format_current_prayer("imsak"), format_remaining_time("gunes"), "imsak",
                    )
                    self.check_religious_days()
                    self.check_prayer_alert(tr("namaz_vakitleri_tray"), self.sabah_lineEdit.text(), self.imsak_saat_label.text(), "imsak")

                if s <= hour_min < d:
                    self.set_prayer_label_data(
                        f, red(s), d, a, m, i,
                        format_current_prayer("gunes"), format_remaining_time("ogle"), "gunes",
                    )
                if d <= hour_min < a:
                    self.set_prayer_label_data(
                        f, s, red(d), a, m, i,
                        format_current_prayer("ogle"), format_remaining_time("ikindi"), "ogle",
                    )
                    self.check_religious_days()
                    self.check_prayer_alert(tr("namaz_vakitleri_tray"), self.ogle_lineEdit.text(), self.ogle_saat_label.text(), "ogle")

                if a <= hour_min < m:
                    self.set_prayer_label_data(
                        f, s, d, red(a), m, i,
                        format_current_prayer("ikindi"), format_remaining_time("aksam"), "ikindi",
                    )
                    self.check_religious_days()
                    self.check_prayer_alert(tr("namaz_vakitleri_tray"), self.ikindi_lineEdit.text(), self.ikindi_saat_label.text(), "ikindi")

                if m <= hour_min < i:
                    self.set_prayer_label_data(
                        f, s, d, a, red(m), i,
                        format_current_prayer("aksam"), format_remaining_time("yatsi"), "aksam",
                    )
                    self.check_religious_days()
                    self.check_prayer_alert(tr("namaz_vakitleri_tray"), self.aksam_lineEdit.text(), self.aksam_saat_label.text(), "aksam")

                if i <= hour_min <= "23:59":
                    self.set_prayer_label_data(
                        f, s, d, a, m, red(i),
                        format_current_prayer("yatsi"), format_remaining_time("imsak"), "yatsi",
                    )
                    self.check_religious_days()
                    self.check_prayer_alert(tr("namaz_vakitleri_tray"), self.yatsi_lineEdit.text(), self.yatsi_saat_label.text(), "yatsi")
            except ValueError:
                pass
        else:
            if PrayerTimes.date_error and not PrayerTimes.connection_error:
                self.label_timer.stop()
                self.statusbar.clearMessage()
                QtWidgets.QMessageBox.warning(
                    self,
                    "Tarih Hatası",
                    'Sisteminizin tarihi yanlış. Tarihi düzelttikten sonra veya "Vakitleri yıllık olarak al." '
                    "seçeneğinin işaretini kaldırdıktan sonra Ayarlar sekmesindeki Kaydet butonuna tıklayın.",
                    "Tamam",
                )
            else:
                PrayerTimes.date_error = False

        if PrayerTimes.db_location_matched is False and not PrayerTimes.connection_error:
            self.refresh_database()

    def set_prayer_label_data(self, fajr, sunrise, dhuhr, asr, maghrib, isha, current_text, next_text, active_key):
        self.imsak_saat_label.setText(fajr)
        self.gunes_saat_label.setText(sunrise)
        self.ogle_saat_label.setText(dhuhr)
        self.ikindi_saat_label.setText(asr)
        self.aksam_saat_label.setText(maghrib)
        self.yatsi_saat_label.setText(isha)
        self.namaz_vakti_label.setText(current_text)
        self.current_prayer_text = current_text
        self.sonraki_vakit_label.setText(next_text)

        self.modern_prayer_status_label.setText(current_text)
        self.modern_remaining_title_label.setText(next_text.replace(" :", ""))

        self._update_modern_prayer_rows(active_key)
        self.check_remaining_time(active_key)

    @staticmethod
    def _parse_label_hm(label_text):
        clean = str(label_text).replace("<font color='#FF0000'>", "").replace("</font>", "")
        hour, minute = clean.split(":")
        return int(hour), int(minute)

    def check_remaining_time(self, active_key):
        now = QtCore.QTime.currentTime()
        now_h, now_m, now_s = now.hour(), now.minute(), now.second()
        now_total = now_h * 60 + now_m

        next_label_map = {
            "imsak": self.gunes_saat_label,
            "gunes": self.ogle_saat_label,
            "ogle": self.ikindi_saat_label,
            "ikindi": self.aksam_saat_label,
            "aksam": self.yatsi_saat_label,
            "yatsi": self.imsak_saat_label,
        }
        target_label = next_label_map.get(active_key)
        if target_label is None:
            return

        target_h, target_m = self._parse_label_hm(target_label.text())
        if active_key == "yatsi" and not (target_h >= now_h >= 0):
            remaining_min = (24 * 60) - now_total + (target_h * 60 + target_m)
        else:
            remaining_min = (target_h * 60 + target_m) - now_total

        self.check_early_warning(remaining_min)
        if active_key == "gunes" and self.sela_oku_checkBox.isChecked() and self.erken_uyari_sela_checkBox.isChecked():
            self.check_friday_sala(str(remaining_min))

        self.update_countdown_display(target_h, target_m, now_h, now_m, now_s)

    def update_countdown_display(self, target_h, target_m, now_h, now_m, now_s):
        target_td = datetime.timedelta(hours=target_h, minutes=target_m)
        now_td = datetime.timedelta(hours=now_h, minutes=now_m, seconds=now_s)

        remaining_str = str(target_td - now_td)
        # Strip "-1 day, " prefix when crossing midnight
        remaining_str = remaining_str[remaining_str.rfind(" ") + 1:]
        parts = remaining_str.split(":")
        if len(parts) == 3 and len(parts[0]) == 1:
            remaining_str = "0" + remaining_str

        self.kalan_sure_label.setText(remaining_str)
        self.modern_remaining_time_label.setText(remaining_str)

    def check_early_warning(self, remaining_min):
        try:
            if (
                remaining_min == int(self.erken_uyari_spinBox.text())
                and self.erken_uyari_checkBox.isChecked()
                and not self.notification_shown
            ):
                self.trayIcon.showMessage(
                    tr("erken_uyari"),
                    f"{self.sonraki_vakit_label.text()} {remaining_min} {tr('dakika')}",
                    self.trayIcon.NoIcon,
                    20000,
                )
                self.notification_shown = True
                if self.uyari_sesi_checkBox.isChecked():
                    self.play_sound_file(self.uyari_lineEdit.text())
                self.start_notification_cooldown()
        except Exception:
            pass

    def show_notification(self, title, message):
        self.trayIcon.showMessage(title, message, self.trayIcon.NoIcon, 20000)

    def show_prayer_times_popup(self):
        location = self.ilceler_comboBox.currentText() or self.sehirler_comboBox.currentText()
        status = getattr(self, "current_prayer_text", "").replace("Şimdi ", "")
        title = tr("vakitler_icin_fmt").replace("%1", location).replace("%2", status)
        self.show_notification(title, self.format_prayer_times_message())

    def format_prayer_times_message(self):
        try:
            return (
                f"{tr('imsak')}: {PrayerTimes.fajr}\t{tr('gunes')}: {PrayerTimes.sunrise}\n"
                f"{tr('ogle')}: {PrayerTimes.dhuhr}\t{tr('ikindi')}: {PrayerTimes.asr}\n"
                f"{tr('aksam')}: {PrayerTimes.maghrib}\t{tr('yatsi')}: {PrayerTimes.isha}"
            )
        except AttributeError:
            return tr("hava_hata")

    def _is_adhan_enabled(self, prayer_key):
        checkbox_map = {
            "imsak": self.sabah_ezani_oku_checkBox,
            "ogle": self.ogle_ezani_oku_checkBox,
            "ikindi": self.ikindi_ezani_oku_checkBox,
            "aksam": self.aksam_ezani_oku_checkBox,
            "yatsi": self.yatsi_ezani_oku_checkBox,
        }
        cb = checkbox_map.get(prayer_key)
        return cb.isChecked() if cb is not None else False

    def check_prayer_alert(self, title, sound_file, label_time, prayer_key):
        try:
            match = re.search(">(.*)<", label_time)
            if match and match.group(1) == self.current_time[:5] and not self.notification_shown:
                self.show_notification(title, self.format_prayer_times_message())
                self.notification_shown = True
                if self._is_adhan_enabled(prayer_key):
                    self.play_adhan(sound_file)
                self.start_notification_cooldown()
        except Exception:
            pass

    def start_notification_cooldown(self):
        if self.notification_timer is not None and self.notification_timer.isActive():
            self.notification_timer.stop()
        self.notification_timer = QtCore.QTimer()
        self.notification_timer.timeout.connect(self.reset_notification_flag)
        self.notification_timer.start(120000)

    def reset_notification_flag(self):
        self.notification_shown = False
        if self.notification_timer is not None:
            self.notification_timer.stop()

    def play_sound_file(self, file_path):
        self.init_multimedia(file_path)
        try:
            self.player.stop()
        except Exception:
            pass
        self.player.play()

    def pause_system_media(self):
        if self.medya_duraklat_checkBox.isChecked():
            MediaController.pause()

    def _disconnect_media_signals(self):
        for slot in (self.play_adhan_dua, self.on_playback_finished):
            try:
                self.player.mediaStatusChanged.disconnect(slot)
            except TypeError:
                pass

    def play_adhan(self, file_path):
        self.pause_system_media()
        self._disconnect_media_signals()
        self.play_sound_file(file_path)
        self.player.mediaStatusChanged.connect(self.play_adhan_dua)

    def play_adhan_dua(self, status):
        if status == self.player.EndOfMedia:
            self._disconnect_media_signals()
            if self.dua_oku_checkBox.isChecked():
                self.init_multimedia(self.dua_lineEdit.text())
                self.player.play()
                self.player.mediaStatusChanged.connect(self.on_playback_finished)
            else:
                self.on_playback_finished(self.player.EndOfMedia)

    def on_playback_finished(self, status=None):
        if status is None or status == self.player.EndOfMedia:
            self._disconnect_media_signals()
            self.player.stop()
            self.init_multimedia("")

    def check_friday_sala(self, remaining_minutes):
        today = QtCore.QDate.currentDate()
        try:
            if (
                (today.dayOfWeek() == 5 or today.toString("dddd") == "Cuma")
                and self.namaz_vakti_label.text() in ("Şimdi Güneş Vakti", format_current_prayer("gunes"))
                and str(remaining_minutes) == self.erken_uyari_sela_spinBox.text()
                and not self.notification_shown
            ):
                self.show_notification("Hâyırlı Cumalar", "\nSela okunuyor.")
                self.notification_shown = True
                self.play_sala()
                self.start_notification_cooldown()
        except Exception:
            pass

    def play_sala(self):
        self.pause_system_media()
        self._disconnect_media_signals()
        self.play_sound_file(self.sela_lineEdit.text())
        self.player.mediaStatusChanged.connect(self.on_playback_finished)

    def on_country_changed(self):
        self.update_region_labels(self.ulkeler_comboBox.currentText())
        self.sehirler_comboBox.blockSignals(True)
        self.sehirler_comboBox.clear()
        self.sehirler_comboBox.blockSignals(False)
        self.fetch_cities()

    def fetch_cities(self):
        self.cities = None
        if self.ulkeler_comboBox.currentIndex() > -1:
            if self.check_connection(self.diyanet_url):
                self.cities = GetCities(self.ulkeler_comboBox.currentText()).start()
            if not self.cities:
                self.cities = self.settings.value("Diyanet/sehirler")
            if self.cities and len(self.cities.keys()) > 0:
                self.populate_cities()

    def populate_cities(self):
        self.sehirler_comboBox.blockSignals(True)
        for city in sorted(self.cities):
            self.sehirler_comboBox.addItem(city)
        self.sehirler_comboBox.blockSignals(False)
        self.on_city_changed()

    def on_city_changed(self):
        self.ilceler_comboBox.clear()
        self.ilceler_comboBox.setEnabled(True)
        self.fetch_districts()

    def fetch_districts(self):
        self.districts = None
        if self.sehirler_comboBox.currentIndex() > -1 and self.cities:
            if self.check_connection(self.diyanet_url):
                fetcher = GetDistricts(
                    self.cities,
                    self.ulkeler_comboBox.currentText(),
                    self.sehirler_comboBox.currentText(),
                )
                self.districts, self.links = fetcher.start()
            if not self.districts:
                self.districts = self.settings.value("Diyanet/ilceler")
                self.links = self.settings.value("Diyanet/linkler")
            if self.districts and len(self.districts.keys()) > 0:
                self.populate_districts()

    def populate_districts(self):
        for district in sorted(self.districts):
            self.ilceler_comboBox.addItem(district)

    def update_region_labels(self, selected_country):
        if selected_country in ("ABD", "KANADA", "ALMANYA", "AVUSTRALYA"):
            self.bolgesel_ayarlar_sehir_label.setText("Eyalet :")
            self.bolgesel_ayarlar_ilce_label.setText("Şehir :")
        elif selected_country == "TÜRKİYE":
            self.bolgesel_ayarlar_sehir_label.setText("Şehir :")
            self.bolgesel_ayarlar_ilce_label.setText("İlçe :")
        else:
            self.bolgesel_ayarlar_sehir_label.setText("Bölge :")
            self.bolgesel_ayarlar_ilce_label.setText("Şehir :")

    def show_monthly_times_dialog(self):
        if QtCore.QFile.exists(self.database_file) and QtCore.QFile(self.database_file).size() > 0:
            MonthlyPrayerTimes(self.database_file)

            if PrayerTimes.date_error:
                self.label_timer.stop()
                self.statusbar.clearMessage()
                QtWidgets.QMessageBox.warning(
                    self,
                    "Tarih Hatası",
                    'Sisteminizin tarihi yanlış. Tarihi düzelttikten sonra veya "Vakitleri yıllık olarak al." '
                    "seçeneğinin işaretini kaldırdıktan sonra Ayarlar sekmesindeki Kaydet butonuna tıklayın "
                    "veya programı tekrar çalıştırın.",
                    "Tamam",
                )

            if MonthlyPrayerTimes.databaseExists is False:
                self.save_diyanet_monthly_times()
                MonthlyPrayerTimes(self.database_file)
        else:
            self.save_diyanet_monthly_times()
            MonthlyPrayerTimes(self.database_file)

    def show_religious_days_dialog(self):
        ensure_religious_days_table(self.database_file)
        dialog = ReligiousDaysDialog(self.database_file, self)
        dialog.exec_()

    def check_connection(self, url, force=False):
        client = NetworkClient(url, force=force)
        client.start()
        client.join(3)
        return bool(client.hasConnection)

    def save_diyanet_monthly_times(self):
        if self.check_connection(self.diyanet_url, force=True):
            QtWidgets.QApplication.setOverrideCursor(QtCore.Qt.BusyCursor)
            self.statusbar.showMessage("Vakitler güncelleniyor...")
            self.update_location_info()

            worker = PrayerTimes(self, self.selected_location)
            region_type = "İlçe" if self.ulkeler_comboBox.currentText() == "TÜRKİYE" else "Şehir"
            worker.save_monthly_times(region_type)

            self.statusbar.clearMessage()
            QtWidgets.QApplication.setOverrideCursor(QtCore.Qt.ArrowCursor)
            self.fetch_prayer_times()
        else:
            self.statusbar.clearMessage()
            QtWidgets.QMessageBox.warning(
                self,
                "Bağlantı Hatası",
                "Diyanetin sitesine bağlantı kurulamadığından dolayı \nnamaz vakitleri veritabanı güncellenemedi.",
                "Tamam",
            )

    def open_url(self, url):
        QtGui.QDesktopServices.openUrl(QtCore.QUrl(url))

    def open_license(self):
        self.license_file = get_license_file(self.app_dir)
        if os.path.exists(self.license_file):
            QtGui.QDesktopServices.openUrl(QtCore.QUrl.fromLocalFile(self.license_file))
        else:
            self.open_url(os.path.basename(self.license_file))

    def on_language_changed(self, index):
        selected_code = self.language_combo.itemData(index)
        if selected_code and selected_code != self.language:
            self.language = selected_code
            set_language(self.language)
            self.settings.setValue("Ayarlar/dil", self.language)
            self.license_file = get_license_file(self.app_dir)
            self.retranslate_ui_dynamic()

    def retranslate_ui_dynamic(self):
        self.setWindowTitle("PyVakitci")
        for idx, tip_key in enumerate(["tab_saat", "tab_hava", "tab_ayarlar", "tab_ses", "tab_linkler"]):
            self.tabWidget.setTabText(idx, "")
            self.tabWidget.setTabToolTip(idx, tr(tip_key))

        if hasattr(self, "btn_general_settings") and self.btn_general_settings:
            self.btn_general_settings.setText("⚙ " + tr("genel_ayarlar"))
        if hasattr(self, "btn_regional_settings") and self.btn_regional_settings:
            self.btn_regional_settings.setText("📍 " + tr("bolgesel_ayarlar"))

        self.otomatik_calistir_checkBox.setText(tr("oto_calistir"))
        if hasattr(self, "ikon_goster_checkBox"):
            self.ikon_goster_checkBox.setText(tr("sistem_tepsisi_ikon"))
        self.sistem_tepsisinde_baslat_checkBox.setText(tr("sistem_tepsisi"))
        self.otomatik_guncellestir_checkBox.setText(tr("oto_guncelle"))
        self.her_zaman_ustte_checkBox.setText(tr("her_zaman_ustte"))
        self.besmele_ile_basla_checkBox.setText(tr("besmele_ile_basla"))
        self.medya_duraklat_checkBox.setText(tr("medya_duraklat"))
        self.medya_duraklat_checkBox.setToolTip(tr("medya_duraklat"))

        for attr, key in [
            ("menuDosya", "menu_dosya"),
            ("menuGorunum", "menu_gorunum"),
            ("menu_theme", "menu_renk_temasi"),
            ("menu_window_style", "menu_pencere_stili"),
            ("menuYardim", "menu_yardim"),
        ]:
            menu = getattr(self, attr, None)
            if menu:
                menu.setTitle(tr(key))

        for attr, key in [
            ("action_prayer_clock", "mod_saat"),
            ("action_sky_view", "mod_gokyuzu"),
            ("action_modern_cards", "mod_kartlar"),
            ("action_classic_view", "mod_klasik"),
            ("actionFusion", "stil_fusion"),
            ("actionWindowsVista", "stil_vista"),
            ("actionWindowsXP", "stil_windows"),
            ("actionCikis", "cikis"),
            ("actionLisans", "lisans"),
            ("actionHakkinda", "hakkinda"),
            ("actionQtHakkinda", "menu_qt_hakkinda"),
            ("actionVakitleriGoster", "vakitleri_goster"),
        ]:
            action = getattr(self, attr, None)
            if action:
                action.setText(tr(key))

        for theme_key, act in getattr(self, "theme_actions", {}).items():
            act.setText(tr(f"tema_{theme_key}"))

        if hasattr(self, "linkler_groupBox"):
            self.linkler_groupBox.setTitle(tr("yararli_siteler"))

        self.bolgesel_ayarlar_ulke_label.setText(tr("ulke"))
        self.bolgesel_ayarlar_sehir_label.setText(tr("sehir"))
        self.bolgesel_ayarlar_ilce_label.setText(tr("ilce"))
        if hasattr(self, "language_label"):
            self.language_label.setText(tr("dil"))

        for attr, key in [
            ("erken_uyari_checkBox", "erken_uyari_metin"),
            ("erken_uyari_sela_checkBox", "erken_sela_metin"),
            ("hicri_gun_ekle_checkBox", "hicri_gun_metin"),
            ("vakitleri_goster_pushButton", "vakitleri_aylik_goster"),
            ("dini_gunler_pushButton", "dini_gunler"),
            ("vakitleri_guncelle_pushButton", "vakitleri_guncelle"),
            ("ayarlar_varsayilan_pushButton", "btn_varsayilan"),
            ("ayarlar_kaydet_pushButton", "btn_kaydet"),
            ("bolgesel_ayarlar_varsayilan_pushButton", "btn_varsayilan"),
            ("bolgesel_ayarlar_kaydet_pushButton", "btn_kaydet"),
            ("ses_seviyesi_label", "ses_seviyesi"),
            ("ses_varsayilan_pushButton", "btn_varsayilan"),
            ("ses_kaydet_pushButton", "btn_kaydet"),
        ]:
            widget = getattr(self, attr, None)
            if widget:
                widget.setText(tr(key))

        for sk in ("sabah", "ogle", "ikindi", "aksam", "yatsi", "dua", "sela", "uyari"):
            lbl = getattr(self, f"{sk}_ses_label", None) or getattr(self, f"{sk}_label", None)
            if lbl:
                lbl.setText(tr(f"{sk}_etiket"))
            add_btn = getattr(self, f"{sk}_toolButton", None)
            if add_btn:
                add_btn.setText(tr("btn_ekle"))

        for btn in getattr(self, "sound_play_buttons", []):
            btn.setToolTip(tr("btn_durdur") if btn == self.active_preview_btn else tr("btn_oynat"))

        prayer_map = {
            "imsak": tr("imsak"),
            "gunes": tr("gunes"),
            "ogle": tr("ogle"),
            "ikindi": tr("ikindi"),
            "aksam": tr("aksam"),
            "yatsi": tr("yatsi"),
        }
        for key, widgets in getattr(self, "modern_prayer_rows", {}).items():
            if key in prayer_map:
                widgets["name"].setText(prayer_map[key])
            widgets["badge"].setText(tr("vakit_aktif"))

        self.imsak_label.setText(tr("imsak"))
        self.gunes_label.setText(tr("gunes"))
        self.ogle_label.setText(tr("ogle"))
        self.ikindi_label.setText(tr("ikindi"))
        self.aksam_label.setText(tr("aksam"))
        self.yatsi_label.setText(tr("yatsi"))

        if hasattr(self, "statusbar") and self.statusbar:
            self.statusbar.showMessage(tr("kaynak"))

        if hasattr(self, "weather_widget") and self.weather_widget:
            self.weather_widget.retranslate_ui()

        if hasattr(self, "update_clock"):
            self.update_clock()

    def show_about_dialog(self):
        from modules.About import About
        dialog = About(self)
        dialog.exec_()

    def closeEvent(self, event):
        if self.trayIcon.isVisible() and QtWidgets.QSystemTrayIcon.isSystemTrayAvailable():
            event.ignore()
            self.setVisible(False)
        else:
            sys.exit(0)

    def quit_app(self):
        self.trayIcon.hide()
        sys.exit(0)


if __name__ == "__main__":
    app = QtWidgets.QApplication(sys.argv)
    app.setApplicationName("PyVakitci")
    app.setApplicationDisplayName("PyVakitci")
