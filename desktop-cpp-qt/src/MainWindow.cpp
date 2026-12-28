#include "MainWindow.h"
#include "Themes.h"
#include "DiyanetCountries.h"
#include "HttpClient.h"
#include "Dialogs.h"
#include "MediaController.h"
#include "Localization.h"

#include <QApplication>
#include <QGuiApplication>
#include <QScreen>
#include <QTextStream>
#include <QStyleFactory>
#include <QStyle>
#include <QTabBar>
#include <QMenuBar>
#include <QMenu>
#include <QStatusBar>
#include <QFileDialog>
#include <QMessageBox>
#include <QDesktopServices>
#include <QUrl>
#include <QPainter>
#include <QPainterPath>
#include <QDir>
#include <QFile>
#include <QRegularExpression>
#include <QSignalBlocker>

MainWindow::MainWindow(QWidget* parent) : QMainWindow(parent) {
    setObjectName("MainWindow");
    setWindowTitle("PyVakitci");
    setWindowIcon(QIcon(":/resimler/cami.ico"));
    resize(351, 511);
    setMinimumSize(351, 511);
    setMaximumSize(351, 511);

    QFont mainFont("Arial");
    setFont(mainFont);
    m_windowFlags = windowFlags();

    // Application directory and audio/sounds location
    m_appDir = QCoreApplication::applicationDirPath().replace("\\", "/");
    QString macResDir = QDir::cleanPath(m_appDir + "/../Resources");
    if (QFile::exists(macResDir + "/sounds") || QFile::exists(macResDir + "/ses_dosyalari")) {
        m_appDir = macResDir;
    }
    QString soundsSub = QFile::exists(m_appDir + "/sounds") ? "/sounds" : "/ses_dosyalari";
    if (!QFile::exists(m_appDir + soundsSub)) {
        QDir upDir(m_appDir);
        for (int depth = 0; depth < 2 && upDir.cdUp(); ++depth) {
            QString base = upDir.absolutePath().replace("\\", "/");
            if (QFile::exists(base + "/sounds") || QFile::exists(base + "/ses_dosyalari")) {
                m_appDir = base;
                break;
            }
            if (QFile::exists(base + "/desktop-python-qt/sounds") || QFile::exists(base + "/desktop-python-qt/ses_dosyalari")) {
                m_appDir = base + "/desktop-python-qt";
                break;
            }
        }
    }
    soundsSub = QFile::exists(m_appDir + "/sounds") ? "/sounds/" : "/ses_dosyalari/";
    m_soundsDir = m_appDir + soundsSub;

    m_configDir = QDir::homePath().replace("\\", "/") + "/.PyVakitci-1.8";
    QDir().mkpath(m_configDir);

    m_settingsFile = m_configDir + "/ayarlar-cpp.ini";
    if (!QFile::exists(m_settingsFile) && QFile::exists(m_configDir + "/ayarlar.ini")) {
        QFile::copy(m_configDir + "/ayarlar.ini", m_settingsFile);
    }
    m_settings = new QSettings(m_settingsFile, QSettings::IniFormat, this);
    Localization::init();
    QString savedLang = m_settings->value("Ayarlar/dil", Localization::detectSystemLanguage()).toString();
    Localization::setLanguage(savedLang);

    m_dbFile = m_configDir + "/pyvakitci.db";
    QString legacyDb = m_configDir + "/diyanet.db";
    if (!QFile::exists(m_dbFile) && QFile::exists(legacyDb)) {
        QFile::rename(legacyDb, m_dbFile);
    }
    m_prayerTimes = new PrayerTimes(m_dbFile, this);

    m_player = new QMediaPlayer(this);
    m_previewPlayer = new QMediaPlayer(this);
#if QT_VERSION >= QT_VERSION_CHECK(6, 0, 0)
    m_audioOutput = new QAudioOutput(this);
    m_previewAudioOutput = new QAudioOutput(this);
    m_player->setAudioOutput(m_audioOutput);
    m_previewPlayer->setAudioOutput(m_previewAudioOutput);
#endif
    connect(m_previewPlayer, &QMediaPlayer::mediaStatusChanged, this, &MainWindow::onPreviewMediaStatusChanged);

    setupUI();
    setupMenuBar();
    setupTray();
    applyWindowStyle("Fusion", false);
    initRegionalSettings();
    centerOnScreen();
    resetDefaultSoundPaths();

    m_animTimer = new QTimer(this);
    connect(m_animTimer, &QTimer::timeout, this, &MainWindow::onAnimationTick);
    m_animTimer->start(33); // 30 FPS

    m_clockTimer = new QTimer(this);
    connect(m_clockTimer, &QTimer::timeout, this, &MainWindow::onClockTick);
    m_clockTimer->start(600);

    m_currentIsoDate = QDate::currentDate().toString(Qt::ISODate);
    loadAndApplySettings();
    retranslateUi();
    updateTrayVisibility();
    updateHijriDate();
    onClockTick();

    if (m_chkBasmala->isChecked()) {
        playAudioFile(m_soundsDir + "besmele.mp3");
    }
}

MainWindow::~MainWindow() {
}

int MainWindow::parseSettingInt(const QVariant& val, int def) {
    if (val.isNull() || !val.isValid()) return def;
    QString s = val.toString().trimmed().toLower();
    if (s == "true") return 2;
    if (s == "false") return 0;
    bool ok = false;
    int v = static_cast<int>(s.toDouble(&ok));
    return ok ? v : def;
}

void MainWindow::centerOnScreen() {
    if (QScreen* scr = QGuiApplication::primaryScreen()) {
        QRect g = scr->geometry();
        move((g.width() - geometry().width()) / 2, (g.height() - geometry().height()) / 2);
    }
}

void MainWindow::setupUI() {
    QWidget* centralWidget = new QWidget(this);
    centralWidget->setObjectName("centralwidget");
    setCentralWidget(centralWidget);

    m_tabWidget = new QTabWidget(centralWidget);
    m_tabWidget->setObjectName("tabWidget");
    m_tabWidget->setGeometry(10, 10, 330, 441);
    m_tabWidget->setMinimumSize(310, 441);
    QFont tabFont("Arial", 11);
    m_tabWidget->setFont(tabFont);
    m_tabWidget->setTabPosition(QTabWidget::South);
    m_tabWidget->setIconSize(QSize(38, 38));
    m_tabWidget->setUsesScrollButtons(false);
    m_tabWidget->tabBar()->setExpanding(false);
    connect(m_tabWidget, &QTabWidget::currentChanged, this, &MainWindow::onTabChanged);

    setupPrayerTab();
    setupWeatherTab();
    setupSettingsTab();
    setupSoundTab();
    setupLinksTab();

    QStatusBar* sb = new QStatusBar(this);
    sb->setObjectName("statusbar");
    sb->setFont(QFont("Arial", 10));
    setStatusBar(sb);
    sb->showMessage(Localization::tr("kaynak"));
}

QIcon MainWindow::createWeatherTabIcon() {
    QPixmap pix(64, 64);
    pix.fill(Qt::transparent);
    QPainter p(&pix);
    p.setRenderHint(QPainter::Antialiasing);
    p.setRenderHint(QPainter::SmoothPixmapTransform);

    QLinearGradient bgGrad(0, 0, 0, 64);
    bgGrad.setColorAt(0.0, QColor("#38bdf8"));
    bgGrad.setColorAt(1.0, QColor("#0284c7"));
    p.setPen(Qt::NoPen);
    p.setBrush(bgGrad);
    p.drawRoundedRect(QRectF(4, 4, 56, 56), 14, 14);

    QRadialGradient sunGrad(24, 24, 14);
    sunGrad.setColorAt(0.0, QColor("#fef08a"));
    sunGrad.setColorAt(0.7, QColor("#facc15"));
    sunGrad.setColorAt(1.0, QColor("#eab308"));
    p.setBrush(sunGrad);
    p.drawEllipse(QPointF(24, 24), 11, 11);

    p.setBrush(QColor("#ffffff"));
    QPainterPath cloud;
    cloud.setFillRule(Qt::WindingFill);
    cloud.addRoundedRect(QRectF(16, 31, 34, 15), 7.5, 7.5);
    cloud.addEllipse(QPointF(26, 29), 9, 9);
    cloud.addEllipse(QPointF(37, 27), 10, 10);
    p.drawPath(cloud);
    p.end();

    QIcon icon;
    icon.addPixmap(pix, QIcon::Normal, QIcon::Off);
    return icon;
}

void MainWindow::setupPrayerTab() {
    m_prayerTab = new QWidget();
    m_prayerTab->setObjectName("pyvakitci_tab");

    // 1. Classic View
    m_infoGroupBox = new QGroupBox(m_prayerTab);
    m_infoGroupBox->setGeometry(13, 12, 301, 64);
    m_infoGroupBox->setFont(QFont("Arial", 10));
    m_infoGroupBox->setTitle("");
    m_infoGroupBox->setObjectName("bilgiler_groupBox");
    m_infoGroupBox->hide();

    m_classicCountryLabel = new QLabel("...", m_infoGroupBox);
    m_classicCountryLabel->setGeometry(10, 10, 150, 16);
    m_classicCountryLabel->setFont(QFont("Arial", 8));
    m_classicCountryLabel->setObjectName("ulke_label");

    m_classicCityLabel = new QLabel("...", m_infoGroupBox);
    m_classicCityLabel->setGeometry(10, 40, 160, 16);
    m_classicCityLabel->setFont(QFont("Arial", 10));
    m_classicCityLabel->setObjectName("sehir_label");

    m_classicGregorianLabel = new QLabel("...", m_infoGroupBox);
    m_classicGregorianLabel->setGeometry(198, 10, 98, 16);
    m_classicGregorianLabel->setFont(QFont("Arial", 8));
    m_classicGregorianLabel->setAlignment(Qt::AlignRight | Qt::AlignTrailing | Qt::AlignVCenter);
    m_classicGregorianLabel->setObjectName("miladi_tarih");

    m_classicHijriLabel = new QLabel("...", m_infoGroupBox);
    m_classicHijriLabel->setGeometry(156, 25, 140, 16);
    m_classicHijriLabel->setFont(QFont("Arial", 8));
    m_classicHijriLabel->setAlignment(Qt::AlignRight | Qt::AlignTrailing | Qt::AlignVCenter);
    m_classicHijriLabel->setObjectName("hicri_tarih");

    m_classicClockLabel = new QLabel("...", m_infoGroupBox);
    m_classicClockLabel->setGeometry(204, 40, 92, 16);
    m_classicClockLabel->setFont(QFont("Arial", 8));
    m_classicClockLabel->setAlignment(Qt::AlignRight | Qt::AlignTrailing | Qt::AlignVCenter);
    m_classicClockLabel->setObjectName("saat_label");

    m_prayerTimesGroupBox = new QGroupBox(m_prayerTab);
    m_prayerTimesGroupBox->setGeometry(13, 84, 301, 301);
    m_prayerTimesGroupBox->setFont(QFont("Arial", 10));
    m_prayerTimesGroupBox->setTitle("");
    m_prayerTimesGroupBox->setObjectName("namaz_vakitleri_groupBox");
    m_prayerTimesGroupBox->hide();

    m_classicStatusLabel = new QLabel("...", m_prayerTimesGroupBox);
    m_classicStatusLabel->setGeometry(10, 15, 281, 20);
    m_classicStatusLabel->setFont(QFont("Arial", 11));
    m_classicStatusLabel->setAlignment(Qt::AlignCenter);
    m_classicStatusLabel->setObjectName("namaz_vakti_label");

    m_classicLine = new QFrame(m_prayerTimesGroupBox);
    m_classicLine->setGeometry(40, 30, 221, 16);
    m_classicLine->setFrameShape(QFrame::HLine);
    m_classicLine->setFrameShadow(QFrame::Sunken);
    m_classicLine->setObjectName("line");

    static const QStringList prayerKeys = {"imsak", "gunes", "ogle", "ikindi", "aksam", "yatsi"};
    static const QStringList prayerNames = {"İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};

    for (int i = 0; i < 6; ++i) {
        QLabel* nameLbl = new QLabel(prayerNames[i], m_prayerTimesGroupBox);
        nameLbl->setGeometry(92, 55 + i * 30, 50, 20);
        nameLbl->setFont(QFont("Arial", 11));
        nameLbl->setObjectName(prayerKeys[i] + "_label");

        QLabel* colonLbl = new QLabel(":", m_prayerTimesGroupBox);
        colonLbl->setGeometry(152, 57 + i * 30, 10, 16);
        colonLbl->setFont(QFont("Arial", 10));

        QLabel* valLbl = new QLabel("...", m_prayerTimesGroupBox);
        valLbl->setGeometry(172, 58 + i * 30, 50, 16);
        valLbl->setFont(QFont("Arial", 11));
        valLbl->setObjectName(prayerKeys[i] + "_saat_label");
        m_classicPrayerTimeLabels[prayerKeys[i]] = valLbl;
        m_classicPrayerNameLabels[prayerKeys[i]] = nameLbl;
    }

    m_classicNextPrayerLabel = new QLabel("...", m_prayerTimesGroupBox);
    m_classicNextPrayerLabel->setGeometry(95, 235, 130, 16);
    m_classicNextPrayerLabel->setFont(QFont("Arial", 9));
    m_classicNextPrayerLabel->setObjectName("sonraki_vakit_label");

    m_classicRemainingTimeLabel = new QLabel("...", m_prayerTimesGroupBox);
    m_classicRemainingTimeLabel->setGeometry(120, 255, 120, 16);
    m_classicRemainingTimeLabel->setFont(QFont("Arial", 11));
    m_classicRemainingTimeLabel->setObjectName("kalan_sure_label");

    m_classicReligiousDayLabel = new QLabel("", m_prayerTimesGroupBox);
    m_classicReligiousDayLabel->setGeometry(10, 275, 281, 20);
    m_classicReligiousDayLabel->setFont(QFont("Arial", 11));
    m_classicReligiousDayLabel->setAlignment(Qt::AlignCenter);
    m_classicReligiousDayLabel->setObjectName("dini_gun_label");

    // 2. Animated Prayer Clock Dial Widget
    m_prayerClockWidget = new PrayerClockWidget(m_prayerTab);
    m_prayerClockWidget->setGeometry(10, 8, 306, 378);
    m_prayerClockWidget->hide();

    // 3. Dynamic Sky & Crescent Widget
    m_skyWidget = new SkyWidget(m_prayerTab);
    m_skyWidget->setGeometry(10, 8, 306, 378);
    m_skyWidget->show();

    // 4. Modern Cards Panel
    m_modernPanel = new QWidget(m_prayerTab);
    m_modernPanel->setGeometry(10, 8, 306, 378);
    m_modernPanel->setObjectName("modern_panel");
    m_modernPanel->hide();

    QFrame* topCard = new QFrame(m_modernPanel);
    topCard->setGeometry(2, 2, 302, 74);
    topCard->setObjectName("modern_ust_kart");

    m_modernCountryLabel = new QLabel(topCard);
    m_modernCountryLabel->setGeometry(14, 12, 145, 16);
    m_modernCountryLabel->setObjectName("modern_ulke_label");

    m_modernCityLabel = new QLabel(topCard);
    m_modernCityLabel->setGeometry(14, 29, 155, 24);
    m_modernCityLabel->setObjectName("modern_sehir_label");

    m_modernReligiousDayLabel = new QLabel(topCard);
    m_modernReligiousDayLabel->setGeometry(14, 53, 155, 16);
    m_modernReligiousDayLabel->setObjectName("modern_dini_gun_label");

    m_modernClockLabel = new QLabel(topCard);
    m_modernClockLabel->setGeometry(140, 12, 148, 17);
    m_modernClockLabel->setAlignment(Qt::AlignRight | Qt::AlignVCenter);
    m_modernClockLabel->setObjectName("modern_saat_label");

    m_modernGregorianLabel = new QLabel(topCard);
    m_modernGregorianLabel->setGeometry(140, 33, 148, 17);
    m_modernGregorianLabel->setAlignment(Qt::AlignRight | Qt::AlignVCenter);
    m_modernGregorianLabel->setObjectName("modern_miladi_label");

    m_modernHijriLabel = new QLabel(topCard);
    m_modernHijriLabel->setGeometry(120, 51, 168, 17);
    m_modernHijriLabel->setAlignment(Qt::AlignRight | Qt::AlignVCenter);
    m_modernHijriLabel->setObjectName("modern_hicri_label");

    QFrame* counterCard = new QFrame(m_modernPanel);
    counterCard->setGeometry(2, 82, 302, 68);
    counterCard->setObjectName("modern_sayac_kart");

    m_modernPrayerStatusLabel = new QLabel(counterCard);
    m_modernPrayerStatusLabel->setGeometry(14, 12, 165, 20);
    m_modernPrayerStatusLabel->setObjectName("modern_vakit_durum_label");

    m_modernRemainingTitleLabel = new QLabel(counterCard);
    m_modernRemainingTitleLabel->setGeometry(14, 36, 165, 18);
    m_modernRemainingTitleLabel->setObjectName("modern_kalan_baslik_label");

    m_modernRemainingTimeLabel = new QLabel(counterCard);
    m_modernRemainingTimeLabel->setGeometry(168, 12, 120, 44);
    m_modernRemainingTimeLabel->setAlignment(Qt::AlignRight | Qt::AlignVCenter);
    m_modernRemainingTimeLabel->setObjectName("modern_kalan_sure_label");

    for (int i = 0; i < 6; ++i) {
        int y = 156 + i * 37;
        QFrame* row = new QFrame(m_modernPanel);
        row->setGeometry(2, y, 302, 34);
        row->setProperty("vakitSatiri", "true");
        row->setProperty("aktif", "false");

        QLabel* nameLbl = new QLabel(prayerNames[i], row);
        nameLbl->setGeometry(14, 0, 100, 34);
        nameLbl->setAlignment(Qt::AlignLeft | Qt::AlignVCenter);
        nameLbl->setProperty("vakitAd", "true");
        nameLbl->setProperty("aktif", "false");

        QLabel* badge = new QLabel("AKTİF", row);
        badge->setGeometry(122, 8, 56, 18);
        badge->setAlignment(Qt::AlignCenter);
        badge->setProperty("vakitBadge", "true");
        badge->hide();

        QLabel* timeLbl = new QLabel("--:--", row);
        timeLbl->setGeometry(195, 0, 93, 34);
        timeLbl->setAlignment(Qt::AlignRight | Qt::AlignVCenter);
        timeLbl->setProperty("vakitSaat", "true");
        timeLbl->setProperty("aktif", "false");

        m_modernRowFrames[prayerKeys[i]] = row;
        m_modernNameLabels[prayerKeys[i]] = nameLbl;
        m_modernBadgeLabels[prayerKeys[i]] = badge;
        m_modernTimeLabels[prayerKeys[i]] = timeLbl;
    }

    m_tabWidget->addTab(m_prayerTab, QIcon(":/resimler/cami.png"), "");
    m_tabWidget->setTabToolTip(0, Localization::tr("tab_saat"));
}

void MainWindow::setupWeatherTab() {
    m_weatherTab = new QWidget();
    m_weatherTab->setObjectName("bolgesel_ayarlar_tab");

    m_weatherWidget = new WeatherWidget(m_weatherTab);
    m_weatherWidget->setGeometry(10, 8, 306, 378);
    m_weatherWidget->show();
    connect(m_weatherWidget, &WeatherWidget::autoSyncToggled, this, [this](bool enabled) {
        if (m_settings) {
            m_settings->setValue("Ayarlar/weather_auto_sync", enabled);
            m_settings->sync();
        }
    });

    m_tabWidget->addTab(m_weatherTab, createWeatherTabIcon(), "");
    m_tabWidget->setTabToolTip(1, Localization::tr("tab_hava"));
}

void MainWindow::setupSettingsTab() {
    m_settingsTab = new QWidget();
    m_settingsTab->setObjectName("ayarlar_tab");

    QButtonGroup* subTabGroup = new QButtonGroup(m_settingsTab);
    subTabGroup->setExclusive(true);

    m_btnGeneralSettings = new QPushButton("⚙️ Genel Ayarlar", m_settingsTab);
    m_btnGeneralSettings->setGeometry(13, 6, 148, 27);
    m_btnGeneralSettings->setCheckable(true);
    m_btnGeneralSettings->setChecked(true);
    m_btnGeneralSettings->setCursor(Qt::PointingHandCursor);
    m_btnGeneralSettings->setProperty("ayarAltSekme", "true");

    m_btnRegionalSettings = new QPushButton("🌍 Bölgesel Ayarlar", m_settingsTab);
    m_btnRegionalSettings->setGeometry(166, 6, 148, 27);
    m_btnRegionalSettings->setCheckable(true);
    m_btnRegionalSettings->setCursor(Qt::PointingHandCursor);
    m_btnRegionalSettings->setProperty("ayarAltSekme", "true");

    subTabGroup->addButton(m_btnGeneralSettings, 0);
    subTabGroup->addButton(m_btnRegionalSettings, 1);
    connect(m_btnGeneralSettings, &QPushButton::clicked, this, [this]() { onSettingsSubTabChanged(0); });
    connect(m_btnRegionalSettings, &QPushButton::clicked, this, [this]() { onSettingsSubTabChanged(1); });

    QFont settingsFont("Arial", 11);

    // 1. General Settings GroupBox
    m_generalSettingsBox = new QGroupBox(m_settingsTab);
    m_generalSettingsBox->setObjectName("ayarlar_groupBox");
    m_generalSettingsBox->setTitle("");
    m_generalSettingsBox->setMinimumSize(280, 348);
    m_generalSettingsBox->setGeometry(13, 38, 301, 348);
    m_generalSettingsBox->setFont(settingsFont);

    m_chkAutostart = new QCheckBox("Açılışta programı otomatik çalıştır", m_generalSettingsBox);
    m_chkAutostart->setGeometry(10, 12, 285, 22);
    m_chkAutostart->setFont(settingsFont);
    m_chkAutostart->setObjectName("otomatik_calistir_checkBox");

    m_chkShowTrayIcon = new QCheckBox("Sistem tepsisinde ikon göster.", m_generalSettingsBox);
    m_chkShowTrayIcon->setGeometry(10, 36, 285, 22);
    m_chkShowTrayIcon->setFont(settingsFont);
    m_chkShowTrayIcon->setToolTip("Aktif değilse program çarpıya tıklandığında kapanır.");
    m_chkShowTrayIcon->setObjectName("ikon_goster_checkBox");
    connect(m_chkShowTrayIcon, &QCheckBox::stateChanged, this, &MainWindow::updateTrayVisibility);

    m_chkStartInTray = new QCheckBox("Programı sistem tepsisinde başlat", m_generalSettingsBox);
    m_chkStartInTray->setGeometry(10, 60, 285, 22);
    m_chkStartInTray->setFont(settingsFont);
    m_chkStartInTray->setObjectName("sistem_tepsisinde_baslat_checkBox");

    m_chkAutoUpdate = new QCheckBox("Güncellemeleri kontrol et", m_generalSettingsBox);
    m_chkAutoUpdate->setGeometry(10, 84, 285, 22);
    m_chkAutoUpdate->setFont(settingsFont);
    m_chkAutoUpdate->setObjectName("otomatik_guncellestir_checkBox");

    m_chkAlwaysOnTop = new QCheckBox("Her zaman üstte göster", m_generalSettingsBox);
    m_chkAlwaysOnTop->setGeometry(10, 108, 285, 22);
    m_chkAlwaysOnTop->setFont(settingsFont);
    m_chkAlwaysOnTop->setObjectName("her_zaman_ustte_checkBox");
    connect(m_chkAlwaysOnTop, &QCheckBox::stateChanged, this, &MainWindow::updateAlwaysOnTop);

    m_chkBasmala = new QCheckBox("Besmele ile başla", m_generalSettingsBox);
    m_chkBasmala->setGeometry(10, 132, 285, 22);
    m_chkBasmala->setFont(settingsFont);
    m_chkBasmala->setObjectName("besmele_ile_basla_checkBox");

    m_chkPauseMedia = new QCheckBox("Çalan medyayı duraklat", m_generalSettingsBox);
    m_chkPauseMedia->setGeometry(10, 156, 285, 22);
    m_chkPauseMedia->setFont(settingsFont);
    m_chkPauseMedia->setToolTip(Localization::tr("medya_duraklat"));
    m_chkPauseMedia->setObjectName("medya_duraklat_checkBox");

    m_chkEarlyWarning = new QCheckBox("Vakit girmeden önce uyar (dk) :", m_generalSettingsBox);
    m_chkEarlyWarning->setGeometry(10, 180, 225, 22);
    m_chkEarlyWarning->setFont(settingsFont);
    m_chkEarlyWarning->setObjectName("erken_uyari_checkBox");
    connect(m_chkEarlyWarning, &QCheckBox::stateChanged, this, &MainWindow::updateEarlyWarningControls);

    m_spnEarlyWarning = new QSpinBox(m_generalSettingsBox);
    m_spnEarlyWarning->setGeometry(240, 181, 42, 21);
    m_spnEarlyWarning->setRange(0, 99);
    m_spnEarlyWarning->setValue(45);
    m_spnEarlyWarning->setObjectName("erken_uyari_spinBox");

    m_chkEarlySela = new QCheckBox("Selayı vakit girmeden oku (dk) :", m_generalSettingsBox);
    m_chkEarlySela->setGeometry(10, 204, 225, 22);
    m_chkEarlySela->setFont(settingsFont);
    m_chkEarlySela->setObjectName("erken_uyari_sela_checkBox");

    m_spnEarlySela = new QSpinBox(m_generalSettingsBox);
    m_spnEarlySela->setGeometry(240, 205, 42, 21);
    m_spnEarlySela->setRange(0, 120);
    m_spnEarlySela->setValue(55);
    m_spnEarlySela->setObjectName("erken_uyari_sela_spinBox");

    m_chkHijriDayOffset = new QCheckBox("Hicri tarihe gün ilave et :", m_generalSettingsBox);
    m_chkHijriDayOffset->setGeometry(10, 228, 225, 22);
    m_chkHijriDayOffset->setFont(settingsFont);
    m_chkHijriDayOffset->setToolTip("Hicri tarihteki gecikmeyi önlemek için kullanabilirsiniz. Ayda bir hicri tarihi başka kaynaktan kontrol etmek gerekebilir.");
    m_chkHijriDayOffset->setObjectName("hicri_gun_ekle_checkBox");

    m_spnHijriDayOffset = new QSpinBox(m_generalSettingsBox);
    m_spnHijriDayOffset->setGeometry(240, 228, 42, 21);
    m_spnHijriDayOffset->setRange(-1, 1);
    m_spnHijriDayOffset->setObjectName("hicri_tarih_gun_ekle_spinBox");

    m_btnShowMonthly = new QPushButton("Yıllık Vakitler", m_generalSettingsBox);
    m_btnShowMonthly->setGeometry(15, 254, 130, 25);
    m_btnShowMonthly->setFont(settingsFont);
    m_btnShowMonthly->setObjectName("vakitleri_goster_pushButton");
    connect(m_btnShowMonthly, &QPushButton::clicked, this, &MainWindow::showMonthlyPrayerTimes);

    m_btnReligiousDays = new QPushButton("Dini Günler", m_generalSettingsBox);
    m_btnReligiousDays->setGeometry(152, 254, 130, 25);
    m_btnReligiousDays->setFont(settingsFont);
    m_btnReligiousDays->setObjectName("dini_gunler_pushButton");
    connect(m_btnReligiousDays, &QPushButton::clicked, this, &MainWindow::showReligiousDays);

    m_btnUpdateNow = new QPushButton("Yıllık vakitleri şimdi güncelle", m_generalSettingsBox);
    m_btnUpdateNow->setGeometry(15, 283, 267, 25);
    m_btnUpdateNow->setFont(settingsFont);
    m_btnUpdateNow->setObjectName("vakitleri_guncelle_pushButton");
    connect(m_btnUpdateNow, &QPushButton::clicked, this, [this]() { fetchAndSaveMonthlyTimes(true); });

    m_btnDefaults = new QPushButton("Varsayılan", m_generalSettingsBox);
    m_btnDefaults->setGeometry(15, 313, 130, 27);
    m_btnDefaults->setFont(settingsFont);
    m_btnDefaults->setToolTip("Varsayılan ayarlara dönmek isterseniz buraya tıklayın.");
    m_btnDefaults->setObjectName("ayarlar_varsayilan_pushButton");
    connect(m_btnDefaults, &QPushButton::clicked, this, &MainWindow::resetDefaultSettings);

    m_btnSave = new QPushButton("Kaydet", m_generalSettingsBox);
    m_btnSave->setGeometry(152, 313, 130, 27);
    m_btnSave->setFont(settingsFont);
    m_btnSave->setToolTip("Program kapanıp açıldığında yaptığınız değişikliklerin\nhatırlanması için buraya tıklayın.");
    m_btnSave->setObjectName("ayarlar_kaydet_pushButton");
    connect(m_btnSave, &QPushButton::clicked, this, &MainWindow::saveSettings);

    // 2. Regional Settings GroupBox
    m_regionalSettingsBox = new QGroupBox(m_settingsTab);
    m_regionalSettingsBox->setObjectName("bolgesel_ayarlar_groupBox");
    m_regionalSettingsBox->setTitle("");
    m_regionalSettingsBox->setMinimumSize(280, 348);
    m_regionalSettingsBox->setGeometry(13, 38, 301, 348);
    m_regionalSettingsBox->setFont(settingsFont);
    m_regionalSettingsBox->hide();

    m_lblRegionCountry = new QLabel("Ülke :", m_regionalSettingsBox);
    m_lblRegionCountry->setGeometry(15, 28, 65, 23);
    m_lblRegionCountry->setFont(settingsFont);
    m_lblRegionCountry->setObjectName("bolgesel_ayarlar_ulke_label");

    m_cmbCountry = new QComboBox(m_regionalSettingsBox);
    m_cmbCountry->setGeometry(80, 25, 205, 28);
    m_cmbCountry->setFont(settingsFont);
    m_cmbCountry->setObjectName("ulkeler_comboBox");

    m_lblRegionCity = new QLabel("Şehir :", m_regionalSettingsBox);
    m_lblRegionCity->setGeometry(15, 73, 65, 23);
    m_lblRegionCity->setFont(settingsFont);
    m_lblRegionCity->setObjectName("bolgesel_ayarlar_sehir_label");

    m_cmbCity = new QComboBox(m_regionalSettingsBox);
    m_cmbCity->setGeometry(80, 70, 205, 28);
    m_cmbCity->setFont(settingsFont);
    m_cmbCity->setObjectName("sehirler_comboBox");

    m_lblRegionDistrict = new QLabel("İlçe :", m_regionalSettingsBox);
    m_lblRegionDistrict->setGeometry(15, 118, 65, 23);
    m_lblRegionDistrict->setFont(settingsFont);
    m_lblRegionDistrict->setObjectName("bolgesel_ayarlar_ilce_label");

    m_cmbDistrict = new QComboBox(m_regionalSettingsBox);
    m_cmbDistrict->setGeometry(80, 115, 205, 28);
    m_cmbDistrict->setFont(settingsFont);
    m_cmbDistrict->setObjectName("ilceler_comboBox");

    m_lblRegionLanguage = new QLabel("Dil :", m_regionalSettingsBox);
    m_lblRegionLanguage->setGeometry(15, 163, 65, 23);
    m_lblRegionLanguage->setFont(settingsFont);
    m_lblRegionLanguage->setObjectName("bolgesel_ayarlar_dil_label");

    m_cmbLanguage = new QComboBox(m_regionalSettingsBox);
    m_cmbLanguage->setGeometry(80, 160, 205, 28);
    m_cmbLanguage->setFont(QFont("Arial", 9));
    m_cmbLanguage->setObjectName("dil_secimi_comboBox");
    for (const QString& langCode : Localization::supportedLanguages()) {
        m_cmbLanguage->addItem(Localization::languageDisplayName(langCode), langCode);
    }
    int langIdx = Localization::supportedLanguages().indexOf(Localization::currentLanguage());
    if (langIdx >= 0) m_cmbLanguage->setCurrentIndex(langIdx);
    connect(m_cmbLanguage, QOverload<int>::of(&QComboBox::currentIndexChanged), this, &MainWindow::onLanguageChanged);

    m_btnRegionDefaults = new QPushButton("Varsayılan", m_regionalSettingsBox);
    m_btnRegionDefaults->setGeometry(15, 313, 130, 27);
    m_btnRegionDefaults->setFont(settingsFont);
    m_btnRegionDefaults->setToolTip("Varsayılan ayarlara dönmek isterseniz buraya tıklayın.");
    m_btnRegionDefaults->setObjectName("bolgesel_ayarlar_varsayilan_pushButton");
    connect(m_btnRegionDefaults, &QPushButton::clicked, this, &MainWindow::resetDefaultSettings);

    m_btnRegionSave = new QPushButton("Kaydet", m_regionalSettingsBox);
    m_btnRegionSave->setGeometry(152, 313, 130, 27);
    m_btnRegionSave->setFont(settingsFont);
    m_btnRegionSave->setToolTip("Program kapanıp açıldığında yaptığınız değişikliklerin\nhatırlanması için buraya tıklayın.");
    m_btnRegionSave->setObjectName("bolgesel_ayarlar_kaydet_pushButton");
    connect(m_btnRegionSave, &QPushButton::clicked, this, &MainWindow::saveSettings);

    m_tabWidget->addTab(m_settingsTab, QIcon(":/resimler/ayarlar.png"), "");
    m_tabWidget->setTabToolTip(2, Localization::tr("tab_ayarlar"));
}

void MainWindow::setupSoundTab() {
    m_soundTab = new QWidget();
    m_soundTab->setObjectName("ses_dosyalari_tab");

    static const QStringList soundKeys = {"sabah", "ogle", "ikindi", "aksam", "yatsi", "dua", "sela", "uyari"};
    static const QStringList soundLabels = {"Sabah :", "Öğle :", "İkindi :", "Akşam :", "Yatsı :", "Dua :", "Sela :", "Uyarı :"};
    static const int yPositions[8] = {18, 56, 94, 132, 170, 208, 248, 288};

    QFont soundFont("Arial", 11);
    QIcon playIcon = style()->standardIcon(QStyle::SP_MediaPlay);

    for (int i = 0; i < 8; ++i) {
        int y = yPositions[i];
        QLabel* lbl = new QLabel(soundLabels[i], m_soundTab);
        lbl->setGeometry(10, y + 2, 70, 17);
        lbl->setFont(soundFont);
        lbl->setObjectName(soundKeys[i] + "_ses_label");
        m_soundLabels[soundKeys[i]] = lbl;

        QLineEdit* edit = new QLineEdit(m_soundTab);
        edit->setGeometry(65, y - 1, 135, 25);
        edit->setReadOnly(true);
        edit->setObjectName(soundKeys[i] + "_lineEdit");
        m_soundEdits[soundKeys[i]] = edit;

        QToolButton* btnBrowse = new QToolButton(m_soundTab);
        btnBrowse->setText("Ekle");
        btnBrowse->setGeometry(205, y, 40, 23);
        btnBrowse->setObjectName(soundKeys[i] + "_toolButton");
        connect(btnBrowse, &QToolButton::clicked, this, [this, edit]() {
            QString path = QFileDialog::getOpenFileName(this, "Aç", "", Localization::tr("ses_filtre"));
            if (!path.isEmpty()) edit->setText(path);
        });
        m_soundBrowseBtns[soundKeys[i]] = btnBrowse;

        QToolButton* btnPlay = new QToolButton(m_soundTab);
        btnPlay->setGeometry(248, y, 35, 23);
        btnPlay->setIcon(playIcon);
        btnPlay->setCursor(Qt::PointingHandCursor);
        btnPlay->setToolTip(Localization::tr("btn_oynat"));
        connect(btnPlay, &QToolButton::clicked, this, [this, edit, btnPlay]() {
            onToggleAudioPreview(edit, btnPlay);
        });
        m_soundPlayBtns[soundKeys[i]] = btnPlay;

        QCheckBox* chk = new QCheckBox("", m_soundTab);
        chk->setGeometry(292, y + 2, 21, 20);
        chk->setChecked(true);
        m_soundChecks[soundKeys[i]] = chk;
        if (i < 5) {
            chk->setObjectName(soundKeys[i] + "_ezani_oku_checkBox");
            connect(chk, &QCheckBox::stateChanged, this, &MainWindow::updateAdhanCheckboxStates);
        } else if (soundKeys[i] == "dua") {
            chk->setObjectName("dua_oku_checkBox");
        } else if (soundKeys[i] == "sela") {
            chk->setObjectName("sela_oku_checkBox");
        } else {
            chk->setObjectName("uyari_sesi_checkBox");
        }
    }

    m_volumeSlider = new QSlider(Qt::Horizontal, m_soundTab);
    m_volumeSlider->setGeometry(189, 320, 121, 22);
    m_volumeSlider->setRange(0, 100);
    m_volumeSlider->setValue(30);
    m_volumeSlider->setTickPosition(QSlider::TicksBelow);
    m_volumeSlider->setObjectName("horizontalSlider");
    connect(m_volumeSlider, &QSlider::valueChanged, this, [this](int val) {
        setPlayerVolume(val);
    });

    QFont btnFont("Arial", 10);
    m_btnSoundDefaults = new QPushButton("Varsayılan", m_soundTab);
    m_btnSoundDefaults->setGeometry(15, 350, 126, 28);
    m_btnSoundDefaults->setFont(btnFont);
    m_btnSoundDefaults->setToolTip("Varsayılan ayarlara dönmek isterseniz buraya tıklayın.");
    m_btnSoundDefaults->setObjectName("ses_varsayilan_pushButton");
    connect(m_btnSoundDefaults, &QPushButton::clicked, this, &MainWindow::resetDefaultSoundPaths);

    m_btnSoundSave = new QPushButton("Kaydet", m_soundTab);
    m_btnSoundSave->setGeometry(155, 350, 126, 28);
    m_btnSoundSave->setFont(btnFont);
    m_btnSoundSave->setToolTip("Program kapanıp açıldığında yaptığınız değişikliklerin\nhatırlanması için buraya tıklayın.");
    m_btnSoundSave->setObjectName("ses_kaydet_pushButton");
    connect(m_btnSoundSave, &QPushButton::clicked, this, &MainWindow::saveSettings);

    m_tabWidget->addTab(m_soundTab, QIcon(":/resimler/ses_dosyalari.png"), "");
    m_tabWidget->setTabToolTip(3, Localization::tr("tab_ses"));
}

void MainWindow::setupLinksTab() {
    m_linksTab = new QWidget();
    m_linksTab->setObjectName("linkler_tab");

    m_linksBox = new QGroupBox("Yararlı Siteler", m_linksTab);
    m_linksBox->setObjectName("linkler_groupBox");
    m_linksBox->setGeometry(13, 4, 301, 381);

    struct LinkInfo { QString objName; int y; int w; QString url; QString label; };
    QVector<LinkInfo> links = {
        {"site_01_label", 25, 270, "http://www.sorularlaislamiyet.com/", "Sorularla İslamiyet"},
        {"site_04_label", 65, 270, "http://www.kurantv.net", "Kuran.tv"},
        {"site_05_label", 105, 270, "http://kuran.diyanet.gov.tr", "Diyanet Kur'an Eğitimi"},
        {"site_06_label", 145, 270, "https://kuran.diyanet.gov.tr/mushaf", "Diyanet (Kur'an-ı Kerim ve Meâli)"},
        {"site_07_label", 185, 270, "http://tanzil.net", "Tanzil (Kur'an-ı Kerim ve Meâli)"},
        {"site_11_label", 225, 270, "https://vakithesaplama.diyanet.gov.tr/icerik.php?icerik=153", "Dini Günler ve Geceler"},
        {"site_12_label", 265, 141, "http://www.erisale.com/", "Risale-i Nur Külliyatı"}
    };

    for (const auto& info : links) {
        QLabel* lbl = new QLabel(m_linksBox);
        lbl->setObjectName(info.objName);
        lbl->setGeometry(15, info.y, info.w, 23);
        lbl->setFont(QFont("Arial", 11));
        if (info.objName == "site_11_label") {
            lbl->setOpenExternalLinks(false);
            connect(lbl, &QLabel::linkActivated, this, [](const QString&) {
                QString primaryUrl = "https://vakithesaplama.diyanet.gov.tr/icerik.php?icerik=153";
                bool ok = false;
                QByteArray body = HttpClient::get(primaryUrl, 3000, &ok);
                QString targetUrl = (ok && !body.isEmpty())
                    ? primaryUrl
                    : QString("https://vakithesaplama.diyanet.gov.tr/dinigunler.php?yil=%1").arg(QDate::currentDate().year());
                QDesktopServices::openUrl(QUrl(targetUrl));
            });
        } else {
            lbl->setOpenExternalLinks(true);
        }
        QString html = QString(
            "<!DOCTYPE HTML PUBLIC \"-//W3C//DTD HTML 4.0//EN\" \"http://www.w3.org/TR/REC-html40/strict.dtd\">\n"
            "<html><head><meta name=\"qrichtext\" content=\"1\" /><style type=\"text/css\">\n"
            "p, li { white-space: pre-wrap; }\n"
            "</style></head><body style=\" font-family:'Arial'; font-size:11pt; font-weight:400; font-style:normal;\">\n"
            "<p style=\" margin-top:0px; margin-bottom:0px; margin-left:0px; margin-right:0px; -qt-block-indent:0; text-indent:0px;\">"
            "<a href=\"%1\"><span style=\" text-decoration: underline; color:#0000ff;\">%2</span></a></p></body></html>"
        ).arg(info.url, info.label);
        lbl->setText(html);
        m_linkLabels.append(lbl);
    }

    QPushButton* btnAndroid = new QPushButton(m_linksBox);
    btnAndroid->setObjectName("pushButton_android");
    btnAndroid->setGeometry(170, 265, 21, 21);
    btnAndroid->setIcon(QIcon(":/resimler/android.png"));
    btnAndroid->setIconSize(QSize(24, 24));
    btnAndroid->setFlat(true);
    btnAndroid->setToolTip("Anroid için Risale-i Nur");
    connect(btnAndroid, &QPushButton::clicked, this, []() {
        QDesktopServices::openUrl(QUrl("https://play.google.com/store/apps/details?id=com.nesil.risalei_nur&hl=tr&gl=US"));
    });

    QPushButton* btnIos = new QPushButton(m_linksBox);
    btnIos->setObjectName("pushButton_ios");
    btnIos->setGeometry(200, 265, 21, 21);
    btnIos->setIcon(QIcon(":/resimler/ios.png"));
    btnIos->setIconSize(QSize(24, 24));
    btnIos->setFlat(true);
    btnIos->setToolTip("iPhone için Risale-i Nur");
    connect(btnIos, &QPushButton::clicked, this, []() {
        QDesktopServices::openUrl(QUrl("https://apps.apple.com/az/app/risale-i-nur-k%C3%BClliyat%C4%B1-s%C3%B6z/id814437480"));
    });

    m_tabWidget->addTab(m_linksTab, QIcon(":/resimler/linkler.png"), "");
    m_tabWidget->setTabToolTip(4, Localization::tr("tab_linkler"));
}

void MainWindow::setupMenuBar() {
    QMenuBar* mb = menuBar();
    mb->setObjectName("menubar");
    mb->setGeometry(0, 0, 351, 23);
    mb->setFont(QFont("Arial", 11));

    QFont menuFont("Arial", 10);
    QFont actFont("Arial", 11);

    // 1. File
    m_menuFile = mb->addMenu("Dosya");
    m_menuFile->setObjectName("menuDosya");
    m_menuFile->setFont(menuFont);

    m_actQuit = m_menuFile->addAction(QIcon(":/resimler/cikis.png"), "Çıkış");
    m_actQuit->setObjectName("actionCikis");
    m_actQuit->setFont(actFont);
    m_actQuit->setIconVisibleInMenu(true);
    m_actQuit->setShortcut(QKeySequence("Esc"));
    connect(m_actQuit, &QAction::triggered, this, &MainWindow::quitApplication);

    // 2. View
    m_menuView = mb->addMenu("Görünüm");
    m_menuView->setObjectName("menuGorunum");
    m_menuView->setFont(menuFont);

    m_uiModeGroup = new QActionGroup(this);
    m_uiModeGroup->setExclusive(true);

    struct UiModeOption { QString key; QString text; };
    QVector<UiModeOption> modes = {
        {"saat", "⏱️ Vakit Saati"},
        {"gokyuzu", "🌙 Cam Kartlar"},
        {"kartlar", "📋 Modern Kartlar"},
        {"klasik", "🏛️ Klasik"}
    };

    for (const auto& mode : modes) {
        QAction* act = m_menuView->addAction(mode.text);
        act->setCheckable(true);
        if (mode.key == "saat") act->setChecked(true);
        connect(act, &QAction::triggered, this, [this, k = mode.key]() { applyUiMode(k, true); });
        m_uiModeGroup->addAction(act);
        m_uiModeActions[mode.key] = act;
    }

    m_menuView->addSeparator();

    // Color Theme submenu
    m_menuTheme = m_menuView->addMenu("Renk Teması");
    m_themeGroup = new QActionGroup(this);
    m_themeGroup->setExclusive(true);

    const auto& themeMap = Themes::themes();
    for (const QString& key : Themes::themeKeys()) {
        if (!themeMap.contains(key)) continue;
        QAction* tAct = m_menuTheme->addAction(themeMap[key].name);
        tAct->setCheckable(true);
        if (key == "varsayilan") tAct->setChecked(true);
        connect(tAct, &QAction::triggered, this, [this, key]() { applyTheme(key, true); });
        m_themeGroup->addAction(tAct);
        m_themeActions[key] = tAct;
    }

    // Window Style submenu
    m_menuStyle = m_menuView->addMenu("Pencere Stili");
    m_styleGroup = new QActionGroup(this);
    m_styleGroup->setExclusive(true);

    QStringList availableStyles;
    for (const QString& k : QStyleFactory::keys()) {
        availableStyles.append(k.toLower());
    }

    struct StyleOption { QString key; QString text; };
    QVector<StyleOption> styles = {
        {"Fusion", "Fusion (Modern)"},
        {"windowsvista", "Windows Vista"},
        {"Windows", "Klasik Windows"}
    };
    for (const auto& st : styles) {
        if (st.key != "Fusion" && !availableStyles.contains(st.key.toLower())) {
            continue;
        }
        QAction* sAct = m_menuStyle->addAction(st.text);
        sAct->setCheckable(true);
        if (st.key == "Fusion") sAct->setChecked(true);
        connect(sAct, &QAction::triggered, this, [this, k = st.key]() { applyWindowStyle(k, true); });
        m_styleGroup->addAction(sAct);
        m_styleActions[st.key] = sAct;
    }

    // 3. Help
    m_menuHelp = mb->addMenu("Yardım");
    m_menuHelp->setObjectName("menuYardim");
    m_menuHelp->setFont(menuFont);

    m_actLicense = m_menuHelp->addAction("Lisans");
    m_actLicense->setObjectName("actionLisans");
    m_actLicense->setFont(actFont);
    connect(m_actLicense, &QAction::triggered, this, &MainWindow::openLicense);

    m_menuHelp->addSeparator();

    m_actAbout = m_menuHelp->addAction("Hakkında");
    m_actAbout->setObjectName("actionHakkinda");
    m_actAbout->setFont(actFont);
    connect(m_actAbout, &QAction::triggered, this, &MainWindow::showAboutDialog);

    m_actAboutQt = m_menuHelp->addAction("Qt Hakkında");
    m_actAboutQt->setObjectName("actionQtHakkinda");
    m_actAboutQt->setFont(actFont);
    connect(m_actAboutQt, &QAction::triggered, qApp, &QApplication::aboutQt);
}

void MainWindow::setupTray() {
    m_actShowPrayerTimes = new QAction(QIcon(":/resimler/cami.ico"), "Vakitleri Göster", this);
    m_actShowPrayerTimes->setFont(QFont("Arial", 11));
    m_actShowPrayerTimes->setIconVisibleInMenu(true);
    connect(m_actShowPrayerTimes, &QAction::triggered, this, &MainWindow::showTrayPrayerTimes);

    m_trayIcon = new QSystemTrayIcon(QIcon(":/resimler/cami.ico"), this);
    QMenu* trayMenu = new QMenu(this);
    trayMenu->addAction(m_actShowPrayerTimes);
    trayMenu->addAction(m_actQuit);
    m_trayIcon->setContextMenu(trayMenu);
    connect(m_trayIcon, &QSystemTrayIcon::activated, this, &MainWindow::onTrayActivated);
}

void MainWindow::initRegionalSettings() {
    m_cmbCountry->blockSignals(true);
    m_cmbCountry->clear();
    m_cmbCity->clear();
    m_cmbDistrict->clear();

    for (const QString& country : DiyanetCountries::countries().keys()) {
        m_cmbCountry->addItem(country);
    }
    m_cmbCountry->blockSignals(false);

    connect(m_cmbCountry, QOverload<int>::of(&QComboBox::currentIndexChanged), this, &MainWindow::onCountryChanged);
    connect(m_cmbCity, QOverload<int>::of(&QComboBox::currentIndexChanged), this, &MainWindow::onCityChanged);
}

void MainWindow::updateRegionLabels(const QString& selectedCountry) {
    if (selectedCountry == "ABD" || selectedCountry == "KANADA" || selectedCountry == "ALMANYA" || selectedCountry == "AVUSTRALYA") {
        m_lblRegionCity->setText("Eyalet :");
        m_lblRegionDistrict->setText("Şehir :");
    } else if (selectedCountry == "TÜRKİYE") {
        m_lblRegionCity->setText("Şehir :");
        m_lblRegionDistrict->setText("İlçe :");
    } else {
        m_lblRegionCity->setText("Bölge :");
        m_lblRegionDistrict->setText("Şehir :");
    }
}

void MainWindow::onCountryChanged() {
    QString selectedCountry = m_cmbCountry->currentText();
    updateRegionLabels(selectedCountry);

    m_cmbCity->blockSignals(true);
    m_cmbCity->clear();
    m_citiesMap = DiyanetCountries::fetchCities(selectedCountry, m_settings);
    for (const QString& city : m_citiesMap.keys()) {
        m_cmbCity->addItem(city);
    }
    m_cmbCity->blockSignals(false);

    onCityChanged();
}

void MainWindow::onCityChanged() {
    m_cmbDistrict->clear();
    m_cmbDistrict->setEnabled(true);

    QString selectedCountry = m_cmbCountry->currentText();
    QString selectedCity = m_cmbCity->currentText();
    if (m_cmbCity->currentIndex() >= 0 && !m_citiesMap.isEmpty()) {
        auto bundle = DiyanetCountries::fetchDistricts(m_citiesMap, selectedCountry, selectedCity, m_settings);
        m_districtsMap = bundle.districts;
        m_linksMap = bundle.links;
        for (const QString& district : m_districtsMap.keys()) {
            m_cmbDistrict->addItem(district);
        }
    }
}

void MainWindow::updateLocationLabels() {
    m_classicCountryLabel->setText(m_country);
    if (!m_selectedLocation.isEmpty()) {
        if (!m_city.isEmpty() && m_city != m_country && m_city != m_selectedLocation) {
            m_classicCityLabel->setText(m_selectedLocation);
            m_classicCityLabel->setToolTip(m_city + " / " + m_selectedLocation);
            m_modernCountryLabel->setText(m_country + " • " + m_city);
            m_modernCityLabel->setText(m_selectedLocation);
            m_modernCityLabel->setToolTip(m_city + " / " + m_selectedLocation);
        } else {
            m_classicCityLabel->setText(m_selectedLocation);
            m_classicCityLabel->setToolTip(m_selectedLocation);
            m_modernCountryLabel->setText(m_country);
            m_modernCityLabel->setText(m_selectedLocation);
            m_modernCityLabel->setToolTip(m_selectedLocation);
        }
    }

    if (m_weatherWidget) {
        m_weatherWidget->setLocation(m_country, m_city, m_selectedLocation, m_activeTheme);
    }
}

void MainWindow::syncSelectedLocation() {
    m_country = m_cmbCountry->currentText();
    m_city = m_cmbCity->currentText();
    m_district = m_cmbDistrict->currentText();
    m_selectedLocation = !m_district.isEmpty() ? m_district : m_city;
    updateLocationLabels();
}

void MainWindow::loadPrayerTimes() {
    syncSelectedLocation();

    if (!m_country.isEmpty() && !m_city.isEmpty()) {
        bool loaded = m_prayerTimes->loadDailyTimes(m_selectedLocation);

        if (!loaded || m_prayerTimes->hijriDate.trimmed().isEmpty()) {
            bool updated = fetchAndSaveMonthlyTimes(false);
            if (!updated && !loaded) {
                // Offline fallback: load today's times from local DB even if location name differs
                if (m_prayerTimes->loadDailyTimes(QString(), QDate::currentDate(), false)) {
                    if (!m_prayerTimes->savedCity.isEmpty()) {
                        m_selectedLocation = m_prayerTimes->savedCity;
                        m_district = m_prayerTimes->savedCity;
                        updateLocationLabels();
                    }
                    statusBar()->showMessage(Localization::tr("kaynak"));
                } else {
                    statusBar()->clearMessage();
                    QMessageBox::warning(this, "Bağlantı Hatası",
                                         "Diyanetin sitesine bağlantı kurulamadığından dolayı \n"
                                         "namaz vakitleri veritabanı güncellenemedi.",
                                         "Tamam");
                }
            }
        }

        if (!m_labelTimer) {
            m_labelTimer = new QTimer(this);
            connect(m_labelTimer, &QTimer::timeout, this, &MainWindow::onUpdatePrayerLabels);
        }
        if (!m_labelTimer->isActive()) {
            m_labelTimer->start(500);
        }
        updateHijriDate();
        onUpdatePrayerLabels();
    }
}

bool MainWindow::fetchAndSaveMonthlyTimes(bool showError) {
    QApplication::setOverrideCursor(Qt::BusyCursor);
    statusBar()->showMessage("Vakitler güncelleniyor...");
    syncSelectedLocation();

    QString link = m_linksMap.value(m_selectedLocation);
    bool success = m_prayerTimes->fetchAndSaveMonthlyTimes(m_selectedLocation, link);

    QApplication::restoreOverrideCursor();
    if (success) {
        statusBar()->showMessage(Localization::tr("kaynak"));
        updateHijriDate();
        onUpdatePrayerLabels();
    } else {
        statusBar()->clearMessage();
        if (showError) {
            QMessageBox::warning(this, "Bağlantı Hatası",
                                 "Diyanetin sitesine bağlantı kurulamadığından dolayı \n"
                                 "namaz vakitleri veritabanı güncellenemedi.",
                                 "Tamam");
        }
    }
    return success;
}

void MainWindow::showMonthlyPrayerTimes() {
    if (!QFile::exists(m_dbFile) || QFile(m_dbFile).size() == 0) {
        fetchAndSaveMonthlyTimes(true);
    }
    MonthlyPrayerTimesDialog dlg(m_dbFile, this);
    if (!dlg.hasDatabase || dlg.rowCount <= 7) {
        if (fetchAndSaveMonthlyTimes(!dlg.hasDatabase)) {
            MonthlyPrayerTimesDialog dlg2(m_dbFile, this);
            if (dlg2.hasDatabase) {
                dlg2.exec();
                return;
            }
        }
    }
    if (dlg.hasDatabase) {
        dlg.exec();
    }
}

void MainWindow::showReligiousDays() {
    if (m_prayerTimes) {
        m_prayerTimes->initDatabase();
    }
    ReligiousDaysDialog dlg(m_dbFile, this);
    dlg.exec();
}

void MainWindow::loadAndApplySettings() {
    m_windowStyle = m_settings->value("Ayarlar/gorunum", "Fusion").toString();
    if (m_windowStyle.isEmpty()) m_windowStyle = "Fusion";
    applyWindowStyle(m_windowStyle, false);

    QString savedTheme = m_settings->value("Ayarlar/tema", "varsayilan").toString();
    if (!Themes::themes().contains(savedTheme)) savedTheme = "varsayilan";
    applyTheme(savedTheme, false);

    QString savedMode = m_settings->value("Ayarlar/arayuz_modu", "saat").toString();
    if (savedMode == "modern") savedMode = "kartlar";
    if (savedMode != "saat" && savedMode != "gokyuzu" && savedMode != "kartlar" && savedMode != "klasik") {
        savedMode = "saat";
    }
    applyUiMode(savedMode, false);

    int countryIdx = parseSettingInt(m_settings->value("Ayarlar/ulke"), 190);
    int cityIdx = parseSettingInt(m_settings->value("Ayarlar/sehir"), 77);
    int districtIdx = parseSettingInt(m_settings->value("Ayarlar/ilce"), 17);
    QString savedCountryName = m_settings->value("Ayarlar/ulke_adi").toString().trimmed();
    QString savedCityName = m_settings->value("Ayarlar/sehir_adi").toString().trimmed();
    QString savedDistrictName = m_settings->value("Ayarlar/ilce_adi").toString().trimmed();

    if (countryIdx == 186 && cityIdx < 0) {
        int trIdx = m_cmbCountry->findText("TÜRKİYE");
        if (trIdx >= 0) countryIdx = trIdx;
    }

    {
        QSignalBlocker blockCountry(m_cmbCountry);
        QSignalBlocker blockCity(m_cmbCity);
        QSignalBlocker blockDistrict(m_cmbDistrict);

        if (!savedCountryName.isEmpty()) {
            int idx = m_cmbCountry->findText(savedCountryName);
            if (idx >= 0) countryIdx = idx;
        }
        if (countryIdx >= 0 && countryIdx < m_cmbCountry->count()) {
            m_cmbCountry->setCurrentIndex(countryIdx);
        }

        QString selectedCountry = m_cmbCountry->currentText();
        updateRegionLabels(selectedCountry);

        m_cmbCity->clear();
        m_citiesMap = DiyanetCountries::fetchCities(selectedCountry, m_settings, true);
        for (const QString& city : m_citiesMap.keys()) {
            m_cmbCity->addItem(city);
        }

        if (m_cmbCity->count() > 0) {
            if (!savedCityName.isEmpty()) {
                int idx = m_cmbCity->findText(savedCityName);
                if (idx >= 0) cityIdx = idx;
            }
            if (cityIdx < 0 || cityIdx >= m_cmbCity->count()) {
                int istIdx = m_cmbCity->findText("İSTANBUL");
                cityIdx = (istIdx >= 0) ? istIdx : 0;
            }
            m_cmbCity->setCurrentIndex(cityIdx);
        }

        m_cmbDistrict->clear();
        m_cmbDistrict->setEnabled(true);
        QString selectedCity = m_cmbCity->currentText();
        if (m_cmbCity->currentIndex() >= 0 && !m_citiesMap.isEmpty()) {
            auto bundle = DiyanetCountries::fetchDistricts(m_citiesMap, selectedCountry, selectedCity, m_settings, true);
            m_districtsMap = bundle.districts;
            m_linksMap = bundle.links;
            for (const QString& district : m_districtsMap.keys()) {
                m_cmbDistrict->addItem(district);
            }
        }

        if (m_cmbDistrict->count() > 0) {
            if (!savedDistrictName.isEmpty()) {
                int idx = m_cmbDistrict->findText(savedDistrictName);
                if (idx >= 0) districtIdx = idx;
            }
            if (districtIdx < 0 || districtIdx >= m_cmbDistrict->count()) {
                int istIdx = m_cmbDistrict->findText("İSTANBUL");
                districtIdx = (istIdx >= 0) ? istIdx : 0;
            }
            m_cmbDistrict->setCurrentIndex(districtIdx);
        }
    }

    m_chkAutostart->setChecked(parseSettingInt(m_settings->value("Ayarlar/otomatik_calistir"), 2) == 2);
    applyAutostart();
    m_chkShowTrayIcon->setChecked(parseSettingInt(m_settings->value("Ayarlar/ikon_goster"), 2) == 2);
    m_chkStartInTray->setChecked(parseSettingInt(m_settings->value("Ayarlar/sistem_tepsisinde_baslat"), 0) == 2);
    m_chkAutoUpdate->setChecked(parseSettingInt(m_settings->value("Ayarlar/otomatik_guncelle"), 2) == 2);
    m_chkAlwaysOnTop->setChecked(parseSettingInt(m_settings->value("Ayarlar/her_zaman_ustte"), 0) == 2);
    m_chkBasmala->setChecked(parseSettingInt(m_settings->value("Ayarlar/besmele_ile_basla"), 0) == 2);
    m_chkPauseMedia->setChecked(parseSettingInt(m_settings->value("Ayarlar/medya_duraklat"), 0) == 2);

    m_soundChecks["sabah"]->setChecked(parseSettingInt(m_settings->value("Ayarlar/sabah_ezani_oku"), 2) == 2);
    m_soundChecks["ogle"]->setChecked(parseSettingInt(m_settings->value("Ayarlar/ogle_ezani_oku"), 2) == 2);
    m_soundChecks["ikindi"]->setChecked(parseSettingInt(m_settings->value("Ayarlar/ikindi_ezani_oku"), 2) == 2);
    m_soundChecks["aksam"]->setChecked(parseSettingInt(m_settings->value("Ayarlar/aksam_ezani_oku"), 2) == 2);
    m_soundChecks["yatsi"]->setChecked(parseSettingInt(m_settings->value("Ayarlar/yatsi_ezani_oku"), 2) == 2);
    m_soundChecks["sela"]->setChecked(parseSettingInt(m_settings->value("Ayarlar/sela_oku"), 2) == 2);
    m_soundChecks["dua"]->setChecked(parseSettingInt(m_settings->value("Ayarlar/dua_oku"), 2) == 2);

    int earlyWarning = parseSettingInt(m_settings->value("Ayarlar/erken_uyari"), 2);
    m_chkEarlyWarning->setChecked(earlyWarning == 2);
    m_spnEarlyWarning->setValue(parseSettingInt(m_settings->value("Ayarlar/erken_uyari_suresi"), 45));

    m_chkEarlySela->setChecked(parseSettingInt(m_settings->value("Ayarlar/erken_uyari_sela"), 2) == 2);
    m_spnEarlySela->setValue(parseSettingInt(m_settings->value("Ayarlar/erken_uyari_suresi_sela"), 55));

    int playWarningSound = parseSettingInt(m_settings->value("Ayarlar/uyari_sesi_cal"), 2);
    m_soundChecks["uyari"]->setChecked(playWarningSound == 2);
    updateEarlyWarningControls();
    updateAdhanCheckboxStates();

    m_chkHijriDayOffset->setChecked(parseSettingInt(m_settings->value("Ayarlar/hicri_gun_ilave"), 2) == 2);
    m_spnHijriDayOffset->setValue(parseSettingInt(m_settings->value("Ayarlar/ilave_gun_sayisi"), 0));

    int volumeSetting = parseSettingInt(m_settings->value("Ses_Ayarlari/ses_ayari"), 30);
    m_volumeSlider->setValue(volumeSetting);

    static const QStringList soundKeys = {"sabah", "ogle", "ikindi", "aksam", "yatsi", "dua", "uyari", "sela"};
    for (const QString& key : soundKeys) {
        QString val = m_settings->value("Ses_Ayarlari/" + key).toString();
        if (!val.isEmpty()) m_soundEdits[key]->setText(val);
    }

    if (m_weatherWidget) {
        m_weatherWidget->setAutoSync(m_settings->value("Ayarlar/weather_auto_sync", false).toBool(), false);
    }

    loadPrayerTimes();
}

void MainWindow::resetDefaultSoundPaths() {
    m_soundEdits["sabah"]->setText(m_soundsDir + "sabah_saba.mp3");
    m_soundEdits["ogle"]->setText(m_soundsDir + "ogle_rast.mp3");
    m_soundEdits["ikindi"]->setText(m_soundsDir + "ikindi_hicaz.mp3");
    m_soundEdits["aksam"]->setText(m_soundsDir + "aksam_segah.mp3");
    m_soundEdits["yatsi"]->setText(m_soundsDir + "yatsi_ussak.mp3");
    m_soundEdits["dua"]->setText(m_soundsDir + "ezan_duasi.mp3");
    m_soundEdits["uyari"]->setText(m_soundsDir + "uyari.mp3");
    m_soundEdits["sela"]->setText(m_soundsDir + "sela.mp3");
}

void MainWindow::resetDefaultSettings() {
    statusBar()->clearMessage();
    if (QFile::exists(m_settingsFile)) QFile::remove(m_settingsFile);
    if (QFile::exists(m_dbFile)) QFile::remove(m_dbFile);

    QString defaultIni = QFile::exists(m_appDir + "/default_settings.ini")
        ? (m_appDir + "/default_settings.ini")
        : (m_appDir + "/ontanimli_ayarlar.ini");
    if (QFile::exists(defaultIni)) {
        QFile::copy(defaultIni, m_settingsFile);
    }
    m_settings->sync();
    resetDefaultSoundPaths();
    m_currentIsoDate = QDate::currentDate().toString(Qt::ISODate);
    loadAndApplySettings();
}

void MainWindow::saveSettings() {
    QApplication::setOverrideCursor(Qt::WaitCursor);

    m_settings->setValue("Ayarlar/gorunum", m_windowStyle);
    m_settings->setValue("Ayarlar/tema", m_activeTheme);
    m_settings->setValue("Ayarlar/arayuz_modu", m_uiMode);
    m_settings->setValue("Ayarlar/ulke", m_cmbCountry->currentIndex());
    m_settings->setValue("Ayarlar/sehir", m_cmbCity->currentIndex());
    m_settings->setValue("Ayarlar/ilce", m_cmbDistrict->currentIndex());
    m_settings->setValue("Ayarlar/ulke_adi", m_cmbCountry->currentText());
    m_settings->setValue("Ayarlar/sehir_adi", m_cmbCity->currentText());
    m_settings->setValue("Ayarlar/ilce_adi", m_cmbDistrict->currentText());
    m_settings->setValue("Ayarlar/otomatik_calistir", static_cast<int>(m_chkAutostart->checkState()));
    applyAutostart();
    m_settings->setValue("Ayarlar/ikon_goster", static_cast<int>(m_chkShowTrayIcon->checkState()));
    m_settings->setValue("Ayarlar/sistem_tepsisinde_baslat", static_cast<int>(m_chkStartInTray->checkState()));
    m_settings->setValue("Ayarlar/otomatik_guncelle", static_cast<int>(m_chkAutoUpdate->checkState()));
    m_settings->setValue("Ayarlar/her_zaman_ustte", static_cast<int>(m_chkAlwaysOnTop->checkState()));
    m_settings->setValue("Ayarlar/besmele_ile_basla", static_cast<int>(m_chkBasmala->checkState()));
    m_settings->setValue("Ayarlar/medya_duraklat", static_cast<int>(m_chkPauseMedia->checkState()));
    m_settings->setValue("Ayarlar/sabah_ezani_oku", static_cast<int>(m_soundChecks["sabah"]->checkState()));
    m_settings->setValue("Ayarlar/ogle_ezani_oku", static_cast<int>(m_soundChecks["ogle"]->checkState()));
    m_settings->setValue("Ayarlar/ikindi_ezani_oku", static_cast<int>(m_soundChecks["ikindi"]->checkState()));
    m_settings->setValue("Ayarlar/aksam_ezani_oku", static_cast<int>(m_soundChecks["aksam"]->checkState()));
    m_settings->setValue("Ayarlar/yatsi_ezani_oku", static_cast<int>(m_soundChecks["yatsi"]->checkState()));
    m_settings->setValue("Ayarlar/dua_oku", static_cast<int>(m_soundChecks["dua"]->checkState()));
    m_settings->setValue("Ayarlar/sela_oku", static_cast<int>(m_soundChecks["sela"]->checkState()));
    m_settings->setValue("Ayarlar/uyari_sesi_cal", static_cast<int>(m_soundChecks["uyari"]->checkState()));
    m_settings->setValue("Ayarlar/erken_uyari", static_cast<int>(m_chkEarlyWarning->checkState()));
    m_settings->setValue("Ayarlar/erken_uyari_suresi", m_spnEarlyWarning->text());
    m_settings->setValue("Ayarlar/erken_uyari_sela", static_cast<int>(m_chkEarlySela->checkState()));
    m_settings->setValue("Ayarlar/erken_uyari_suresi_sela", m_spnEarlySela->text());
    m_settings->setValue("Ayarlar/hicri_gun_ilave", static_cast<int>(m_chkHijriDayOffset->checkState()));
    m_settings->setValue("Ayarlar/ilave_gun_sayisi", m_spnHijriDayOffset->text());
    m_settings->setValue("Ayarlar/weather_auto_sync", m_weatherWidget ? m_weatherWidget->isAutoSyncEnabled() : false);

    static const QStringList soundKeys = {"sabah", "ogle", "ikindi", "aksam", "yatsi", "dua", "uyari", "sela"};
    for (const QString& key : soundKeys) {
        m_settings->setValue("Ses_Ayarlari/" + key, m_soundEdits[key]->text());
    }
    m_settings->setValue("Ses_Ayarlari/ses_ayari", m_volumeSlider->value());
    m_settings->sync();

    updateHijriDate();
    QApplication::restoreOverrideCursor();
    loadPrayerTimes();
}

void MainWindow::applyAutostart() {
    if (!m_chkAutostart) return;
#ifdef Q_OS_WIN
    QSettings reg("HKEY_CURRENT_USER\\Software\\Microsoft\\Windows\\CurrentVersion\\Run", QSettings::NativeFormat);
    if (m_chkAutostart->isChecked()) {
        QString exePath = QDir::toNativeSeparators(QCoreApplication::applicationFilePath());
        reg.setValue("PyVakitci", "\"" + exePath + "\"");
    } else {
        reg.remove("PyVakitci");
    }
#elif defined(Q_OS_LINUX)
    QString autostartDir = QDir::homePath() + "/.config/autostart";
    QString desktopFile = autostartDir + "/pyvakitci.desktop";
    if (m_chkAutostart->isChecked()) {
        QDir().mkpath(autostartDir);
        QFile f(desktopFile);
        if (f.open(QIODevice::WriteOnly | QIODevice::Truncate | QIODevice::Text)) {
            QTextStream out(&f);
            out << "[Desktop Entry]\n"
                << "Type=Application\n"
                << "Name=PyVakitci\n"
                << "Exec=\"" << QCoreApplication::applicationFilePath() << "\"\n"
                << "Path=" << m_appDir << "\n"
                << "X-GNOME-Autostart-enabled=true\n";
        }
    } else if (QFile::exists(desktopFile)) {
        QFile::remove(desktopFile);
    }
#endif
}

void MainWindow::updateTrayVisibility() {
    if (m_chkShowTrayIcon->isChecked() && QSystemTrayIcon::isSystemTrayAvailable()) {
        m_trayIcon->show();
        m_chkStartInTray->setEnabled(true);
        if (m_chkStartInTray->isChecked()) {
            hide();
        } else {
            show();
        }
    } else {
        m_chkStartInTray->setEnabled(false);
        m_chkStartInTray->setChecked(false);
        m_trayIcon->hide();
        show();
    }
}

void MainWindow::updateAlwaysOnTop() {
    bool wasVisible = isVisible();
    Qt::WindowStates state = windowState();
    if (m_chkAlwaysOnTop->isChecked()) {
        setWindowFlags(m_windowFlags | Qt::WindowStaysOnTopHint);
    } else {
        setWindowFlags(m_windowFlags & ~Qt::WindowStaysOnTopHint);
    }
    if (wasVisible) {
        show();
        setWindowState(state);
    }
}

void MainWindow::updateAdhanCheckboxStates() {
    bool anyChecked = m_soundChecks["sabah"]->isChecked() ||
                      m_soundChecks["ogle"]->isChecked() ||
                      m_soundChecks["ikindi"]->isChecked() ||
                      m_soundChecks["aksam"]->isChecked() ||
                      m_soundChecks["yatsi"]->isChecked();
    if (anyChecked) {
        m_soundChecks["dua"]->setEnabled(true);
    } else {
        m_soundChecks["dua"]->setEnabled(false);
        m_soundChecks["dua"]->setChecked(false);
    }
}

void MainWindow::updateEarlyWarningControls() {
    m_spnEarlyWarning->setEnabled(m_chkEarlyWarning->isChecked());
    m_soundChecks["uyari"]->setEnabled(true);
}

void MainWindow::onTrayActivated(QSystemTrayIcon::ActivationReason reason) {
    if (reason == QSystemTrayIcon::Trigger || reason == QSystemTrayIcon::DoubleClick) {
        if (isVisible() && !isMinimized()) {
            hide();
        } else {
            m_tabWidget->setCurrentIndex(0);
            showNormal();
            activateWindow();
        }
    }
}

void MainWindow::onTabChanged(int index) {
    if (m_tabWidget->widget(index) != m_soundTab) {
        if (m_playingAudioBtn) {
            m_previewPlayer->stop();
            m_playingAudioBtn->setIcon(style()->standardIcon(QStyle::SP_MediaPlay));
            m_playingAudioBtn->setToolTip("Oynat");
            m_playingAudioBtn = nullptr;
        }
    }
}

void MainWindow::onSettingsSubTabChanged(int index) {
    if (index == 0) {
        m_btnGeneralSettings->setChecked(true);
        m_generalSettingsBox->show();
        m_regionalSettingsBox->hide();
    } else {
        m_btnRegionalSettings->setChecked(true);
        m_generalSettingsBox->hide();
        m_regionalSettingsBox->show();
    }
}

void MainWindow::onToggleAudioPreview(QLineEdit* lineEdit, QToolButton* btn) {
    if (m_playingAudioBtn == btn) {
        m_previewPlayer->stop();
        btn->setIcon(style()->standardIcon(QStyle::SP_MediaPlay));
        btn->setToolTip("Oynat");
        m_playingAudioBtn = nullptr;
        return;
    }

    if (m_playingAudioBtn) {
        m_playingAudioBtn->setIcon(style()->standardIcon(QStyle::SP_MediaPlay));
        m_playingAudioBtn->setToolTip("Oynat");
        m_previewPlayer->stop();
        m_playingAudioBtn = nullptr;
    }

    QString path = lineEdit->text().trimmed();
    if (!QFile::exists(path)) {
        QMessageBox::warning(this, "Hata", "Ses dosyası bulunamadı:\n" + path, "Tamam");
        return;
    }

    setPlayerSource(m_previewPlayer, path);
    setPlayerVolume(m_volumeSlider->value());
    m_previewPlayer->play();

    btn->setIcon(style()->standardIcon(QStyle::SP_MediaStop));
    btn->setToolTip("Durdur");
    m_playingAudioBtn = btn;
}

void MainWindow::onPreviewMediaStatusChanged(QMediaPlayer::MediaStatus status) {
    if (status == QMediaPlayer::EndOfMedia || status == QMediaPlayer::InvalidMedia) {
        if (m_playingAudioBtn) {
            m_playingAudioBtn->setIcon(style()->standardIcon(QStyle::SP_MediaPlay));
            m_playingAudioBtn->setToolTip("Oynat");
            m_playingAudioBtn = nullptr;
        }
    }
}

void MainWindow::onAnimationTick() {
    if (!isVisible() || isMinimized()) return;
    int idx = m_tabWidget->currentIndex();
    if (idx == 0) {
        if (m_uiMode == "saat") m_prayerClockWidget->stepAnimation();
        else if (m_uiMode == "gokyuzu") m_skyWidget->stepAnimation();
    } else if (idx == 1) {
        m_weatherWidget->stepAnimation();
    }
}

static int resolveTurkishHijriMonth(const QString& monthName) {
    static const QMap<QString, int> trMonths = {
        {"muharrem", 1}, {"safer", 2}, {"rebiülevvel", 3}, {"rebiülahir", 4},
        {"cemaziyelevvel", 5}, {"cemaziyelahir", 6}, {"receb", 7}, {"recep", 7},
        {"şaban", 8}, {"ramazan", 9}, {"şevval", 10}, {"zilkade", 11}, {"zilhicce", 12}
    };
    return trMonths.value(monthName.trimmed().toLower(), 0);
}

void MainWindow::updateHijriDate() {
    int dayOffset = m_chkHijriDayOffset->isChecked() ? m_spnHijriDayOffset->value() : 0;
    const QString dbHijri = m_prayerTimes ? m_prayerTimes->hijriDate.trimmed() : QString();

    if (dayOffset == 0 && !dbHijri.isEmpty()) {
        m_hijriDate = dbHijri;
        const QStringList parts = dbHijri.split(QRegularExpression("\\s+"));
        if (parts.size() >= 3) {
            bool dayOk = false;
            int dayNum = parts[0].toInt(&dayOk);
            m_hijriDay = dayOk ? QString::number(dayNum) : parts[0];
            m_hijriYear = parts.last();
            m_hijriMonth = parts.mid(1, parts.size() - 2).join(" ");
            m_hijriMonthNum = resolveTurkishHijriMonth(m_hijriMonth);
        } else {
            m_hijriDay.clear();
            m_hijriMonth.clear();
            m_hijriYear.clear();
            m_hijriMonthNum = 0;
        }
    } else {
        QDate targetDate = QDate::currentDate().addDays(dayOffset);
        double jd = m_calverter.gregorianToJd(targetDate.year(), targetDate.month(), targetDate.day());
        auto hijriTuple = m_calverter.jdToIslamic(jd);

        static const QMap<QString, QStringList> hijriMonthsMap = {
            {"tr", {"Muharrem", "Safer", "Rebiülevvel", "Rebiülahir", "Cemaziyelevvel", "Cemaziyelahir",
                    "Receb", "Şaban", "Ramazan", "Şevval", "Zilkade", "Zilhicce"}},
            {"en", {"Muharram", "Safar", "Rabi' I", "Rabi' II", "Jumada I", "Jumada II",
                    "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"}},
            {"de", {"Muharram", "Safar", "Rabi' I", "Rabi' II", "Dschumada I", "Dschumada II",
                    "Radschab", "Scha'ban", "Ramadan", "Schawwal", "Dhu l-qa'da", "Dhu l-hiddscha"}},
            {"ru", {"Мухаррам", "Сафар", "Раби аль-авваль", "Раби ас-сани", "Джумада аль-уля", "Джумада ас-сания",
                    "Раджаб", "Шабан", "Рамадан", "Шавваль", "Зу-ль-када", "Зу-ль-хиджа"}},
            {"zh", {"穆哈兰姆月", "色法尔月", "赖比尔·敖外鲁月", "赖比尔·阿色尼月", "主马达·敖外鲁月", "主马达·阿色尼月",
                    "热哲卜月", "舍尔邦月", "赖买丹月", "闪瓦鲁月", "都尔喀尔德月", "都尔黑哲月"}},
            {"ja", {"ムハッラム", "サファル", "ラビー・アル＝アウワル", "ラビー・アッ＝サーニー", "ジュマーダー・アル＝ウーラー", "ジュマーダー・アッ＝サーニー",
                    "ラジャブ", "シャアバーン", "ラマダーン", "シャウワール", "ズー・アル＝カアダ", "ズー・アル＝ヒッジャ"}},
            {"hi", {"मुहर्रम", "सफ़र", "रबीउल अव्वल", "रबीउल आखिर", "जुमादा अल-ऊला", "जुमादा अल-आखिरा",
                    "रजब", "शाबान", "रमज़ान", "शव्वाल", "ज़ुल-क़ादा", "ज़ुल-हिज्जा"}},
            {"it", {"Muharram", "Safar", "Rabi' I", "Rabi' II", "Jumada I", "Jumada II",
                    "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"}},
            {"es", {"Muharram", "Safar", "Rabi' I", "Rabi' II", "Yumada I", "Yumada II",
                    "Rayab", "Sha'ban", "Ramadán", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hiyyah"}},
            {"fr", {"Mouharram", "Safar", "Rabi' al-awwal", "Rabi' al-thani", "Joumada al-oula", "Joumada al-thania",
                    "Rajab", "Chaabane", "Ramadan", "Chawwal", "Dhou al-qi'da", "Dhou al-hijja"}},
            {"bn", {"মুহররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি", "জমাদিউল আউয়াল", "জমাদিউস সানি",
                    "রজব", "শাবান", "রমজান", "শাওয়াল", "জিলকদ", "জিলহজ"}},
            {"pt", {"Muharram", "Safar", "Rabi' I", "Rabi' II", "Jumada I", "Jumada II",
                    "Rajab", "Sha'ban", "Ramadã", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"}},
            {"nb", {"Muharram", "Safar", "Rabi' al-awwal", "Rabi' al-thani", "Jumada al-ula", "Jumada al-thani",
                    "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-qi'dah", "Dhu al-hijjah"}},
            {"sv", {"Muharram", "Safar", "Rabi' al-awwal", "Rabi' al-thani", "Jumada al-ula", "Jumada al-thani",
                    "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-qi'da", "Dhu al-hijja"}},
            {"nl", {"Muharram", "Safar", "Rabi' al-awwal", "Rabi' al-thani", "Djoemada al-oela", "Djoemada al-thani",
                    "Rajab", "Sja'ban", "Ramadan", "Sjawwal", "Dzoe al-qi'dah", "Dzoe al-hidjjah"}},
            {"az", {"Məhərrəm", "Səfər", "Rəbiüləvvəl", "Rəbiülaxır", "Cəmadiyələvvəl", "Cəmadiyəlaxır",
                    "Rəcəb", "Şəban", "Ramazan", "Şəvval", "Zilqədə", "Zilhiccə"}},
            {"id", {"Muharram", "Safar", "Rabiulawal", "Rabiulakhir", "Jumadilawal", "Jumadilakhir",
                    "Rajab", "Syaban", "Ramadan", "Syawal", "Zulkaidah", "Zulhijah"}},
            {"ko", {"무하람", "사파르", "라비 알아왈", "라비 앗사니", "주마다 알울라", "주마다 앗사니야",
                    "라잡", "샤반", "라마단", "샤왈", "줄카다", "줄히자"}}
        };
        QStringList hijriMonths = hijriMonthsMap.value(Localization::currentLanguage(), hijriMonthsMap.value("tr"));

        int hDay = std::get<2>(hijriTuple);
        int hMonthIdx = std::get<1>(hijriTuple) - 1;
        int hYear = std::get<0>(hijriTuple);
        m_hijriDay = QString::number(hDay);
        m_hijriMonth = (hMonthIdx >= 0 && hMonthIdx < 12) ? hijriMonths[hMonthIdx] : "";
        m_hijriMonthNum = (hMonthIdx >= 0 && hMonthIdx < 12) ? (hMonthIdx + 1) : 0;
        m_hijriYear = QString::number(hYear);
        m_hijriDate = QString("%1 %2 %3").arg(m_hijriDay, m_hijriMonth, m_hijriYear);
    }

    m_classicHijriLabel->setText(m_hijriDate);
    m_modernHijriLabel->setText(m_hijriDate);
    checkReligiousDays();
}

void MainWindow::checkReligiousDays() {
    int dayOffset = m_chkHijriDayOffset->isChecked() ? m_spnHijriDayOffset->value() : 0;
    QDate targetDate = QDate::currentDate().addDays(dayOffset);

    bool yearCovered = false;
    QString religiousDay;
    if (m_prayerTimes) {
        religiousDay = m_prayerTimes->religiousDayForDate(targetDate, &yearCovered);
    }

    if (!yearCovered) {
        // Fallback only for years outside the 2026-2035 Diyanet table
        static const QMap<QPair<int, int>, QString> fixedHijriDays = {
            {{3, 11}, "Mevlid Kandili"},
            {{7, 1}, "Üç Aylar'ın Başlangıcı"},
            {{7, 26}, "Miraç Kandili"},
            {{8, 14}, "Berat Kandili"},
            {{9, 1}, "Ramazan'ın Başlangıcı"},
            {{9, 26}, "Kadir Gecesi"},
            {{9, 29}, "Arefe"},
            {{10, 1}, "Ramazan Bayramı (1. gün)"},
            {{10, 2}, "Ramazan Bayramı (2. gün)"},
            {{10, 3}, "Ramazan Bayramı (3. gün)"},
            {{12, 9}, "Arefe"},
            {{12, 10}, "Kurban Bayramı (1. gün)"},
            {{12, 11}, "Kurban Bayramı (2. gün)"},
            {{12, 12}, "Kurban Bayramı (3. gün)"},
            {{12, 13}, "Kurban Bayramı (4. gün)"},
            {{1, 1}, "Hicri Yılbaşı"},
            {{1, 10}, "Aşure Günü"}
        };
        bool dOk = false, yOk = false;
        int hDay = m_hijriDay.toInt(&dOk);
        int hYear = m_hijriYear.toInt(&yOk);
        QStringList matches;
        if (dOk && yOk && m_hijriMonthNum > 0) {
            const QString fixed = fixedHijriDays.value({m_hijriMonthNum, hDay});
            if (!fixed.isEmpty()) matches.append(fixed);
            if (m_hijriMonthNum == 7 && hDay >= 1 && hDay <= 7 && targetDate.dayOfWeek() == Qt::Thursday) {
                matches.append("Regaib Kandili");
            }
        }
        religiousDay = matches.join(" / ");
    }

    if (!religiousDay.isEmpty()) {
        m_classicReligiousDayLabel->setText("<font color='#0174DF' size='3'>" + religiousDay + "</font>");
        m_modernReligiousDayLabel->setText("✦ " + religiousDay);
        if (!m_religiousDayNotified && m_trayIcon) {
            m_trayIcon->showMessage("Dini Günler ve Geceler", "\n" + m_hijriDate + " - " + religiousDay, QSystemTrayIcon::Information, 20000);
            m_religiousDayNotified = true;
        }
    } else {
        m_classicReligiousDayLabel->clear();
        m_modernReligiousDayLabel->clear();
    }
}

void MainWindow::onClockTick() {
    m_currentTimeStr = QTime::currentTime().toString("hh:mm:ss");
    m_classicClockLabel->setText(m_currentTimeStr);
    m_modernClockLabel->setText(m_currentTimeStr);

    QDate curDate = QDate::currentDate();
    QLocale loc(Localization::currentLanguage());
    m_gregorianDate = loc.toString(curDate, "d MMMM yyyy");
    m_classicGregorianLabel->setText(m_gregorianDate);
    m_modernGregorianLabel->setText(m_gregorianDate);

    updateVisualWidgets();

    QString todayIso = curDate.toString(Qt::ISODate);
    if (m_currentIsoDate != todayIso) {
        m_currentIsoDate = todayIso;
        m_religiousDayNotified = false;
        loadPrayerTimes();
        updateHijriDate();
    }
}

void MainWindow::onUpdatePrayerLabels() {
    QString currentHHMM = QTime::currentTime().toString("hh:mm");
    m_currentTimeStr = QTime::currentTime().toString("hh:mm:ss");

    if (m_prayerTimes->fajr == "--:--") return;

    statusBar()->showMessage(Localization::tr("kaynak"));

    QString fajr = m_prayerTimes->fajr, sunrise = m_prayerTimes->sunrise, dhuhr = m_prayerTimes->dhuhr,
            asr = m_prayerTimes->asr, maghrib = m_prayerTimes->maghrib, isha = m_prayerTimes->isha;

    QString dispFajr = fajr, dispSunrise = sunrise, dispDhuhr = dhuhr,
            dispAsr = asr, dispMaghrib = maghrib, dispIsha = isha;
    QString prayerStatus, nextPrayerStr, currentPrayer;

    if (currentHHMM >= "00:00" && currentHHMM < fajr) {
        dispIsha = "<font color='#FF0000'>" + isha + "</font>";
        prayerStatus = Localization::formatCurrentPrayer("yatsi");
        nextPrayerStr = Localization::formatRemainingTime("imsak");
        currentPrayer = "isha";
    } else if (currentHHMM >= fajr && currentHHMM < sunrise) {
        dispFajr = "<font color='#FF0000'>" + fajr + "</font>";
        prayerStatus = Localization::formatCurrentPrayer("imsak");
        nextPrayerStr = Localization::formatRemainingTime("gunes");
        currentPrayer = "fajr";
        checkReligiousDays();
        checkPrayerTimeAlert(Localization::tr("namaz_vakitleri_tray"), m_soundEdits["sabah"]->text(), dispFajr, "fajr");
    } else if (currentHHMM >= sunrise && currentHHMM < dhuhr) {
        dispSunrise = "<font color='#FF0000'>" + sunrise + "</font>";
        prayerStatus = Localization::formatCurrentPrayer("gunes");
        nextPrayerStr = Localization::formatRemainingTime("ogle");
        currentPrayer = "sunrise";
    } else if (currentHHMM >= dhuhr && currentHHMM < asr) {
        dispDhuhr = "<font color='#FF0000'>" + dhuhr + "</font>";
        prayerStatus = Localization::formatCurrentPrayer("ogle");
        nextPrayerStr = Localization::formatRemainingTime("ikindi");
        currentPrayer = "dhuhr";
        checkReligiousDays();
        checkPrayerTimeAlert(Localization::tr("namaz_vakitleri_tray"), m_soundEdits["ogle"]->text(), dispDhuhr, "dhuhr");
    } else if (currentHHMM >= asr && currentHHMM < maghrib) {
        dispAsr = "<font color='#FF0000'>" + asr + "</font>";
        prayerStatus = Localization::formatCurrentPrayer("ikindi");
        nextPrayerStr = Localization::formatRemainingTime("aksam");
        currentPrayer = "asr";
        checkReligiousDays();
        checkPrayerTimeAlert(Localization::tr("namaz_vakitleri_tray"), m_soundEdits["ikindi"]->text(), dispAsr, "asr");
    } else if (currentHHMM >= maghrib && currentHHMM < isha) {
        dispMaghrib = "<font color='#FF0000'>" + maghrib + "</font>";
        prayerStatus = Localization::formatCurrentPrayer("aksam");
        nextPrayerStr = Localization::formatRemainingTime("yatsi");
        currentPrayer = "maghrib";
        checkReligiousDays();
        checkPrayerTimeAlert(Localization::tr("namaz_vakitleri_tray"), m_soundEdits["aksam"]->text(), dispMaghrib, "maghrib");
    } else {
        dispIsha = "<font color='#FF0000'>" + isha + "</font>";
        prayerStatus = Localization::formatCurrentPrayer("yatsi");
        nextPrayerStr = Localization::formatRemainingTime("imsak");
        currentPrayer = "isha";
        checkReligiousDays();
        checkPrayerTimeAlert(Localization::tr("namaz_vakitleri_tray"), m_soundEdits["yatsi"]->text(), dispIsha, "isha");
    }

    m_classicPrayerTimeLabels["imsak"]->setText(dispFajr);
    m_classicPrayerTimeLabels["gunes"]->setText(dispSunrise);
    m_classicPrayerTimeLabels["ogle"]->setText(dispDhuhr);
    m_classicPrayerTimeLabels["ikindi"]->setText(dispAsr);
    m_classicPrayerTimeLabels["aksam"]->setText(dispMaghrib);
    m_classicPrayerTimeLabels["yatsi"]->setText(dispIsha);
    m_classicStatusLabel->setText(prayerStatus);
    m_currentPrayerStatus = prayerStatus;
    m_classicNextPrayerLabel->setText(nextPrayerStr);
    m_nextPrayerLabel = nextPrayerStr;

    m_modernPrayerStatusLabel->setText(prayerStatus);
    QString cleanNext = nextPrayerStr;
    cleanNext.remove(" :");
    m_modernRemainingTitleLabel->setText(cleanNext);

    static const QMap<QString, QString> prayerKeyMap = {
        {"fajr", "imsak"}, {"sunrise", "gunes"}, {"dhuhr", "ogle"},
        {"asr", "ikindi"}, {"maghrib", "aksam"}, {"isha", "yatsi"}
    };
    updateRemainingTime(currentPrayer);
    updateModernPrayerRows(prayerKeyMap.value(currentPrayer, "imsak"));
}

void MainWindow::updateRemainingTime(const QString& currentPrayer) {
    QTime now = QTime::currentTime();
    int nowHour = now.hour();
    int nowMinute = now.minute();

    QString targetStr;
    if (currentPrayer == "fajr") targetStr = m_prayerTimes->sunrise;
    else if (currentPrayer == "sunrise") targetStr = m_prayerTimes->dhuhr;
    else if (currentPrayer == "dhuhr") targetStr = m_prayerTimes->asr;
    else if (currentPrayer == "asr") targetStr = m_prayerTimes->maghrib;
    else if (currentPrayer == "maghrib") targetStr = m_prayerTimes->isha;
    else targetStr = m_prayerTimes->fajr;

    QStringList parts = targetStr.split(":");
    if (parts.size() < 2) return;
    int targetHour = parts[0].toInt();
    int targetMinute = parts[1].toInt();

    int totalMinutes = 0;
    if (currentPrayer == "isha" && !(targetHour >= nowHour && nowHour >= 0)) {
        totalMinutes = (24 * 60) - (nowHour * 60 + nowMinute) + (targetHour * 60 + targetMinute);
    } else {
        totalMinutes = (targetHour * 60 + targetMinute) - (nowHour * 60 + nowMinute);
    }

    checkEarlyWarning(totalMinutes);
    if (currentPrayer == "sunrise" && m_soundChecks["sela"]->isChecked() && m_chkEarlySela->isChecked()) {
        checkFridaySela(totalMinutes);
    }

    QTime targetTime(targetHour, targetMinute, 0);
    int secs = now.secsTo(targetTime);
    if (secs < 0) secs += 86400;
    int h = secs / 3600;
    int m = (secs % 3600) / 60;
    int s = secs % 60;

    m_remainingTime = QString("%1:%2:%3").arg(h, 2, 10, QChar('0')).arg(m, 2, 10, QChar('0')).arg(s, 2, 10, QChar('0'));
    m_classicRemainingTimeLabel->setText(m_remainingTime);
    m_modernRemainingTimeLabel->setText(m_remainingTime);
}

void MainWindow::updateModernPrayerRows(const QString& activeKey) {
    m_activePrayer = activeKey;
    updateVisualWidgets();

    auto values = m_prayerTimes->asMap();
    for (const QString& key : m_modernRowFrames.keys()) {
        m_modernTimeLabels[key]->setText(values.value(key, "--:--"));
        bool isActive = (key == activeKey);
        QString activeStr = isActive ? "true" : "false";

        QFrame* frame = m_modernRowFrames[key];
        QLabel* nameLbl = m_modernNameLabels[key];
        QLabel* timeLbl = m_modernTimeLabels[key];
        QLabel* badge = m_modernBadgeLabels[key];

        if (frame->property("aktif").toString() != activeStr) {
            frame->setProperty("aktif", activeStr);
            nameLbl->setProperty("aktif", activeStr);
            timeLbl->setProperty("aktif", activeStr);
            badge->hide();

            for (QWidget* w : {static_cast<QWidget*>(frame), static_cast<QWidget*>(nameLbl), static_cast<QWidget*>(timeLbl)}) {
                w->style()->unpolish(w);
                w->style()->polish(w);
                w->update();
            }
        }
    }
}

void MainWindow::updateVisualWidgets() {
    PrayerDisplayData data;
    data.country = m_country;
    data.city = m_city;
    data.selectedLocation = m_selectedLocation;
    data.gregorianDate = m_gregorianDate;
    data.hijriDate = m_hijriDate;
    data.religiousDay = m_classicReligiousDayLabel ? m_classicReligiousDayLabel->text() : "";
    data.currentTime = QTime::currentTime().toString("hh:mm:ss");
    data.activePrayer = m_activePrayer;
    data.nextPrayer = m_nextPrayerLabel;
    data.remainingTime = m_remainingTime;
    data.prayerTimes = m_prayerTimes->asMap();
    data.theme = m_activeTheme;

    if (m_prayerClockWidget) m_prayerClockWidget->updateData(data);
    if (m_skyWidget) m_skyWidget->updateData(data);
    if (m_weatherWidget) m_weatherWidget->setTheme(m_activeTheme);
}

void MainWindow::checkEarlyWarning(int totalMinutes) {
    if (totalMinutes == m_spnEarlyWarning->value() && m_chkEarlyWarning->isChecked() && !m_notificationShown) {
        m_trayIcon->showMessage(Localization::tr("erken_uyari"),
                                m_classicNextPrayerLabel->text() + " " + QString::number(totalMinutes) + " " + Localization::tr("dakika"),
                                QSystemTrayIcon::NoIcon, 20000);
        m_notificationShown = true;
        if (m_soundChecks["uyari"]->isChecked()) {
            playAudioFile(m_soundEdits["uyari"]->text());
        }
        if (!m_messageTimer) {
            m_messageTimer = new QTimer(this);
            m_messageTimer->setSingleShot(true);
            connect(m_messageTimer, &QTimer::timeout, this, [this]() { m_notificationShown = false; });
        }
        m_messageTimer->start(120000);
    }
}

void MainWindow::checkFridaySela(int totalMinutes) {
    QDate today = QDate::currentDate();
    if (today.dayOfWeek() == 5) {
        if (totalMinutes == m_spnEarlySela->value() && !m_notificationShown) {
            m_trayIcon->showMessage("Hâyırlı Cumalar", "\nSela okunuyor.", QSystemTrayIcon::NoIcon, 20000);
            m_notificationShown = true;
            if (m_chkPauseMedia && m_chkPauseMedia->isChecked()) {
                MediaController::pauseActiveMedia();
            }
            playAudioFile(m_soundEdits["sela"]->text());
            if (!m_messageTimer) {
                m_messageTimer = new QTimer(this);
                m_messageTimer->setSingleShot(true);
                connect(m_messageTimer, &QTimer::timeout, this, [this]() { m_notificationShown = false; });
            }
            m_messageTimer->start(120000);
        }
    }
}

void MainWindow::checkPrayerTimeAlert(const QString& title, const QString& filePath, const QString& labelTime, const QString& currentPrayer) {
    QRegularExpression re(">(.*)<");
    auto match = re.match(labelTime);
    if (!match.hasMatch()) return;
    QString prayerTimeStr = match.captured(1);

    if (prayerTimeStr == m_currentTimeStr.left(5) && !m_notificationShown) {
        m_trayIcon->showMessage(title, formatPrayerTimesMessage(), QSystemTrayIcon::NoIcon, 20000);
        m_notificationShown = true;

        static const QMap<QString, QString> soundKeyMap = {
            {"fajr", "sabah"}, {"dhuhr", "ogle"}, {"asr", "ikindi"}, {"maghrib", "aksam"}, {"isha", "yatsi"}
        };
        QString key = soundKeyMap.value(currentPrayer);
        if (!key.isEmpty() && m_soundChecks.contains(key) && m_soundChecks[key]->isChecked()) {
            playAdhan(filePath);
        }

        if (!m_messageTimer) {
            m_messageTimer = new QTimer(this);
            m_messageTimer->setSingleShot(true);
            connect(m_messageTimer, &QTimer::timeout, this, [this]() { m_notificationShown = false; });
        }
        m_messageTimer->start(120000);
    }
}

void MainWindow::setPlayerSource(QMediaPlayer* player, const QString& filePath) {
    if (!player) return;
#if QT_VERSION >= QT_VERSION_CHECK(6, 0, 0)
    player->setSource(QUrl::fromLocalFile(filePath));
#else
    player->setMedia(QUrl::fromLocalFile(filePath));
#endif
}

void MainWindow::setPlayerVolume(int volume) {
#if QT_VERSION >= QT_VERSION_CHECK(6, 0, 0)
    float vol = static_cast<float>(volume) / 100.0f;
    if (m_audioOutput) m_audioOutput->setVolume(vol);
    if (m_previewAudioOutput) m_previewAudioOutput->setVolume(vol);
#else
    if (m_player) m_player->setVolume(volume);
    if (m_previewPlayer) m_previewPlayer->setVolume(volume);
#endif
}

void MainWindow::playAudioFile(const QString& filePath) {
    if (filePath.isEmpty() || !QFile::exists(filePath)) return;
    m_player->stop();
    setPlayerSource(m_player, filePath);
    setPlayerVolume(m_volumeSlider->value());
    m_player->play();
}

void MainWindow::playAdhan(const QString& filePath) {
    if (m_chkPauseMedia && m_chkPauseMedia->isChecked()) {
        MediaController::pauseActiveMedia();
    }
    disconnect(m_player, &QMediaPlayer::mediaStatusChanged, nullptr, nullptr);
    playAudioFile(filePath);
    connect(m_player, &QMediaPlayer::mediaStatusChanged, this, [this](QMediaPlayer::MediaStatus status) {
        if (status == QMediaPlayer::EndOfMedia) {
            disconnect(m_player, &QMediaPlayer::mediaStatusChanged, nullptr, nullptr);
            if (m_soundChecks.contains("dua") && m_soundChecks["dua"]->isChecked()) {
                playAudioFile(m_soundEdits["dua"]->text());
            }
        }
    });
}

QString MainWindow::formatPrayerTimesMessage() const {
    return QString("%1: %2\t%3: %4\n%5: %6\t%7: %8\n%9: %10\t%11: %12")
        .arg(Localization::tr("imsak"), m_prayerTimes->fajr,
             Localization::tr("gunes"), m_prayerTimes->sunrise,
             Localization::tr("ogle"), m_prayerTimes->dhuhr,
             Localization::tr("ikindi"), m_prayerTimes->asr,
             Localization::tr("aksam"), m_prayerTimes->maghrib,
             Localization::tr("yatsi"), m_prayerTimes->isha);
}

void MainWindow::showTrayPrayerTimes() {
    QString place = !m_cmbDistrict->currentText().isEmpty() ? m_cmbDistrict->currentText() : m_cmbCity->currentText();
    QString status = m_currentPrayerStatus;
    status.remove("Şimdi ");
    QString title = Localization::tr("vakitler_icin_fmt").arg(place, status);
    m_trayIcon->showMessage(title, formatPrayerTimesMessage(), QSystemTrayIcon::NoIcon, 20000);
}

void MainWindow::openLicense() {
    QString licenseFile = Localization::getLicensePath(m_appDir);
    if (!QFile::exists(licenseFile)) {
        QString parentDir = QFileInfo(m_appDir).dir().absolutePath();
        QString altLicense = Localization::getLicensePath(parentDir);
        if (QFile::exists(altLicense)) {
            licenseFile = altLicense;
        }
    }
    if (QFile::exists(licenseFile)) {
        QDesktopServices::openUrl(QUrl::fromLocalFile(licenseFile));
    }
}

void MainWindow::onLanguageChanged(int index) {
    if (index < 0 || index >= Localization::supportedLanguages().size()) return;
    QString selectedLang = Localization::supportedLanguages().at(index);
    if (selectedLang != Localization::currentLanguage()) {
        Localization::setLanguage(selectedLang);
        m_settings->setValue("Ayarlar/dil", selectedLang);
        m_settings->sync();
        retranslateUi();
    }
}

void MainWindow::retranslateUi() {
    setWindowTitle("PyVakitci");

    if (m_tabWidget) {
        m_tabWidget->setTabText(0, "");
        m_tabWidget->setTabText(1, "");
        m_tabWidget->setTabText(2, "");
        m_tabWidget->setTabText(3, "");
        m_tabWidget->setTabText(4, "");

        m_tabWidget->setTabToolTip(0, Localization::tr("tab_saat"));
        m_tabWidget->setTabToolTip(1, Localization::tr("tab_hava"));
        m_tabWidget->setTabToolTip(2, Localization::tr("tab_ayarlar"));
        m_tabWidget->setTabToolTip(3, Localization::tr("tab_ses"));
        m_tabWidget->setTabToolTip(4, Localization::tr("tab_linkler"));
    }

    // Menus
    if (m_menuFile) m_menuFile->setTitle(Localization::tr("menu_dosya"));
    if (m_menuView) m_menuView->setTitle(Localization::tr("menu_gorunum"));
    if (m_menuTheme) m_menuTheme->setTitle(Localization::tr("menu_renk_temasi"));
    if (m_menuStyle) m_menuStyle->setTitle(Localization::tr("menu_pencere_stili"));
    if (m_menuHelp) m_menuHelp->setTitle(Localization::tr("menu_yardim"));

    // Menu Actions
    if (m_actQuit) m_actQuit->setText(Localization::tr("cikis"));
    if (m_actLicense) m_actLicense->setText(Localization::tr("lisans"));
    if (m_actAbout) m_actAbout->setText(Localization::tr("hakkinda"));
    if (m_actAboutQt) m_actAboutQt->setText(Localization::tr("menu_qt_hakkinda"));

    // UI Mode Actions
    if (m_uiModeActions.contains("saat") && m_uiModeActions["saat"]) m_uiModeActions["saat"]->setText(Localization::tr("mod_saat"));
    if (m_uiModeActions.contains("gokyuzu") && m_uiModeActions["gokyuzu"]) m_uiModeActions["gokyuzu"]->setText(Localization::tr("mod_gokyuzu"));
    if (m_uiModeActions.contains("kartlar") && m_uiModeActions["kartlar"]) m_uiModeActions["kartlar"]->setText(Localization::tr("mod_kartlar"));
    if (m_uiModeActions.contains("klasik") && m_uiModeActions["klasik"]) m_uiModeActions["klasik"]->setText(Localization::tr("mod_klasik"));

    // Color Theme Actions
    for (auto it = m_themeActions.begin(); it != m_themeActions.end(); ++it) {
        if (it.value()) {
            it.value()->setText(Localization::tr("tema_" + it.key()));
        }
    }

    // Window Style Actions
    if (m_styleActions.contains("Fusion") && m_styleActions["Fusion"]) m_styleActions["Fusion"]->setText(Localization::tr("stil_fusion"));
    if (m_styleActions.contains("windowsvista") && m_styleActions["windowsvista"]) m_styleActions["windowsvista"]->setText(Localization::tr("stil_vista"));
    if (m_styleActions.contains("Windows") && m_styleActions["Windows"]) m_styleActions["Windows"]->setText(Localization::tr("stil_windows"));

    // System Tray
    if (m_actShowPrayerTimes) m_actShowPrayerTimes->setText(Localization::tr("vakitleri_goster"));

    // Settings Sub-tab Buttons
    if (m_btnGeneralSettings) m_btnGeneralSettings->setText("⚙ " + Localization::tr("genel_ayarlar"));
    if (m_btnRegionalSettings) m_btnRegionalSettings->setText("📍 " + Localization::tr("bolgesel_ayarlar"));

    // General Settings
    if (m_chkAutostart) m_chkAutostart->setText(Localization::tr("oto_calistir"));
    if (m_chkShowTrayIcon) m_chkShowTrayIcon->setText(Localization::tr("sistem_tepsisi_ikon"));
    if (m_chkStartInTray) m_chkStartInTray->setText(Localization::tr("sistem_tepsisi"));
    if (m_chkAutoUpdate) m_chkAutoUpdate->setText(Localization::tr("oto_guncelle"));
    if (m_chkAlwaysOnTop) m_chkAlwaysOnTop->setText(Localization::tr("her_zaman_ustte"));
    if (m_chkBasmala) m_chkBasmala->setText(Localization::tr("besmele_ile_basla"));
    if (m_chkPauseMedia) {
        m_chkPauseMedia->setText(Localization::tr("medya_duraklat"));
        m_chkPauseMedia->setToolTip(Localization::tr("medya_duraklat"));
    }

    if (m_chkEarlyWarning) m_chkEarlyWarning->setText(Localization::tr("erken_uyari_metin"));
    if (m_chkEarlySela) m_chkEarlySela->setText(Localization::tr("erken_sela_metin"));
    if (m_chkHijriDayOffset) m_chkHijriDayOffset->setText(Localization::tr("hicri_gun_metin"));

    if (m_btnShowMonthly) m_btnShowMonthly->setText(Localization::tr("vakitleri_aylik_goster"));
    if (m_btnReligiousDays) m_btnReligiousDays->setText(Localization::tr("dini_gunler"));
    if (m_btnUpdateNow) m_btnUpdateNow->setText(Localization::tr("vakitleri_guncelle"));
    if (m_btnDefaults) m_btnDefaults->setText(Localization::tr("btn_varsayilan"));
    if (m_btnSave) m_btnSave->setText(Localization::tr("btn_kaydet"));

    // Regional Settings
    if (m_lblRegionCountry) m_lblRegionCountry->setText(Localization::tr("ulke"));
    if (m_lblRegionCity) m_lblRegionCity->setText(Localization::tr("sehir"));
    if (m_lblRegionDistrict) m_lblRegionDistrict->setText(Localization::tr("ilce"));
    if (m_lblRegionLanguage) m_lblRegionLanguage->setText(Localization::tr("dil"));
    if (m_btnRegionDefaults) m_btnRegionDefaults->setText(Localization::tr("btn_varsayilan"));
    if (m_btnRegionSave) m_btnRegionSave->setText(Localization::tr("btn_kaydet"));

    // Sound Settings
    static const QStringList soundKeys = {"sabah", "ogle", "ikindi", "aksam", "yatsi", "dua", "sela", "uyari"};
    for (const QString& key : soundKeys) {
        if (m_soundLabels.contains(key) && m_soundLabels[key]) {
            m_soundLabels[key]->setText(Localization::tr(key + "_etiket"));
        }
        if (m_soundBrowseBtns.contains(key) && m_soundBrowseBtns[key]) {
            m_soundBrowseBtns[key]->setText(Localization::tr("btn_ekle"));
        }
        if (m_soundPlayBtns.contains(key) && m_soundPlayBtns[key]) {
            m_soundPlayBtns[key]->setToolTip(Localization::tr("btn_oynat"));
        }
    }
    if (m_btnSoundDefaults) m_btnSoundDefaults->setText(Localization::tr("btn_varsayilan"));
    if (m_btnSoundSave) m_btnSoundSave->setText(Localization::tr("btn_kaydet"));

    // Links Tab
    if (m_linksBox) m_linksBox->setTitle(Localization::tr("yararli_siteler"));

    // Prayer Names
    static const QStringList prayerKeys = {"imsak", "gunes", "ogle", "ikindi", "aksam", "yatsi"};
    for (const QString& key : prayerKeys) {
        if (m_modernNameLabels.contains(key) && m_modernNameLabels[key]) {
            m_modernNameLabels[key]->setText(Localization::tr(key));
        }
        if (m_modernBadgeLabels.contains(key) && m_modernBadgeLabels[key]) {
            m_modernBadgeLabels[key]->setText(Localization::tr("vakit_aktif"));
        }
        if (m_classicPrayerNameLabels.contains(key) && m_classicPrayerNameLabels[key]) {
            m_classicPrayerNameLabels[key]->setText(Localization::tr(key));
        }
    }

    // Status bar
    if (statusBar()) statusBar()->showMessage(Localization::tr("kaynak"));

    // Retranslate weather widget
    if (m_weatherWidget) {
        m_weatherWidget->retranslateUi();
    }

    updateHijriDate();
    onClockTick();
    onUpdatePrayerLabels();
}

void MainWindow::showAboutDialog() {
    AboutDialog dlg(this);
    dlg.exec();
}

void MainWindow::applyUiMode(const QString& mode, bool save) {
    QString m = mode;
    if (m == "modern") m = "kartlar";
    if (m != "saat" && m != "gokyuzu" && m != "kartlar" && m != "klasik") m = "saat";
    m_uiMode = m;

    m_infoGroupBox->hide();
    m_prayerTimesGroupBox->hide();
    m_modernPanel->hide();
    m_prayerClockWidget->hide();
    m_skyWidget->hide();

    if (m == "saat") {
        m_prayerClockWidget->show();
    } else if (m == "gokyuzu") {
        m_skyWidget->show();
    } else if (m == "kartlar") {
        m_modernPanel->show();
    } else {
        m_infoGroupBox->show();
        m_prayerTimesGroupBox->show();
    }

    if (m_uiModeActions.contains(m)) {
        m_uiModeActions[m]->setChecked(true);
    }

    updateVisualWidgets();
    if (save && m_settings) {
        m_settings->setValue("Ayarlar/arayuz_modu", m_uiMode);
    }
}

void MainWindow::applyTheme(const QString& themeKey, bool save) {
    QString key = Themes::themes().contains(themeKey) ? themeKey : "varsayilan";
    m_activeTheme = key;
    QString qss = Themes::themeQss(key);
    qApp->setStyleSheet(qss);

    if (key == "varsayilan") updateLinkColors("#0000ff");
    else updateLinkColors("#ffffff");

    if (m_themeActions.contains(key)) {
        m_themeActions[key]->setChecked(true);
    }

    if (save && m_settings) {
        m_settings->setValue("Ayarlar/tema", m_activeTheme);
    }

    updateVisualWidgets();
}

void MainWindow::applyWindowStyle(const QString& styleName, bool save) {
    QString targetStyle = styleName;
    QStyle* st = QStyleFactory::create(targetStyle);
    if (!st) {
        targetStyle = "Fusion";
        st = QStyleFactory::create(targetStyle);
    }
    m_windowStyle = targetStyle;
    if (st) {
        qApp->setStyle(st);
    }
    if (m_styleActions.contains(m_windowStyle)) {
        m_styleActions[m_windowStyle]->setChecked(true);
    }
    if (Themes::themes().contains(m_activeTheme)) {
        qApp->setStyleSheet(Themes::themeQss(m_activeTheme));
    }
    if (save && m_settings) {
        m_settings->setValue("Ayarlar/gorunum", m_windowStyle);
    }
}

void MainWindow::updateLinkColors(const QString& color) {
    for (QLabel* lbl : m_linkLabels) {
        QString txt = lbl->text();
        txt.replace(QRegularExpression("color:\\s*#[0-9a-fA-F]+"), "color:" + color);
        lbl->setText(txt);
    }
}

void MainWindow::closeEvent(QCloseEvent* event) {
    if (m_chkShowTrayIcon->isChecked() && m_trayIcon->isVisible() && QSystemTrayIcon::isSystemTrayAvailable()) {
        hide();
        event->ignore();
    } else {
        quitApplication();
    }
}

void MainWindow::keyPressEvent(QKeyEvent* event) {
    if (event->key() == Qt::Key_Escape) {
        quitApplication();
        return;
    }
    QMainWindow::keyPressEvent(event);
}

void MainWindow::quitApplication() {
    if (m_trayIcon) {
        m_trayIcon->hide();
    }
    qApp->quit();
}

void MainWindow::captureTestScreenshots(const QString& outDir) {
    QDir().mkpath(outDir);
    QTimer::singleShot(2500, this, [this, outDir]() {
        // 1. Prayer Clock (Default - Istanbul)
        m_tabWidget->setCurrentIndex(0);
        applyUiMode("saat", false);
        applyTheme("varsayilan", false);
        qApp->processEvents();
        this->grab().save(outDir + "/cpp_1_saat_varsayilan.png");

        // 2. Regional Settings Tab
        m_tabWidget->setCurrentIndex(2);
        onSettingsSubTabChanged(1);
        qApp->processEvents();
        this->grab().save(outDir + "/cpp_8_ayarlar_bolgesel.png");

        // 3. Sound Settings Tab
        m_tabWidget->setCurrentIndex(3);
        qApp->processEvents();
        this->grab().save(outDir + "/cpp_9_ses_ayarlari.png");

        // English UI tests
        onLanguageChanged(1);
        qApp->processEvents();

        // English Prayer Clock
        m_tabWidget->setCurrentIndex(0);
        applyUiMode("saat", false);
        applyTheme("varsayilan", false);
        qApp->processEvents();
        this->grab().save(outDir + "/cpp_en_saat_varsayilan.png");

        // English Classic
        applyUiMode("klasik", false);
        qApp->processEvents();
        this->grab().save(outDir + "/cpp_en_sade_varsayilan.png");

        // English Modern Dark
        applyUiMode("kartlar", false);
        applyTheme("koyu", false);
        qApp->processEvents();
        this->grab().save(outDir + "/cpp_en_modern_koyu.png");

        // English Weather
        applyTheme("varsayilan", false);
        m_tabWidget->setCurrentIndex(1);
        qApp->processEvents();
        this->grab().save(outDir + "/cpp_en_hava_varsayilan.png");

        // English Sound Settings
        m_tabWidget->setCurrentIndex(3);
        qApp->processEvents();
        this->grab().save(outDir + "/cpp_en_ses_varsayilan.png");

        // Russian UI test
        onLanguageChanged(5);
        applyUiMode("kartlar", false);
        applyTheme("koyu", false);
        qApp->processEvents();
        this->grab().save(outDir + "/cpp_ru_modern_koyu.png");

        // Restore defaults and quit
        onLanguageChanged(0);
        onSettingsSubTabChanged(0);
        applyUiMode("saat", false);
        applyTheme("varsayilan", false);
        m_tabWidget->setCurrentIndex(0);
        quitApplication();
    });
}
