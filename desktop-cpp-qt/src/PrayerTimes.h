#ifndef PRAYERTIMES_H
#define PRAYERTIMES_H

#include <QObject>
#include <QString>
#include <QMap>
#include <QDate>
#include <QSqlDatabase>

class PrayerTimes : public QObject {
    Q_OBJECT
public:
    explicit PrayerTimes(const QString& dbPath, QObject* parent = nullptr);
    ~PrayerTimes();

    bool initDatabase();
    static bool ensureReligiousDaysSeeded(QSqlDatabase& db);
    QString religiousDayForDate(const QDate& targetDate, bool* yearCovered = nullptr);
    static QString religiousDayForDate(QSqlDatabase& db, const QDate& targetDate, bool* yearCovered = nullptr);
    bool loadDailyTimes(const QString& selectedLocation, const QDate& date = QDate::currentDate(), bool requireLocationMatch = true);
    bool fetchAndSaveMonthlyTimes(const QString& selectedLocation, const QString& link);

    QString fajr = "--:--";
    QString sunrise = "--:--";
    QString dhuhr = "--:--";
    QString asr = "--:--";
    QString maghrib = "--:--";
    QString isha = "--:--";
    QString hijriDate;
    QString savedCity;

    bool hasLocationInDb = true;
    bool dateMismatch = false;

    QString databasePath() const { return m_dbPath; }
    QMap<QString, QString> asMap() const;

signals:
    void prayerTimesUpdated();

private:
    QString m_dbPath;
    QSqlDatabase m_db;

    static QString formatGregorianDate(const QString& dateStr);
};

#endif // PRAYERTIMES_H
