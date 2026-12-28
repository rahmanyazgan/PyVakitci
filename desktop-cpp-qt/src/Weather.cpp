#include "Weather.h"
#include "HttpClient.h"
#include "Localization.h"
#include <QPainter>
#include <QPainterPath>
#include <QWheelEvent>
#include <QDateTime>
#include <QUrl>
#include <QJsonDocument>
#include <QJsonObject>
#include <QJsonArray>
#include <QDir>
#include <QFile>
#include <QMutex>
#include <QMutexLocker>
#include <QSqlDatabase>
#include <QSqlQuery>
#include <cmath>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

static QPair<QString, QString> resolveWmoCondition(int code) {
    static const QMap<int, QString> wmoIconTypes = {
        {0, "sunny"}, {1, "mostly_clear"}, {2, "partly_cloudy"}, {3, "cloudy"},
        {45, "foggy"}, {48, "foggy"}, {51, "rainy"}, {53, "rainy"}, {55, "rainy"},
        {56, "rainy"}, {57, "rainy"}, {61, "rainy"}, {63, "rainy"}, {65, "showers"},
        {66, "showers"}, {67, "showers"}, {71, "snowy"}, {73, "snowy"}, {75, "snowy"},
        {77, "snowy"}, {80, "showers"}, {81, "showers"}, {82, "showers"}, {85, "snowy"},
        {86, "snowy"}, {95, "storm"}, {96, "storm"}, {99, "storm"}
    };
    QString iconType = wmoIconTypes.value(code, "sunny");
    QString condition = Localization::weatherDescription(code);
    return {condition, iconType};
}

static const QMap<QString, QPair<double, double>>& turkeyCoordinates() {
    static const QMap<QString, QPair<double, double>> coords = {
        {"ADANA", {37.0000, 35.3213}}, {"ADIYAMAN", {37.7648, 38.2786}}, {"AFYONKARAHİSAR", {38.7507, 30.5567}},
        {"AĞRI", {39.7191, 43.0503}}, {"AMASYA", {40.6499, 35.8353}}, {"ANKARA", {39.9208, 32.8541}},
        {"ANTALYA", {36.8841, 30.7056}}, {"ARTVİN", {41.1828, 41.8183}}, {"AYDIN", {37.8560, 27.8416}},
        {"BALIKESİR", {39.6484, 27.8826}}, {"BİLECİK", {40.1451, 29.9799}}, {"BİNGÖL", {38.8854, 40.4980}},
        {"BİTLİS", {38.4006, 42.1095}}, {"BOLU", {40.7392, 31.6089}}, {"BURDUR", {37.7203, 30.2908}},
        {"BURSA", {40.1885, 29.0610}}, {"ÇANAKKALE", {40.1553, 26.4142}}, {"ÇANKIRI", {40.6013, 33.6134}},
        {"ÇORUM", {40.5506, 34.9556}}, {"DENİZLİ", {37.7765, 29.0864}}, {"DİYARBAKIR", {37.9144, 40.2306}},
        {"EDİRNE", {41.6818, 26.5623}}, {"ELAZIĞ", {38.6810, 39.2264}}, {"ERZİNCAN", {39.7500, 39.5000}},
        {"ERZURUM", {39.9000, 41.2700}}, {"ESKİŞEHİR", {39.7767, 30.5206}}, {"GAZİANTEP", {37.0662, 37.3833}},
        {"GİRESUN", {40.9128, 38.3895}}, {"GÜMÜŞHANE", {40.4386, 39.5086}}, {"HAKKARİ", {37.5833, 43.7333}},
        {"HATAY", {36.2021, 36.1606}}, {"ISPARTA", {37.7648, 30.5566}}, {"MERSİN", {36.8121, 34.6415}},
        {"İSTANBUL", {41.0082, 28.9784}}, {"İZMİR", {38.4237, 27.1428}}, {"KARS", {40.6013, 43.0975}},
        {"KASTAMONU", {41.3887, 33.7827}}, {"KAYSERİ", {38.7312, 35.4787}}, {"KIRKLARELİ", {41.7333, 27.2167}},
        {"KIRŞEHİR", {39.1425, 34.1709}}, {"KOCAELİ", {40.8533, 29.8815}}, {"KONYA", {37.8667, 32.4833}},
        {"KÜTAHYA", {39.4167, 29.9833}}, {"MALATYA", {38.3552, 38.3095}}, {"MANİSA", {38.6191, 27.4289}},
        {"KAHRAMANMARAŞ", {37.5858, 36.9371}}, {"MARDİN", {37.3212, 40.7245}}, {"MUĞLA", {37.2153, 28.3636}},
        {"MUŞ", {38.9462, 41.7539}}, {"NEVŞEHİR", {38.6939, 34.6857}}, {"NİĞDE", {37.9667, 34.6833}},
        {"ORDU", {40.9839, 37.8764}}, {"RİZE", {41.0201, 40.5234}}, {"SAKARYA", {40.7569, 30.3783}},
        {"SAMSUN", {41.2867, 36.3300}}, {"SİİRT", {37.9333, 41.9500}}, {"SİNOP", {42.0231, 35.1531}},
        {"SİVAS", {39.7477, 37.0179}}, {"TEKİRDAĞ", {40.9833, 27.5167}}, {"TOKAT", {40.3167, 36.5500}},
        {"TRABZON", {41.0027, 39.7168}}, {"TUNCELİ", {39.1079, 39.5401}}, {"ŞANLIURFA", {37.1591, 38.7969}},
        {"UŞAK", {38.6823, 29.4082}}, {"VAN", {38.4891, 43.4089}}, {"YOZGAT", {39.8181, 34.8147}},
        {"ZONGULDAK", {41.4564, 31.7987}}, {"AKSARAY", {38.3687, 34.0370}}, {"BAYBURT", {40.2552, 40.2249}},
        {"KARAMAN", {37.1759, 33.2287}}, {"KIRIKKALE", {39.8468, 33.5153}}, {"BATMAN", {37.8812, 41.1351}},
        {"ŞIRNAK", {37.4187, 42.4918}}, {"BARTIN", {41.6344, 32.3375}}, {"ARDAHAN", {41.1105, 42.7022}},
        {"IĞDIR", {39.9167, 44.0333}}, {"YALOVA", {40.6500, 29.2667}}, {"KARABÜK", {41.2061, 32.6204}},
        {"KİLİS", {36.7184, 37.1212}}, {"OSMANİYE", {37.0742, 36.2478}}, {"DÜZCE", {40.8438, 31.1565}}
    };
    return coords;
}

static QMutex g_weatherCacheMutex;

static QString normalizeWeatherText(const QString& name) {
    QString s = name.trimmed();
    s.replace(QChar(0x0130), QLatin1Char('i'));
    s.replace(QLatin1Char('I'), QChar(0x0131));
    return s.toLower();
}

static QString weatherDbPath() {
    QString dir = QDir::homePath().replace("\\", "/") + "/.PyVakitci-1.8";
    QDir().mkpath(dir);
    QString currentDb = dir + "/pyvakitci.db";
    QString legacyDb = dir + "/diyanet.db";
    if (!QFile::exists(currentDb) && QFile::exists(legacyDb)) {
        QFile::rename(legacyDb, currentDb);
    }
    return currentDb;
}

static QString weatherLocationKey(const QString& city, const QString& district) {
    return normalizeWeatherText(city) + "|" + normalizeWeatherText(district);
}

static void initWeatherTables(QSqlQuery& q) {
    q.exec("PRAGMA foreign_keys = ON");
    q.exec("PRAGMA busy_timeout = 3000");
    q.exec("DROP TABLE IF EXISTS hava_durumu");
    q.exec("CREATE TABLE IF NOT EXISTS weather ("
           "location_key TEXT PRIMARY KEY, "
           "city TEXT, "
           "district TEXT, "
           "fetched_date TEXT, "
           "temperature REAL, "
           "apparent_temperature REAL, "
           "humidity INTEGER, "
           "wind_speed REAL, "
           "weather_code INTEGER)");
    q.exec("CREATE TABLE IF NOT EXISTS weather_forecast ("
           "location_key TEXT NOT NULL, "
           "date TEXT NOT NULL, "
           "day_name TEXT, "
           "weather_code INTEGER, "
           "min_temp REAL, "
           "max_temp REAL, "
           "wind_speed REAL, "
           "precipitation_prob INTEGER DEFAULT 0, "
           "PRIMARY KEY (location_key, date), "
           "FOREIGN KEY (location_key) REFERENCES weather(location_key) ON DELETE CASCADE)");
}

static void saveWeatherCache(const QString& city, const QString& district, const WeatherData& data) {
    if (!data.isValid || data.daily.isEmpty()) return;
    QMutexLocker locker(&g_weatherCacheMutex);

    QString connName = QString("PyVakitciWeatherSave_%1").arg(reinterpret_cast<quintptr>(QThread::currentThreadId()));
    {
        QSqlDatabase db = QSqlDatabase::addDatabase("QSQLITE", connName);
        db.setDatabaseName(weatherDbPath());
        if (db.open()) {
            QSqlQuery q(db);
            initWeatherTables(q);

            QString locKey = weatherLocationKey(city, district);
            db.transaction();

            q.prepare("INSERT OR REPLACE INTO weather "
                      "(location_key, city, district, fetched_date, temperature, apparent_temperature, humidity, wind_speed, weather_code) "
                      "VALUES (:key, :city, :district, :fetched, :temp, :apparent, :hum, :wind, :code)");
            q.bindValue(":key", locKey);
            q.bindValue(":city", city.trimmed());
            q.bindValue(":district", district.trimmed());
            q.bindValue(":fetched", data.updatedDate);
            q.bindValue(":temp", static_cast<double>(data.temperature));
            q.bindValue(":apparent", static_cast<double>(data.apparentTemp));
            q.bindValue(":hum", data.humidity);
            q.bindValue(":wind", static_cast<double>(data.windSpeed));
            q.bindValue(":code", data.wmoCode);
            q.exec();

            QSqlQuery delQ(db);
            delQ.prepare("DELETE FROM weather_forecast WHERE location_key = :key");
            delQ.bindValue(":key", locKey);
            delQ.exec();

            QSqlQuery insQ(db);
            insQ.prepare("INSERT INTO weather_forecast "
                         "(location_key, date, day_name, weather_code, min_temp, max_temp, wind_speed, precipitation_prob) "
                         "VALUES (:key, :date, :day_name, :code, :min_t, :max_t, :wind, :prob)");
            for (const auto& day : data.daily) {
                insQ.bindValue(":key", locKey);
                insQ.bindValue(":date", day.date);
                insQ.bindValue(":day_name", day.dayName);
                insQ.bindValue(":code", day.wmoCode);
                insQ.bindValue(":min_t", static_cast<double>(day.tempMin));
                insQ.bindValue(":max_t", static_cast<double>(day.tempMax));
                insQ.bindValue(":wind", static_cast<double>(day.windSpeed));
                insQ.bindValue(":prob", day.precipProb);
                insQ.exec();
            }

            db.commit();
            db.close();
        }
    }
    QSqlDatabase::removeDatabase(connName);
}

static WeatherData loadWeatherCache(const QString& city, const QString& district) {
    WeatherData result;
    QMutexLocker locker(&g_weatherCacheMutex);

    QString dbPath = weatherDbPath();
    if (!QFile::exists(dbPath)) return result;

    QDate today = QDate::currentDate();
    QString todayIso = today.toString(Qt::ISODate);

    QString matchedKey, fetchedDate;
    double temperature = 0.0, apparentTemp = 0.0, windSpeed = 0.0;
    int humidity = 0, wmoCode = 0;
    bool found = false;
    QVector<DailyForecast> dailyList;

    QString connName = QString("PyVakitciWeatherLoad_%1").arg(reinterpret_cast<quintptr>(QThread::currentThreadId()));
    {
        QSqlDatabase db = QSqlDatabase::addDatabase("QSQLITE", connName);
        db.setDatabaseName(dbPath);
        if (db.open()) {
            QSqlQuery q(db);
            initWeatherTables(q);

            q.prepare("SELECT location_key, fetched_date, temperature, apparent_temperature, humidity, wind_speed, weather_code "
                      "FROM weather WHERE location_key = :key LIMIT 1");
            q.bindValue(":key", weatherLocationKey(city, district));
            if (q.exec() && q.next()) {
                found = true;
            } else if (!city.trimmed().isEmpty()) {
                // Fall back to any cached entry in the same city if district name differs offline
                q.prepare("SELECT location_key, fetched_date, temperature, apparent_temperature, humidity, wind_speed, weather_code "
                          "FROM weather WHERE location_key LIKE :prefix LIMIT 1");
                q.bindValue(":prefix", normalizeWeatherText(city) + "|%");
                if (q.exec() && q.next()) {
                    found = true;
                }
            }

            if (found) {
                matchedKey = q.value(0).toString();
                fetchedDate = q.value(1).toString().trimmed();
                temperature = q.value(2).toDouble();
                apparentTemp = q.value(3).toDouble();
                humidity = q.value(4).toInt();
                windSpeed = q.value(5).toDouble();
                wmoCode = q.value(6).toInt();

                QSqlQuery fq(db);
                fq.prepare("SELECT date, weather_code, min_temp, max_temp, wind_speed, precipitation_prob "
                           "FROM weather_forecast WHERE location_key = :key ORDER BY date ASC");
                fq.bindValue(":key", matchedKey);
                if (fq.exec()) {
                    while (fq.next()) {
                        QString dateStr = fq.value(0).toString();
                        QDate dt = QDate::fromString(dateStr, Qt::ISODate);
                        if (!dt.isValid()) continue;

                        int dayCode = fq.value(1).toInt();
                        auto condPair = resolveWmoCondition(dayCode);
                        DailyForecast df;
                        df.date = dateStr;
                        df.dayOfWeek = dt.dayOfWeek();
                        df.dayName = (dateStr == todayIso) ? Localization::tr("bugun") : Localization::dayName(df.dayOfWeek);
                        df.condition = condPair.first;
                        df.iconType = condPair.second;
                        df.tempMin = static_cast<int>(std::round(fq.value(2).toDouble()));
                        df.tempMax = static_cast<int>(std::round(fq.value(3).toDouble()));
                        df.windSpeed = static_cast<int>(std::round(fq.value(4).toDouble()));
                        df.precipProb = fq.value(5).toInt();
                        df.wmoCode = dayCode;
                        dailyList.append(df);
                    }
                }
            }
            db.close();
        }
    }
    QSqlDatabase::removeDatabase(connName);

    if (!found || dailyList.isEmpty()) return result;

    QString datePart = fetchedDate.left(10);
    result.updatedDate = datePart;
    result.daily = dailyList;
    int hour = QTime::currentTime().hour();
    result.isDay = (hour >= 6 && hour < 19);

    if (datePart == todayIso) {
        result.temperature = static_cast<int>(std::round(temperature));
        result.apparentTemp = static_cast<int>(std::round(apparentTemp));
        result.humidity = humidity;
        result.windSpeed = static_cast<int>(std::round(windSpeed));
        result.wmoCode = wmoCode;
        result.updatedTime = (fetchedDate.size() >= 16) ? fetchedDate.mid(11, 5) : today.toString("dd.MM");
    } else {
        // Derive today's values from a previously fetched multi-day forecast
        int todayIdx = dailyList.size() - 1;
        for (int i = 0; i < dailyList.size(); ++i) {
            if (dailyList[i].date >= todayIso) {
                todayIdx = i;
                break;
            }
        }
        const auto& todayForecast = dailyList[todayIdx];
        result.temperature = static_cast<int>(std::round((todayForecast.tempMax + todayForecast.tempMin) / 2.0));
        result.apparentTemp = result.temperature;
        result.humidity = humidity;
        result.windSpeed = (todayForecast.windSpeed > 0) ? todayForecast.windSpeed : static_cast<int>(std::round(windSpeed));
        result.wmoCode = todayForecast.wmoCode;
        QDate savedDt = QDate::fromString(datePart, Qt::ISODate);
        result.updatedTime = savedDt.isValid() ? savedDt.toString("dd.MM") : datePart;
    }

    auto condPair = resolveWmoCondition(result.wmoCode);
    result.condition = condPair.first;
    result.iconType = condPair.second;
    result.isValid = true;
    return result;
}

// ----------------- WeatherFetchThread -----------------

WeatherFetchThread::WeatherFetchThread(const QString& country, const QString& city, const QString& district, QObject* parent)
    : QThread(parent), m_country(country.trimmed()), m_city(city.trimmed()), m_district(district.trimmed()) {
    qRegisterMetaType<WeatherData>("WeatherData");
}

QPair<double, double> WeatherFetchThread::resolveCoordinates() const {
    QStringList queries;
    if (!m_district.isEmpty() && m_district != m_city) {
        queries.append(m_district);
    }
    if (!m_city.isEmpty()) {
        queries.append(m_city);
    }

    for (const QString& queryText : queries) {
        QString encoded = QString::fromUtf8(QUrl::toPercentEncoding(queryText));
        QString url = QString("https://geocoding-api.open-meteo.com/v1/search?name=%1&count=5&language=tr&format=json").arg(encoded);
        bool ok = false;
        QByteArray raw = HttpClient::get(url, 6000, &ok);
        if (ok && !raw.isEmpty()) {
            QJsonDocument doc = QJsonDocument::fromJson(raw);
            if (doc.isObject()) {
                QJsonArray results = doc.object().value("results").toArray();
                if (!results.isEmpty()) {
                    if (m_country == "TÜRKİYE" || m_country == "TURKIYE") {
                        for (const QJsonValue& val : results) {
                            QJsonObject r = val.toObject();
                            if (r.value("country_code").toString() == "TR") {
                                return {r.value("latitude").toDouble(), r.value("longitude").toDouble()};
                            }
                        }
                    }
                    QJsonObject first = results[0].toObject();
                    return {first.value("latitude").toDouble(), first.value("longitude").toDouble()};
                }
            }
        }
    }

    const auto& trMap = turkeyCoordinates();
    QString cityUpper = m_city.toUpper();
    if (trMap.contains(cityUpper)) {
        return trMap[cityUpper];
    }
    QString districtUpper = m_district.toUpper();
    if (trMap.contains(districtUpper)) {
        return trMap[districtUpper];
    }

    return {41.0082, 28.9784};
}

void WeatherFetchThread::run() {
    auto coords = resolveCoordinates();
    double lat = coords.first;
    double lon = coords.second;

    QString url = QString(
        "https://api.open-meteo.com/v1/forecast?"
        "latitude=%1&longitude=%2"
        "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m"
        "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max"
        "&timezone=auto&forecast_days=14"
    ).arg(QString::number(lat, 'f', 4), QString::number(lon, 'f', 4));

    bool ok = false;
    QByteArray rawBytes = HttpClient::get(url, 8000, &ok);
    if (!ok || rawBytes.isEmpty()) {
        emit errorOccurred("Bağlantı kurulamadı");
        return;
    }

    QJsonDocument doc = QJsonDocument::fromJson(rawBytes);
    if (!doc.isObject()) {
        emit errorOccurred("Veri okunamadı");
        return;
    }

    QJsonObject root = doc.object();
    QJsonObject cur = root.value("current").toObject();
    QJsonObject daily = root.value("daily").toObject();

    int wcode = cur.value("weather_code").toInt(0);
    auto condPair = resolveWmoCondition(wcode);

    QVector<DailyForecast> dailyList;
    QJsonArray times = daily.value("time").toArray();
    QJsonArray codes = daily.value("weather_code").toArray();
    QJsonArray maxs = daily.value("temperature_2m_max").toArray();
    QJsonArray mins = daily.value("temperature_2m_min").toArray();
    QJsonArray probs = daily.value("precipitation_probability_max").toArray();
    QJsonArray winds = daily.value("wind_speed_10m_max").toArray();

    QString todayIso = QDate::currentDate().toString(Qt::ISODate);
    int limit = static_cast<int>(times.size());
    for (int i = 0; i < limit; ++i) {
        QString dateStr = times[i].toString();
        QDate dt = QDate::fromString(dateStr, Qt::ISODate);
        int dayOfWeek = dt.isValid() ? dt.dayOfWeek() : 1;
        QString dayLabel = (dateStr == todayIso) ? Localization::tr("bugun") : (dt.isValid() ? Localization::dayName(dayOfWeek) : dateStr);

        int dayCode = (i < codes.size()) ? codes[i].toInt(0) : 0;
        auto dayCond = resolveWmoCondition(dayCode);
        int tmax = (i < maxs.size() && !maxs[i].isNull()) ? static_cast<int>(std::round(maxs[i].toDouble())) : 0;
        int tmin = (i < mins.size() && !mins[i].isNull()) ? static_cast<int>(std::round(mins[i].toDouble())) : 0;
        int prob = (i < probs.size() && !probs[i].isNull()) ? probs[i].toInt(0) : 0;
        int wind = (i < winds.size() && !winds[i].isNull()) ? static_cast<int>(std::round(winds[i].toDouble())) : 0;

        DailyForecast df;
        df.date = dateStr;
        df.dayName = dayLabel;
        df.condition = dayCond.first;
        df.iconType = dayCond.second;
        df.tempMax = tmax;
        df.tempMin = tmin;
        df.precipProb = prob;
        df.windSpeed = wind;
        df.wmoCode = dayCode;
        df.dayOfWeek = dayOfWeek;
        dailyList.append(df);
    }

    WeatherData result;
    result.temperature = static_cast<int>(std::round(cur.value("temperature_2m").toDouble(0)));
    result.apparentTemp = static_cast<int>(std::round(cur.value("apparent_temperature").toDouble(0)));
    result.humidity = cur.value("relative_humidity_2m").toInt(0);
    result.windSpeed = static_cast<int>(std::round(cur.value("wind_speed_10m").toDouble(0)));
    result.isDay = (cur.value("is_day").toInt(1) != 0);
    result.wmoCode = wcode;
    result.condition = condPair.first;
    result.iconType = condPair.second;
    result.daily = dailyList;
    result.updatedDate = todayIso;
    result.updatedTime = QTime::currentTime().toString("HH:mm");
    result.isValid = true;

    saveWeatherCache(m_city, m_district, result);
    emit dataReady(result);
}

// ----------------- WeatherWidget -----------------

WeatherWidget::WeatherWidget(QWidget* parent) : QWidget(parent) {
    setGeometry(10, 8, 306, 378);
    setObjectName("hava_durumu_widget");

    m_refreshBtn = new QPushButton("↻", this);
    m_refreshBtn->setObjectName("hava_oto_yenile_btn");
    m_refreshBtn->setGeometry(200, 12, 94, 24);
    m_refreshBtn->setCheckable(true);
    m_refreshBtn->setCursor(Qt::PointingHandCursor);

    m_autoSyncTimer = new QTimer(this);
    m_autoSyncTimer->setInterval(3600 * 1000);
    connect(m_autoSyncTimer, &QTimer::timeout, this, [this]() {
        refreshWeather(true);
    });

    connect(m_refreshBtn, &QPushButton::clicked, this, [this](bool checked) {
        setAutoSync(checked, checked);
        emit autoSyncToggled(checked);
    });
    retranslateUi();
}

WeatherWidget::~WeatherWidget() {
    if (m_activeThread && m_activeThread->isRunning()) {
        m_activeThread->wait(2000);
    }
}

void WeatherWidget::setAutoSync(bool enabled, bool refreshNow) {
    m_autoSync = enabled;
    if (m_refreshBtn) {
        m_refreshBtn->setChecked(enabled);
    }
    if (enabled) {
        if (m_autoSyncTimer) m_autoSyncTimer->start(3600 * 1000);
        if (refreshNow) refreshWeather(true);
    } else {
        if (m_autoSyncTimer) m_autoSyncTimer->stop();
    }
    updateAutoSyncButton();
}

void WeatherWidget::updateAutoSyncButton() {
    if (!m_refreshBtn) return;
    m_refreshBtn->setText(QString("↻ %1").arg(Localization::tr("hava_oto_yenile")));
    m_refreshBtn->setToolTip(Localization::tr(
        m_autoSync ? "hava_oto_yenile_acik_tooltip" : "hava_oto_yenile_kapali_tooltip"
    ));
    if (m_autoSync) {
        m_refreshBtn->setStyleSheet(
            "QPushButton { background-color: #10B981; color: #ffffff; border: 1px solid #059669; "
            "border-radius: 5px; padding: 2px 6px; font-weight: bold; }"
            "QPushButton:hover { background-color: #059669; border-color: #047857; }"
            "QPushButton:pressed { background-color: #047857; }"
        );
    } else {
        m_refreshBtn->setStyleSheet("");
    }
}

void WeatherWidget::retranslateUi() {
    updateAutoSyncButton();
    if (m_data.isValid) {
        QString todayIso = QDate::currentDate().toString(Qt::ISODate);
        m_data.condition = Localization::weatherDescription(m_data.wmoCode);
        for (int i = 0; i < m_data.daily.size(); ++i) {
            m_data.daily[i].condition = Localization::weatherDescription(m_data.daily[i].wmoCode);
            bool isToday = !m_data.daily[i].date.isEmpty() ? (m_data.daily[i].date == todayIso) : (i == 0);
            m_data.daily[i].dayName = isToday ? Localization::tr("bugun") : Localization::dayName(m_data.daily[i].dayOfWeek);
        }
    }
    update();
}

void WeatherWidget::setTheme(const QString& theme) {
    m_theme = !theme.isEmpty() ? theme : "varsayilan";
    update();
}

bool WeatherWidget::loadFromCache() {
    WeatherData cached = loadWeatherCache(m_city, m_district);
    if (cached.isValid) {
        m_data = cached;
        m_loading = false;
        m_errorMessage.clear();
        scrollToToday();
        return true;
    }
    return false;
}

int WeatherWidget::remainingForecastDays() const {
    if (!m_data.isValid) return 0;
    QString todayIso = QDate::currentDate().toString(Qt::ISODate);
    int count = 0;
    for (const auto& day : m_data.daily) {
        if (day.date >= todayIso) ++count;
    }
    return count;
}

double WeatherWidget::maxScroll() const {
    if (!m_data.isValid || m_data.daily.isEmpty()) return 0.0;
    double totalH = m_data.daily.size() * 27.0 - 2.0;
    return std::max(0.0, totalH - 150.0);
}

void WeatherWidget::scrollToToday() {
    QString todayIso = QDate::currentDate().toString(Qt::ISODate);
    m_lastTodayIso = todayIso;
    if (!m_data.isValid || m_data.daily.isEmpty()) {
        m_scrollOffset = 0.0;
        return;
    }
    int idx = 0;
    for (int i = 0; i < m_data.daily.size(); ++i) {
        if (m_data.daily[i].date >= todayIso) {
            idx = i;
            break;
        }
    }
    m_scrollOffset = std::max(0.0, std::min(idx * 27.0, maxScroll()));
}

void WeatherWidget::wheelEvent(QWheelEvent* event) {
    double maxS = maxScroll();
    if (maxS > 0.0) {
        int delta = event->angleDelta().y();
        double step = (delta < 0) ? -27.0 : 27.0;
        m_scrollOffset = std::max(0.0, std::min(m_scrollOffset - step, maxS));
        update();
        event->accept();
    } else {
        QWidget::wheelEvent(event);
    }
}

void WeatherWidget::setLocation(const QString& country, const QString& city, const QString& district, const QString& theme, bool force) {
    m_country = !country.isEmpty() ? country : "TÜRKİYE";
    m_city = !city.isEmpty() ? city : "İSTANBUL";
    m_district = !district.isEmpty() ? district : m_city;
    m_theme = !theme.isEmpty() ? theme : "varsayilan";

    QString queryKey = QString("%1|%2|%3").arg(m_country, m_city, m_district);
    bool locationChanged = (queryKey != m_lastQueryKey);
    if (locationChanged || !m_data.isValid) {
        if (!loadFromCache() && locationChanged) {
            m_data = WeatherData();
            m_scrollOffset = 0.0;
        }
    }

    if (force || locationChanged || !m_data.isValid || remainingForecastDays() <= 4) {
        if (!m_city.isEmpty()) {
            m_lastQueryKey = queryKey;
            refreshWeather(true);
        }
    } else {
        m_lastQueryKey = queryKey;
    }
    update();
}

void WeatherWidget::refreshWeather(bool force) {
    Q_UNUSED(force);
    if (m_activeThread && m_activeThread->isRunning()) {
        return;
    }
    m_loading = true;
    m_errorMessage.clear();
    update();

    m_activeThread = new WeatherFetchThread(m_country, m_city, m_district, this);
    connect(m_activeThread, &WeatherFetchThread::dataReady, this, &WeatherWidget::onDataReady);
    connect(m_activeThread, &WeatherFetchThread::errorOccurred, this, &WeatherWidget::onError);
    connect(m_activeThread, &QThread::finished, m_activeThread, &QObject::deleteLater);
    connect(m_activeThread, &QThread::finished, this, [this]() { m_activeThread = nullptr; });
    m_activeThread->start();
}

void WeatherWidget::onDataReady(const WeatherData& data) {
    m_data = data;
    QString todayIso = QDate::currentDate().toString(Qt::ISODate);
    m_data.condition = Localization::weatherDescription(m_data.wmoCode);
    for (int i = 0; i < m_data.daily.size(); ++i) {
        m_data.daily[i].condition = Localization::weatherDescription(m_data.daily[i].wmoCode);
        bool isToday = !m_data.daily[i].date.isEmpty() ? (m_data.daily[i].date == todayIso) : (i == 0);
        m_data.daily[i].dayName = isToday ? Localization::tr("bugun") : Localization::dayName(m_data.daily[i].dayOfWeek);
    }
    m_loading = false;
    m_errorMessage.clear();
    scrollToToday();
    update();
}

void WeatherWidget::onError(const QString& error) {
    Q_UNUSED(error);
    m_loading = false;
    if (!m_data.isValid) {
        loadFromCache();
    }
    if (!m_data.isValid) {
        m_errorMessage = Localization::tr("hava_hata");
    } else {
        m_errorMessage.clear();
    }
    update();
}

void WeatherWidget::stepAnimation() {
    m_animPhase += 0.06;
    if (m_animPhase > 6.28318) {
        m_animPhase -= 6.28318;
    }
    QString todayIso = QDate::currentDate().toString(Qt::ISODate);
    if (todayIso != m_lastTodayIso) {
        scrollToToday();
        if (remainingForecastDays() <= 4 && !m_city.isEmpty()) {
            refreshWeather(true);
        }
    }
    update();
}

void WeatherWidget::drawCloud(QPainter& p, double x, double y, const QColor& color) {
    p.setPen(Qt::NoPen);
    p.setBrush(color);
    QPainterPath path;
    path.setFillRule(Qt::WindingFill);
    path.addRoundedRect(QRectF(x - 13, y - 2, 26, 11), 5, 5);
    path.addEllipse(QPointF(x - 5, y - 4), 7, 7);
    path.addEllipse(QPointF(x + 3, y - 6), 8, 8);
    p.drawPath(path);
}

void WeatherWidget::drawWeatherIcon(QPainter& p, double cx, double cy, double scale, const QString& iconType, bool isDay) {
    p.save();
    p.translate(cx, cy);
    p.scale(scale, scale);

    double pulse = (std::sin(m_animPhase) + 1.0) * 0.5;
    double drift = std::sin(m_animPhase) * 2.5;

    if (iconType == "sunny") {
        if (isDay) {
            p.setPen(QPen(QColor(251, 191, 36, 200), 2.2, Qt::SolidLine, Qt::RoundCap));
            for (int i = 0; i < 8; ++i) {
                double ang = m_animPhase * 0.5 + i * (M_PI / 4.0);
                double r1 = 14.0, r2 = 19.0 + pulse * 1.5;
                p.drawLine(QPointF(r1 * std::cos(ang), r1 * std::sin(ang)),
                           QPointF(r2 * std::cos(ang), r2 * std::sin(ang)));
            }
            p.setPen(Qt::NoPen);
            p.setBrush(QColor(251, 191, 36, 60));
            p.drawEllipse(QPointF(0, 0), 15.0 + pulse * 2.0, 15.0 + pulse * 2.0);
            p.setBrush(QColor(250, 204, 21));
            p.drawEllipse(QPointF(0, 0), 11.0, 11.0);
        } else {
            QPainterPath moon;
            moon.addEllipse(QPointF(0, 0), 12.0, 12.0);
            QPainterPath cut;
            cut.addEllipse(QPointF(-5.0, -3.0), 11.0, 11.0);
            p.setPen(Qt::NoPen);
            p.setBrush(QColor(254, 240, 138));
            p.drawPath(moon.subtracted(cut));
        }
    } else if (iconType == "mostly_clear" || iconType == "partly_cloudy") {
        p.setPen(Qt::NoPen);
        p.setBrush(QColor(250, 204, 21));
        p.drawEllipse(QPointF(-6.0, -6.0), 9.5, 9.5);
        drawCloud(p, drift * 0.6, 4.0, QColor(241, 245, 249));
    } else if (iconType == "cloudy" || iconType == "foggy") {
        drawCloud(p, -3.0, -2.0, QColor(148, 163, 184, 200));
        drawCloud(p, drift * 0.6, 4.0, QColor(226, 232, 240));
    } else if (iconType == "rainy" || iconType == "showers") {
        drawCloud(p, drift * 0.5, -2.0, QColor(148, 163, 184));
        p.setPen(QPen(QColor(56, 189, 248), 2.0, Qt::SolidLine, Qt::RoundCap));
        const double xOffsets[3] = {-8.0, 0.0, 8.0};
        for (int i = 0; i < 3; ++i) {
            double yOff = std::fmod(m_animPhase * 6.0 + i * 3.0, 10.0);
            p.drawLine(QPointF(xOffsets[i], 8.0 + yOff), QPointF(xOffsets[i] - 2.0, 13.0 + yOff));
        }
    } else if (iconType == "snowy") {
        drawCloud(p, drift * 0.5, -2.0, QColor(203, 213, 225));
        p.setPen(Qt::NoPen);
        p.setBrush(QColor(255, 255, 255));
        const double xOffsets[3] = {-8.0, 0.0, 8.0};
        for (int i = 0; i < 3; ++i) {
            double yOff = std::fmod(m_animPhase * 4.0 + i * 3.0, 10.0);
            p.drawEllipse(QPointF(xOffsets[i], 9.0 + yOff), 2.0, 2.0);
        }
    } else if (iconType == "storm") {
        drawCloud(p, drift * 0.5, -3.0, QColor(100, 116, 139));
        static const QPolygonF bolt(QVector<QPointF>{
            QPointF(1.0, 4.0), QPointF(-4.0, 12.0), QPointF(0.0, 12.0),
            QPointF(-2.0, 19.0), QPointF(5.0, 10.0), QPointF(1.0, 10.0)
        });
        p.setPen(Qt::NoPen);
        p.setBrush(QColor(250, 204, 21));
        p.drawPolygon(bolt);
    }

    p.restore();
}

void WeatherWidget::paintEvent(QPaintEvent*) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    p.setRenderHint(QPainter::TextAntialiasing);

    bool isLight = (m_theme == "varsayilan");

    // 1. Main card background
    QRectF bgRect(2, 2, 302, 372);
    if (isLight) {
        p.setPen(QPen(QColor(219, 227, 238), 1.2));
        p.setBrush(QColor(255, 255, 255));
    } else if (m_theme == "zumrut") {
        p.setPen(QPen(QColor(6, 78, 59), 1.2));
        p.setBrush(QColor(6, 32, 24));
    } else if (m_theme == "gece_mavisi") {
        p.setPen(QPen(QColor(30, 58, 138), 1.2));
        p.setBrush(QColor(10, 22, 40));
    } else if (m_theme == "kehribar") {
        p.setPen(QPen(QColor(120, 53, 15), 1.2));
        p.setBrush(QColor(36, 22, 14));
    } else {
        p.setPen(QPen(QColor(39, 39, 42), 1.2));
        p.setBrush(QColor(18, 18, 20));
    }
    p.drawRoundedRect(bgRect, 10, 10);

    // 2. Top location header
    QColor subtitleColor = isLight ? QColor(100, 116, 139) : QColor(148, 163, 184);
    QColor titleColor = isLight ? QColor(15, 23, 42) : QColor(248, 250, 252);

    p.setPen(subtitleColor);
    p.setFont(QFont("Segoe UI", 8, QFont::Bold));
    QString topLocation = (!m_city.isEmpty() && m_city != m_district) ? QString("%1 • %2").arg(m_country, m_city) : m_country;
    p.drawText(QRectF(14, 10, 182, 15), Qt::AlignLeft | Qt::AlignVCenter, topLocation);

    p.setPen(titleColor);
    p.setFont(QFont("Segoe UI", 12, QFont::Bold));
    p.drawText(QRectF(14, 25, 182, 22), Qt::AlignLeft | Qt::AlignVCenter, m_district);

    if (m_loading && !m_data.isValid) {
        p.setPen(subtitleColor);
        p.setFont(QFont("Segoe UI", 10, QFont::Bold));
        p.drawText(QRectF(20, 150, 266, 40), Qt::AlignCenter, Localization::tr("hava_yukleniyor"));
        return;
    }

    if (!m_errorMessage.isEmpty() && !m_data.isValid) {
        p.setPen(QColor(239, 68, 68));
        p.setFont(QFont("Segoe UI", 9, QFont::Bold));
        p.drawText(QRectF(20, 150, 266, 40), Qt::AlignCenter, Localization::tr("hava_hata"));
        return;
    }

    if (!m_data.isValid) {
        return;
    }

    // 3. Hero current weather card
    QRectF heroRect(12, 52, 282, 102);
    QLinearGradient heroGrad(12, 52, 294, 154);
    if (isLight) {
        heroGrad.setColorAt(0.0, QColor(2, 132, 199));
        heroGrad.setColorAt(1.0, QColor(37, 99, 235));
        p.setPen(QPen(QColor(147, 197, 253), 1));
    } else {
        heroGrad.setColorAt(0.0, QColor(15, 23, 42, 240));
        heroGrad.setColorAt(1.0, QColor(30, 58, 138, 220));
        p.setPen(QPen(QColor(56, 189, 248, 120), 1.2));
    }
    p.setBrush(heroGrad);
    p.drawRoundedRect(heroRect, 10, 10);

    // Temperature
    p.setPen(QColor(255, 255, 255));
    p.setFont(QFont("Segoe UI", 26, QFont::Bold));
    p.drawText(QRectF(24, 58, 140, 44), Qt::AlignLeft | Qt::AlignVCenter, QString("%1°C").arg(m_data.temperature));

    // Condition description
    QString conditionDesc = Localization::weatherDescription(m_data.wmoCode);
    if (conditionDesc.isEmpty()) {
        conditionDesc = m_data.condition;
    }
    p.setPen(QColor(224, 242, 254));
    p.setFont(QFont("Segoe UI", 10, QFont::Bold));
    p.drawText(QRectF(24, 104, 175, 20), Qt::AlignLeft | Qt::AlignVCenter, conditionDesc);

    // Today's High / Low
    QDate todayDt = QDate::currentDate();
    QString todayIso = todayDt.toString(Qt::ISODate);
    if (!m_data.daily.isEmpty()) {
        int todayIdx = 0;
        for (int i = 0; i < m_data.daily.size(); ++i) {
            if (m_data.daily[i].date >= todayIso) {
                todayIdx = i;
                break;
            }
        }
        const auto& todayItem = m_data.daily[todayIdx];
        p.setPen(QColor(186, 230, 253));
        p.setFont(QFont("Segoe UI", 8));
        p.drawText(
            QRectF(24, 126, 185, 18),
            Qt::AlignLeft | Qt::AlignVCenter,
            QString("%1: %2°   •   %3: %4°").arg(Localization::tr("en_yuksek")).arg(todayItem.tempMax).arg(Localization::tr("en_dusuk")).arg(todayItem.tempMin)
        );
    }

    // Animated weather icon on the right
    drawWeatherIcon(p, 242.0, 98.0, 1.45, m_data.iconType, m_data.isDay);

    // 4. Three detail boxes (Feels Like, Humidity, Wind)
    struct DetailBox { QString label; QString value; };
    QString windUnit = Localization::tr("hava_ruzgar_birim");
    if (windUnit.isEmpty() || windUnit == "hava_ruzgar_birim") {
        windUnit = (Localization::currentLanguage() == "tr") ? "km/s" : "km/h";
    }
    QVector<DetailBox> details = {
        {Localization::tr("hava_hissedilen"), QString("%1°C").arg(m_data.apparentTemp)},
        {Localization::tr("hava_nem"), QString("%%1").arg(m_data.humidity)},
        {Localization::tr("hava_ruzgar"), QString("%1 %2").arg(m_data.windSpeed).arg(windUnit)}
    };
    for (int idx = 0; idx < details.size(); ++idx) {
        double dx = 12.0 + idx * 96.0;
        double dy = 162.0;
        QRectF dRect(dx, dy, 90.0, 46.0);
        if (isLight) {
            p.setPen(QPen(QColor(226, 232, 240), 1));
            p.setBrush(QColor(248, 250, 252));
        } else {
            p.setPen(QPen(QColor(51, 65, 85, 130), 1));
            p.setBrush(QColor(30, 41, 59, 140));
        }
        p.drawRoundedRect(dRect, 7, 7);

        p.setPen(subtitleColor);
        p.setFont(QFont("Segoe UI", 7));
        p.drawText(QRectF(dx + 4, dy + 5, 82, 14), Qt::AlignCenter, details[idx].label);

        p.setPen(titleColor);
        p.setFont(QFont("Segoe UI", 10, QFont::Bold));
        p.drawText(QRectF(dx + 4, dy + 20, 82, 20), Qt::AlignCenter, details[idx].value);
    }

    // 5. Scrollable daily forecast rows
    double startY = 216.0;
    double listH = 150.0;
    double rowH = 25.0;
    double rowStepY = 27.0;
    double maxS = maxScroll();
    if (m_scrollOffset > maxS) m_scrollOffset = maxS;

    p.save();
    p.setClipRect(QRectF(10.0, startY, 288.0, listH));

    for (int idx = 0; idx < m_data.daily.size(); ++idx) {
        const auto& day = m_data.daily[idx];
        double sy = startY + idx * rowStepY - m_scrollOffset;
        if (sy + rowH < startY || sy > startY + listH) continue;

        bool isToday = !day.date.isEmpty() ? (day.date == todayIso) : (idx == 0);
        QRectF rowRect(12.0, sy, 280.0, rowH);
        if (isLight) {
            p.setPen(QPen(QColor(226, 232, 240), 1));
            p.setBrush(isToday ? QColor(239, 246, 255) : QColor(248, 250, 252));
        } else {
            p.setPen(QPen(QColor(51, 65, 85, 110), 1));
            p.setBrush(isToday ? QColor(30, 58, 138, 140) : QColor(30, 41, 59, 120));
        }
        p.drawRoundedRect(rowRect, 6, 6);

        // Day name (include short date for 2nd week or past days)
        QString dayLabel;
        if (isToday) {
            dayLabel = Localization::tr("bugun");
        } else {
            dayLabel = Localization::dayName(day.dayOfWeek);
            if (!day.date.isEmpty()) {
                QDate dtItem = QDate::fromString(day.date, Qt::ISODate);
                if (dtItem.isValid()) {
                    qint64 diff = todayDt.daysTo(dtItem);
                    if (diff < 0 || diff >= 7) {
                        dayLabel = QString("%1 %2").arg(dtItem.toString("dd.MM"), dayLabel.left(3));
                    }
                }
            }
        }
        p.setPen(titleColor);
        p.setFont(QFont("Segoe UI", 8, isToday ? QFont::Bold : QFont::Normal));
        p.drawText(QRectF(20, sy, 75, rowH), Qt::AlignLeft | Qt::AlignVCenter, dayLabel);

        // Mini weather icon
        drawWeatherIcon(p, 108.0, sy + rowH / 2.0, 0.52, day.iconType, true);

        // Condition or precipitation probability
        QString dayCondition = Localization::weatherDescription(day.wmoCode);
        if (dayCondition.isEmpty()) {
            dayCondition = day.condition;
        }
        QString condText = dayCondition;
        if (day.precipProb >= 20) {
            condText = QString("%1 (%%2)").arg(dayCondition).arg(day.precipProb);
        }
        p.setPen(subtitleColor);
        p.setFont(QFont("Segoe UI", 7));
        p.drawText(QRectF(124, sy, 103, rowH), Qt::AlignLeft | Qt::AlignVCenter, condText);

        // Max / Min temperature
        p.setPen(titleColor);
        p.setFont(QFont("Segoe UI", 8, QFont::Bold));
        p.drawText(
            QRectF(223, sy, 62, rowH),
            Qt::AlignRight | Qt::AlignVCenter,
            QString("%1° / %2°").arg(day.tempMax).arg(day.tempMin)
        );
    }

    p.restore();

    // Thin scrollbar thumb
    if (maxS > 0.0) {
        double totalH = maxS + listH;
        double thumbH = std::max(20.0, listH * (listH / totalH));
        double thumbY = startY + (m_scrollOffset / maxS) * (listH - thumbH);
        p.setPen(Qt::NoPen);
        p.setBrush(isLight ? QColor(148, 163, 184, 120) : QColor(148, 163, 184, 90));
        p.drawRoundedRect(QRectF(295.0, thumbY, 3.0, thumbH), 1.5, 1.5);
    }
}
