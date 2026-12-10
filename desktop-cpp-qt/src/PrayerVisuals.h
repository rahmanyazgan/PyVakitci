#ifndef PRAYERVISUALS_H
#define PRAYERVISUALS_H

#include <QWidget>
#include <QString>
#include <QMap>
#include <QVector>
#include <QPointF>

struct PrayerDisplayData {
    QString country = "TÜRKİYE";
    QString city = "İSTANBUL";
    QString selectedLocation = "ESENYURT";
    QString gregorianDate;
    QString hijriDate;
    QString religiousDay;
    QString currentTime = "00:00:00";
    QString activePrayer = "imsak";
    QString nextPrayer;
    QString remainingTime = "00:00:00";
    QMap<QString, QString> prayerTimes;
    QString theme = "varsayilan";
};

struct StarPoint {
    double x;
    double y;
    double r;
    double phase;
};

class PrayerClockWidget : public QWidget {
    Q_OBJECT
public:
    explicit PrayerClockWidget(QWidget* parent = nullptr);

    void updateData(const PrayerDisplayData& data);
    void stepAnimation();

protected:
    void paintEvent(QPaintEvent* event) override;

private:
    PrayerDisplayData m_data;
    double m_animPhase = 0.0;
};

class SkyWidget : public QWidget {
    Q_OBJECT
public:
    explicit SkyWidget(QWidget* parent = nullptr);

    void updateData(const PrayerDisplayData& data);
    void stepAnimation();

protected:
    void paintEvent(QPaintEvent* event) override;

private:
    PrayerDisplayData m_data;
    double m_animPhase = 0.0;
    QVector<StarPoint> m_stars;

    void generateStars();
};

#endif // PRAYERVISUALS_H
