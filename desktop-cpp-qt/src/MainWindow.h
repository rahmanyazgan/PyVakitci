#ifndef MAINWINDOW_H
#define MAINWINDOW_H

#include <QMainWindow>
#include <QTabWidget>
#include <QSystemTrayIcon>
#include <QTimer>
#include <QSettings>
#include <QButtonGroup>
#include <QPushButton>
#include <QToolButton>
#include <QCheckBox>
#include <QSpinBox>
#include <QLineEdit>
#include <QComboBox>
#include <QSlider>
#include <QLabel>
#include <QGroupBox>
#include <QActionGroup>
#include <QMediaPlayer>
#if QT_VERSION >= QT_VERSION_CHECK(6, 0, 0)
#include <QAudioOutput>
#endif
#include <QCloseEvent>
#include <QKeyEvent>

#include "PrayerVisuals.h"
#include "Weather.h"
#include "PrayerTimes.h"
#include "Calverter.h"

class MainWindow : public QMainWindow {
    Q_OBJECT
public:
    explicit MainWindow(QWidget* parent = nullptr);
    ~MainWindow();
    void captureTestScreenshots(const QString& outDir);

private slots:
    void onAnimationTick();
    void onClockTick();
    void onUpdatePrayerLabels();
    void onTabChanged(int index);
    void onSettingsSubTabChanged(int index);
    void onTrayActivated(QSystemTrayIcon::ActivationReason reason);
    void onToggleAudioPreview(QLineEdit* lineEdit, QToolButton* btn);
    void onPreviewMediaStatusChanged(QMediaPlayer::MediaStatus status);
    void onCountryChanged();
    void onCityChanged();
    void saveSettings();
    void resetDefaultSettings();
    void resetDefaultSoundPaths();
    bool fetchAndSaveMonthlyTimes(bool showError = true);
    void showMonthlyPrayerTimes();
    void showReligiousDays();
    void showTrayPrayerTimes();
    void openLicense();
    void showAboutDialog();
    void updateTrayVisibility();
    void updateAlwaysOnTop();
    void updateAdhanCheckboxStates();
    void updateEarlyWarningControls();
    void applyUiMode(const QString& mode, bool save = false);
    void applyTheme(const QString& themeKey, bool save = false);
    void applyWindowStyle(const QString& styleName, bool save = true);

public slots:
    void quitApplication();

protected:
    void closeEvent(QCloseEvent* event) override;
    void keyPressEvent(QKeyEvent* event) override;

private:
    void setupUI();
    void setupMenuBar();
    void setupTray();
    void setupPrayerTab();
    void setupWeatherTab();
    void setupSettingsTab();
    void setupSoundTab();
    void setupLinksTab();
    void centerOnScreen();
    void initRegionalSettings();
    void loadAndApplySettings();
    void updateRegionLabels(const QString& selectedCountry);
    void syncSelectedLocation();
    void updateLocationLabels();
    void loadPrayerTimes();
    void updateHijriDate();
    void checkReligiousDays();
    void updateVisualWidgets();
    void updateModernPrayerRows(const QString& activeKey);
    void updateRemainingTime(const QString& currentPrayer);
    void checkEarlyWarning(int totalMinutes);
    void checkFridaySela(int totalMinutes);
    void checkPrayerTimeAlert(const QString& title, const QString& filePath, const QString& labelTime, const QString& currentPrayer);
    void playAdhan(const QString& filePath);
    void playAudioFile(const QString& filePath);
    void setPlayerSource(QMediaPlayer* player, const QString& filePath);
    void setPlayerVolume(int volume);
    void applyAutostart();
    void updateLinkColors(const QString& color);
    QString formatPrayerTimesMessage() const;
    QIcon createWeatherTabIcon();
    static int parseSettingInt(const QVariant& val, int def = 0);
    void onLanguageChanged(int index);
    void retranslateUi();

    // Core components
    QTabWidget* m_tabWidget = nullptr;
    QSystemTrayIcon* m_trayIcon = nullptr;
    QTimer* m_animTimer = nullptr;
    QTimer* m_clockTimer = nullptr;
    QTimer* m_labelTimer = nullptr;
    QTimer* m_messageTimer = nullptr;
    QSettings* m_settings = nullptr;
    Calverter m_calverter;
    PrayerTimes* m_prayerTimes = nullptr;
    QMediaPlayer* m_player = nullptr;
    QMediaPlayer* m_previewPlayer = nullptr;
#if QT_VERSION >= QT_VERSION_CHECK(6, 0, 0)
    QAudioOutput* m_audioOutput = nullptr;
    QAudioOutput* m_previewAudioOutput = nullptr;
#endif
    QToolButton* m_playingAudioBtn = nullptr;

    // Paths and state
    QString m_appDir;
    QString m_soundsDir;
    QString m_configDir;
    QString m_settingsFile;
    QString m_dbFile;
    QString m_windowStyle = "Fusion";
    QString m_activeTheme = "varsayilan";
    QString m_uiMode = "saat";
    QString m_country = "TÜRKİYE";
    QString m_city = "İSTANBUL";
    QString m_district = "ESENYURT";
    QString m_selectedLocation = "ESENYURT";
    QString m_activePrayer = "imsak";
    QString m_currentPrayerStatus;
    QString m_nextPrayerLabel;
    QString m_remainingTime = "00:00:00";
    QString m_gregorianDate;
    QString m_currentIsoDate;
    QString m_hijriDate;
    QString m_hijriDay;
    QString m_hijriMonth;
    QString m_hijriYear;
    int m_hijriMonthNum = 0;
    QString m_currentTimeStr;
    bool m_notificationShown = false;
    bool m_religiousDayNotified = false;
    Qt::WindowFlags m_windowFlags;

    // Diyanet region maps
    QMap<QString, int> m_citiesMap;
    QMap<QString, int> m_districtsMap;
    QMap<QString, QString> m_linksMap;

    // Tab 0: Prayer Times
    QWidget* m_prayerTab = nullptr;
    PrayerClockWidget* m_prayerClockWidget = nullptr;
    SkyWidget* m_skyWidget = nullptr;
    QWidget* m_modernPanel = nullptr;
    QLabel* m_modernCountryLabel = nullptr;
    QLabel* m_modernCityLabel = nullptr;
    QLabel* m_modernClockLabel = nullptr;
    QLabel* m_modernGregorianLabel = nullptr;
    QLabel* m_modernHijriLabel = nullptr;
    QLabel* m_modernReligiousDayLabel = nullptr;
    QLabel* m_modernPrayerStatusLabel = nullptr;
    QLabel* m_modernRemainingTitleLabel = nullptr;
    QLabel* m_modernRemainingTimeLabel = nullptr;
    QMap<QString, QFrame*> m_modernRowFrames;
    QMap<QString, QLabel*> m_modernNameLabels;
    QMap<QString, QLabel*> m_modernTimeLabels;
    QMap<QString, QLabel*> m_modernBadgeLabels;

    // Classic Panel
    QGroupBox* m_infoGroupBox = nullptr;
    QGroupBox* m_prayerTimesGroupBox = nullptr;
    QLabel* m_classicCountryLabel = nullptr;
    QLabel* m_classicCityLabel = nullptr;
    QLabel* m_classicClockLabel = nullptr;
    QLabel* m_classicGregorianLabel = nullptr;
    QLabel* m_classicHijriLabel = nullptr;
    QLabel* m_classicStatusLabel = nullptr;
    QFrame* m_classicLine = nullptr;
    QLabel* m_classicNextPrayerLabel = nullptr;
    QLabel* m_classicRemainingTimeLabel = nullptr;
    QLabel* m_classicReligiousDayLabel = nullptr;
    QMap<QString, QLabel*> m_classicPrayerTimeLabels;
    QMap<QString, QLabel*> m_classicPrayerNameLabels;

    // Tab 1: Weather
    QWidget* m_weatherTab = nullptr;
    WeatherWidget* m_weatherWidget = nullptr;

    // Tab 2: Settings
    QWidget* m_settingsTab = nullptr;
    QPushButton* m_btnGeneralSettings = nullptr;
    QPushButton* m_btnRegionalSettings = nullptr;
    QGroupBox* m_generalSettingsBox = nullptr;
    QGroupBox* m_regionalSettingsBox = nullptr;
    QLabel* m_lblRegionCountry = nullptr;
    QLabel* m_lblRegionCity = nullptr;
    QLabel* m_lblRegionDistrict = nullptr;
    QLabel* m_lblRegionLanguage = nullptr;
    QCheckBox* m_chkAutostart = nullptr;
    QCheckBox* m_chkShowTrayIcon = nullptr;
    QCheckBox* m_chkStartInTray = nullptr;
    QCheckBox* m_chkAutoUpdate = nullptr;
    QCheckBox* m_chkAlwaysOnTop = nullptr;
    QCheckBox* m_chkBasmala = nullptr;
    QCheckBox* m_chkPauseMedia = nullptr;
    QCheckBox* m_chkEarlyWarning = nullptr;
    QSpinBox* m_spnEarlyWarning = nullptr;
    QCheckBox* m_chkEarlySela = nullptr;
    QSpinBox* m_spnEarlySela = nullptr;
    QCheckBox* m_chkHijriDayOffset = nullptr;
    QSpinBox* m_spnHijriDayOffset = nullptr;
    QPushButton* m_btnShowMonthly = nullptr;
    QPushButton* m_btnReligiousDays = nullptr;
    QPushButton* m_btnUpdateNow = nullptr;
    QPushButton* m_btnDefaults = nullptr;
    QPushButton* m_btnSave = nullptr;
    QPushButton* m_btnRegionDefaults = nullptr;
    QPushButton* m_btnRegionSave = nullptr;
    QComboBox* m_cmbCountry = nullptr;
    QComboBox* m_cmbCity = nullptr;
    QComboBox* m_cmbDistrict = nullptr;
    QComboBox* m_cmbLanguage = nullptr;

    // Tab 3: Sound Settings
    QWidget* m_soundTab = nullptr;
    QMap<QString, QLabel*> m_soundLabels;
    QMap<QString, QLineEdit*> m_soundEdits;
    QMap<QString, QToolButton*> m_soundBrowseBtns;
    QMap<QString, QCheckBox*> m_soundChecks;
    QMap<QString, QToolButton*> m_soundPlayBtns;
    QPushButton* m_btnSoundDefaults = nullptr;
    QPushButton* m_btnSoundSave = nullptr;
    QSlider* m_volumeSlider = nullptr;

    // Tab 4: Links
    QWidget* m_linksTab = nullptr;
    QGroupBox* m_linksBox = nullptr;
    QList<QLabel*> m_linkLabels;

    // Menu Actions
    QMenu* m_menuFile = nullptr;
    QMenu* m_menuView = nullptr;
    QMenu* m_menuTheme = nullptr;
    QMenu* m_menuStyle = nullptr;
    QMenu* m_menuHelp = nullptr;
    QAction* m_actLicense = nullptr;
    QAction* m_actAbout = nullptr;
    QAction* m_actAboutQt = nullptr;
    QActionGroup* m_uiModeGroup = nullptr;
    QActionGroup* m_themeGroup = nullptr;
    QActionGroup* m_styleGroup = nullptr;
    QMap<QString, QAction*> m_uiModeActions;
    QMap<QString, QAction*> m_themeActions;
    QMap<QString, QAction*> m_styleActions;
    QAction* m_actShowPrayerTimes = nullptr;
    QAction* m_actQuit = nullptr;
};

#endif // MAINWINDOW_H
