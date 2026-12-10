#ifndef DIYANETCOUNTRIES_H
#define DIYANETCOUNTRIES_H

#include <QString>
#include <QMap>
#include <QSettings>

struct DistrictInfoBundle {
    QMap<QString, int> districts;
    QMap<QString, QString> links;
};

class DiyanetCountries {
public:
    static const QString BASE_URL;
    static const QString REQUEST_URL;

    static const QMap<QString, int>& countries();
    static const QMap<QString, int>& turkeyCities();

    static QMap<QString, int> fetchCities(const QString& country, QSettings* settings = nullptr, bool preferCache = false);
    static DistrictInfoBundle fetchDistricts(const QMap<QString, int>& cities, const QString& country, const QString& city, QSettings* settings = nullptr, bool preferCache = false);
};

#endif // DIYANETCOUNTRIES_H
