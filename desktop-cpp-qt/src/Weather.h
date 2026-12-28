#ifndef WEATHER_H
#define WEATHER_H

#include <QWidget>
#include <QPushButton>
#include <QTimer>
#include <QThread>
#include <QVector>
#include <QMap>
#include <QPair>
#include <QMetaType>

struct DailyForecast {
    QString date;
    QString dayName;
    QString condition;
    QString iconType;
    int tempMax = 0;
    int tempMin = 0;
    int precipProb = 0;
    int windSpeed = 0;
    int wmoCode = 0;
    int dayOfWeek = 1;
};

struct WeatherData {
    int temperature = 0;
    int apparentTemp = 0;
    int humidity = 0;
    int windSpeed = 0;
    bool isDay = true;
    int wmoCode = 0;
    QString condition;
    QString iconType;
    QVector<DailyForecast> daily;
    QString updatedDate;
    QString updatedTime;
    bool isValid = false;
};
Q_DECLARE_METATYPE(WeatherData)

class WeatherFetchThread : public QThread {
    Q_OBJECT
public:
    WeatherFetchThread(const QString& country, const QString& city, const QString& district, QObject* parent = nullptr);

signals:
    void dataReady(const WeatherData& data);
    void errorOccurred(const QString& error);

protected:
    void run() override;

private:
    QString m_country;
    QString m_city;
    QString m_district;

    QPair<double, double> resolveCoordinates() const;
};

class WeatherWidget : public QWidget {
    Q_OBJECT
public:
    explicit WeatherWidget(QWidget* parent = nullptr);
    ~WeatherWidget();

    void setLocation(const QString& country, const QString& city, const QString& district, const QString& theme = "varsayilan", bool force = false);
    void setTheme(const QString& theme);
    void setAutoSync(bool enabled, bool refreshNow = false);
    bool isAutoSyncEnabled() const { return m_autoSync; }
    void stepAnimation();
    void retranslateUi();

signals:
    void autoSyncToggled(bool enabled);

public slots:
    void refreshWeather(bool force = false);

protected:
    void paintEvent(QPaintEvent* event) override;
    void wheelEvent(QWheelEvent* event) override;

private slots:
    void onDataReady(const WeatherData& data);
    void onError(const QString& error);

private:
    QPushButton* m_refreshBtn = nullptr;
    QTimer* m_autoSyncTimer = nullptr;
    bool m_autoSync = false;
    WeatherFetchThread* m_activeThread = nullptr;
    WeatherData m_data;
    bool m_loading = true;
    QString m_errorMessage;
    QString m_country = "TÜRKİYE";
    QString m_city = "İSTANBUL";
    QString m_district = "ESENYURT";
    QString m_theme = "varsayilan";
    double m_animPhase = 0.0;
    double m_scrollOffset = 0.0;
    QString m_lastTodayIso;
    QString m_lastQueryKey;

    bool loadFromCache();
    int remainingForecastDays() const;
    double maxScroll() const;
    void scrollToToday();
    void updateAutoSyncButton();
    void drawCloud(QPainter& p, double x, double y, const QColor& color);
    void drawWeatherIcon(QPainter& p, double cx, double cy, double scale, const QString& iconType, bool isDay);
};

#endif // WEATHER_H
