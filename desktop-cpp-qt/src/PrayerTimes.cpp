#include "PrayerTimes.h"
#include "HttpClient.h"
#include "DiyanetCountries.h"
#include <QSqlQuery>
#include <QSqlError>
#include <QSqlRecord>
#include <QFile>
#include <QJsonArray>
#include <QJsonDocument>
#include <QJsonObject>
#include <QRegularExpression>
#include <QSet>
#include <QVector>

PrayerTimes::PrayerTimes(const QString& dbPath, QObject* parent)
    : QObject(parent), m_dbPath(dbPath) {
    initDatabase();
}

PrayerTimes::~PrayerTimes() {
    if (m_db.isOpen()) {
        m_db.close();
    }
}

bool PrayerTimes::initDatabase() {
    if (QSqlDatabase::contains("PyVakitciConnection")) {
        m_db = QSqlDatabase::database("PyVakitciConnection");
        if (m_db.databaseName() != m_dbPath) {
            m_db.close();
            m_db.setDatabaseName(m_dbPath);
        }
    } else {
        m_db = QSqlDatabase::addDatabase("QSQLITE", "PyVakitciConnection");
        m_db.setDatabaseName(m_dbPath);
    }

    if (!m_db.isOpen()) {
        if (!m_db.open()) {
            return false;
        }
    }

    QSqlQuery query(m_db);
    auto tableExists = [&m_db = m_db](const QString& tableName) {
        QSqlQuery checkQuery(m_db);
        checkQuery.prepare("SELECT 1 FROM sqlite_master WHERE type='table' AND name=:name LIMIT 1");
        checkQuery.bindValue(":name", tableName);
        return checkQuery.exec() && checkQuery.next();
    };
    if (!tableExists("prayertimes") && tableExists("namazvakitleri")) {
        query.exec("ALTER TABLE namazvakitleri RENAME TO prayertimes");
    }
    query.exec("CREATE TABLE IF NOT EXISTS prayertimes ("
               "id INTEGER PRIMARY KEY AUTOINCREMENT, sehir TEXT, tarih TEXT, "
               "imsak TEXT, gunes TEXT, ogle TEXT, "
               "ikindi TEXT, aksam TEXT, yatsi TEXT, hicri_tarih TEXT DEFAULT '')");

    bool hasHijriCol = false;
    if (query.exec("PRAGMA table_info(prayertimes)")) {
        while (query.next()) {
            const QString colName = query.value(1).toString().toLower();
            if (colName == "hicri_tarih" || colName == "hicri" || colName == "hijri_date") {
                hasHijriCol = true;
                break;
            }
        }
    }
    if (!hasHijriCol) {
        query.exec("ALTER TABLE prayertimes ADD COLUMN hicri_tarih TEXT DEFAULT ''");
    }

    ensureReligiousDaysSeeded(m_db);
    return true;
}

bool PrayerTimes::ensureReligiousDaysSeeded(QSqlDatabase& db) {
    if (!db.isOpen() && !db.open()) {
        return false;
    }

    QSqlQuery query(db);
    if (!query.exec("CREATE TABLE IF NOT EXISTS religious_days ("
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    "year INTEGER NOT NULL, "
                    "hijri_day TEXT NOT NULL, "
                    "hijri_month TEXT NOT NULL, "
                    "hijri_year TEXT NOT NULL, "
                    "gregorian_day TEXT NOT NULL, "
                    "gregorian_month_year TEXT NOT NULL, "
                    "weekday TEXT NOT NULL, "
                    "religious_day TEXT NOT NULL)")) {
        return false;
    }

    QSet<int> existingYears;
    if (query.exec("SELECT DISTINCT year FROM religious_days")) {
        while (query.next()) {
            existingYears.insert(query.value(0).toInt());
        }
    }

    QFile file(":/data/religious_days.json");
    if (!file.open(QIODevice::ReadOnly)) {
        return !existingYears.isEmpty();
    }

    const QJsonDocument doc = QJsonDocument::fromJson(file.readAll());
    if (!doc.isArray()) {
        return !existingYears.isEmpty();
    }

    const QJsonArray arr = doc.array();
    if (arr.isEmpty()) {
        return !existingYears.isEmpty();
    }

    bool hasMissing = false;
    for (const QJsonValue& val : arr) {
        if (!existingYears.contains(val.toObject().value("year").toInt())) {
            hasMissing = true;
            break;
        }
    }
    if (!hasMissing) {
        return true;
    }

    db.transaction();
    QSqlQuery ins(db);
    ins.prepare("INSERT INTO religious_days "
                "(year, hijri_day, hijri_month, hijri_year, gregorian_day, gregorian_month_year, weekday, religious_day) "
                "VALUES (:year, :hijri_day, :hijri_month, :hijri_year, :gregorian_day, :gregorian_month_year, :weekday, :religious_day)");

    for (const QJsonValue& val : arr) {
        const QJsonObject obj = val.toObject();
        const int year = obj.value("year").toInt();
        if (existingYears.contains(year)) {
            continue;
        }
        ins.bindValue(":year", year);
        ins.bindValue(":hijri_day", obj.value("hijri_day").toString());
        ins.bindValue(":hijri_month", obj.value("hijri_month").toString());
        ins.bindValue(":hijri_year", obj.value("hijri_year").toString());
        ins.bindValue(":gregorian_day", obj.value("gregorian_day").toString());
        ins.bindValue(":gregorian_month_year", obj.value("gregorian_month_year").toString());
        ins.bindValue(":weekday", obj.value("weekday").toString());
        ins.bindValue(":religious_day", obj.value("religious_day").toString());
        ins.exec();
    }
    return db.commit();
}

static int parseTrReligiousMonth(const QString& rawMonth) {
    static const QMap<QString, int> trMonths = {
        {"OCAK", 1}, {"ŞUBAT", 2}, {"MART", 3}, {"NİSAN", 4},
        {"MAYIS", 5}, {"HAZİRAN", 6}, {"TEMMUZ", 7}, {"AĞUSTOS", 8},
        {"EYLÜL", 9}, {"EKİM", 10}, {"KASIM", 11}, {"ARALIK", 12}
    };
    QString upper = rawMonth.trimmed();
    upper.replace(QLatin1Char('i'), QChar(0x0130));
    upper = upper.toUpper();
    return trMonths.value(upper, 0);
}

static QString formatReligiousDayDisplay(const QString& raw) {
    static const QMap<QString, QString> displayMap = {
        {"ÜÇ AYLARIN BAŞLANGICI", "Üç Aylar'ın Başlangıcı"},
        {"REGAİB KANDİLİ", "Regaib Kandili"},
        {"MİRAC KANDİLİ", "Miraç Kandili"},
        {"BERAT KANDİLİ", "Berat Kandili"},
        {"MEVLİD KANDİLİ", "Mevlid Kandili"},
        {"MEVLİT KANDİLİ", "Mevlid Kandili"},
        {"RAMAZAN BAŞLANGICI", "Ramazan'ın Başlangıcı"},
        {"KADİR GECESİ", "Kadir Gecesi"},
        {"AREFE", "Arefe"},
        {"RAMAZAN BAY. AREFESİ", "Arefe"},
        {"KURBAN BAY. AREFESİ", "Arefe"},
        {"HİCRİ YILBAŞI", "Hicri Yılbaşı"},
        {"AŞURE GÜNÜ", "Aşure Günü"},
        {"RAMAZAN BAYRAMI (1. Gün)", "Ramazan Bayramı (1. gün)"},
        {"RAMAZAN BAYRAMI (2. Gün)", "Ramazan Bayramı (2. gün)"},
        {"RAMAZAN BAYRAMI (3. Gün)", "Ramazan Bayramı (3. gün)"},
        {"RAMAZAN BAYRAMI 1. Gün", "Ramazan Bayramı (1. gün)"},
        {"RAMAZAN BAYRAMI 2. Gün", "Ramazan Bayramı (2. gün)"},
        {"RAMAZAN BAYRAMI 3. Gün", "Ramazan Bayramı (3. gün)"},
        {"KURBAN BAYRAMI (1. Gün)", "Kurban Bayramı (1. gün)"},
        {"KURBAN BAYRAMI (2. Gün)", "Kurban Bayramı (2. gün)"},
        {"KURBAN BAYRAMI (3. Gün)", "Kurban Bayramı (3. gün)"},
        {"KURBAN BAYRAMI (4. Gün)", "Kurban Bayramı (4. gün)"},
        {"KURBAN BAYRAMI 1. Gün", "Kurban Bayramı (1. gün)"},
        {"KURBAN BAYRAMI 2. Gün", "Kurban Bayramı (2. gün)"},
        {"KURBAN BAYRAMI 3. Gün", "Kurban Bayramı (3. gün)"},
        {"KURBAN BAYRAMI 4. Gün", "Kurban Bayramı (4. gün)"}
    };
    const QString trimmed = raw.trimmed();
    return displayMap.value(trimmed, trimmed);
}

QString PrayerTimes::religiousDayForDate(const QDate& targetDate, bool* yearCovered) {
    if (!m_db.isOpen()) {
        initDatabase();
    }
    return religiousDayForDate(m_db, targetDate, yearCovered);
}

QString PrayerTimes::religiousDayForDate(QSqlDatabase& db, const QDate& targetDate, bool* yearCovered) {
    if (yearCovered) *yearCovered = false;
    if (!targetDate.isValid()) return QString();
    if (!db.isOpen() && !db.open()) return QString();

    ensureReligiousDaysSeeded(db);

    QSqlQuery checkQ(db);
    checkQ.prepare("SELECT 1 FROM religious_days WHERE year = :year LIMIT 1");
    checkQ.bindValue(":year", targetDate.year());
    if (!checkQ.exec() || !checkQ.next()) {
        return QString();
    }
    if (yearCovered) *yearCovered = true;

    QSqlQuery q(db);
    q.prepare("SELECT gregorian_day, gregorian_month_year, religious_day "
              "FROM religious_days WHERE year = :year AND TRIM(religious_day) != '' ORDER BY id");
    q.bindValue(":year", targetDate.year());
    if (!q.exec()) return QString();

    QStringList matches;
    while (q.next()) {
        const QString gDayStr = q.value(0).toString();
        const QString gMonthYear = q.value(1).toString();
        const QString relRaw = q.value(2).toString().trimmed();

        const int dashIdx = gMonthYear.lastIndexOf('-');
        if (dashIdx <= 0) continue;
        bool yOk = false;
        const int rowYear = gMonthYear.mid(dashIdx + 1).trimmed().toInt(&yOk);
        const QString primaryMonth = gMonthYear.left(dashIdx).split('/').value(0);
        const int rowMonth = parseTrReligiousMonth(primaryMonth);
        bool dOk = false;
        const int rowDay = gDayStr.split('/').value(0).trimmed().toInt(&dOk);

        if (yOk && dOk && rowMonth > 0 &&
            rowYear == targetDate.year() &&
            rowMonth == targetDate.month() &&
            rowDay == targetDate.day()) {
            const QString formatted = formatReligiousDayDisplay(relRaw);
            if (!matches.contains(formatted)) {
                matches.append(formatted);
            }
        }
    }
    return matches.join(" / ");
}

QMap<QString, QString> PrayerTimes::asMap() const {
    return {
        {"imsak", fajr},
        {"gunes", sunrise},
        {"ogle", dhuhr},
        {"ikindi", asr},
        {"aksam", maghrib},
        {"yatsi", isha}
    };
}

static QString normalizeLocationName(const QString& name) {
    QString s = name.trimmed();
    s.replace(QChar(0x0130), QLatin1Char('i'));
    s.replace(QLatin1Char('I'), QChar(0x0131));
    return s.toLower();
}

QString PrayerTimes::formatGregorianDate(const QString& dateStr) {
    static const QMap<QString, QString> months = {
        {"Ocak", "01"}, {"Şubat", "02"}, {"Mart", "03"}, {"Nisan", "04"},
        {"Mayıs", "05"}, {"Haziran", "06"}, {"Temmuz", "07"}, {"Ağustos", "08"},
        {"Eylül", "09"}, {"Ekim", "10"}, {"Kasım", "11"}, {"Aralık", "12"}
    };
    QString trimmed = dateStr.trimmed();
    QStringList parts = trimmed.split(QRegularExpression("\\s+"));
    if (parts.size() >= 3 && months.contains(parts[1])) {
        int dayNum = parts[0].toInt();
        QString day = QString("%1").arg(dayNum, 2, 10, QChar('0'));
        QString month = months[parts[1]];
        QString year = parts[2];
        return QString("%1.%2.%3").arg(day, month, year);
    }
    for (const char* fmt : {"dd.MM.yyyy", "d.M.yyyy", "yyyy-MM-dd"}) {
        QDate parsed = QDate::fromString(trimmed, fmt);
        if (parsed.isValid()) {
            return parsed.toString("dd.MM.yyyy");
        }
    }
    return QString();
}

bool PrayerTimes::loadDailyTimes(const QString& selectedLocation, const QDate& date, bool requireLocationMatch) {
    if (!m_db.isOpen() && !initDatabase()) return false;

    hasLocationInDb = true;
    dateMismatch = false;
    savedCity.clear();
    hijriDate.clear();

    // Support both C++ schema (with id) and Python schema (without id), with optional Hijri column
    QSqlQuery query(m_db);
    if (!query.exec("SELECT * FROM prayertimes")) {
        hasLocationInDb = false;
        return false;
    }

    QSqlRecord rec = query.record();
    int colCount = rec.count();
    if (colCount < 8) {
        hasLocationInDb = false;
        return false;
    }

    int colOffset = (rec.indexOf("id") == 0) ? 1 : 0;
    auto colIdx = [&](const char* name, int fallback) {
        int idx = rec.indexOf(name);
        return (idx >= 0) ? idx : fallback;
    };
    int sehirIdx = colIdx("sehir", colOffset);
    int tarihIdx = colIdx("tarih", colOffset + 1);
    int imsakIdx = colIdx("imsak", colOffset + 2);
    int gunesIdx = colIdx("gunes", colOffset + 3);
    int ogleIdx = colIdx("ogle", colOffset + 4);
    int ikindiIdx = colIdx("ikindi", colOffset + 5);
    int aksamIdx = colIdx("aksam", colOffset + 6);
    int yatsiIdx = colIdx("yatsi", colOffset + 7);
    int hijriIdx = rec.indexOf("hicri_tarih");
    if (hijriIdx < 0) hijriIdx = rec.indexOf("hicri");
    if (hijriIdx < 0) hijriIdx = rec.indexOf("hijri_date");

    QString todayStr = date.toString("dd.MM.yyyy");
    QString todayShort = date.toString("d.M.yyyy");
    QString todayIso = date.toString("yyyy-MM-dd");
    bool hasRows = false;

    while (query.next()) {
        QString rowCity = query.value(sehirIdx).toString().trimmed();
        if (!hasRows) {
            hasRows = true;
            savedCity = rowCity;
            if (!selectedLocation.isEmpty() && normalizeLocationName(savedCity) != normalizeLocationName(selectedLocation)) {
                hasLocationInDb = false;
                if (requireLocationMatch) {
                    return false;
                }
            }
        }

        QString rowDate = query.value(tarihIdx).toString().trimmed();
        if (rowDate == todayStr || rowDate == todayShort || rowDate == todayIso ||
            formatGregorianDate(rowDate) == todayStr) {
            if (!rowCity.isEmpty()) savedCity = rowCity;
            fajr = query.value(imsakIdx).toString().trimmed();
            sunrise = query.value(gunesIdx).toString().trimmed();
            dhuhr = query.value(ogleIdx).toString().trimmed();
            asr = query.value(ikindiIdx).toString().trimmed();
            maghrib = query.value(aksamIdx).toString().trimmed();
            isha = query.value(yatsiIdx).toString().trimmed();
            hijriDate = (hijriIdx >= 0) ? query.value(hijriIdx).toString().trimmed() : QString();
            emit prayerTimesUpdated();
            return true;
        }
    }

    if (!hasRows) {
        hasLocationInDb = false;
        return false;
    }

    dateMismatch = true;
    return false;
}

bool PrayerTimes::fetchAndSaveMonthlyTimes(const QString& selectedLocation, const QString& link) {
    if (link.isEmpty() || selectedLocation.isEmpty()) {
        return false;
    }

    QString url = DiyanetCountries::BASE_URL + link;
    bool ok = false;
    QByteArray raw = HttpClient::get(url, 10000, &ok);
    if (!ok || raw.isEmpty()) {
        return false;
    }

    const QString html = QString::fromUtf8(raw);

    // Merge all vakit-table sections (weekly + monthly + yearly) so year-end transitions keep remaining days
    static const QRegularExpression tblRe("<table[^>]*vakit-table[^>]*>(.*?)</table>",
                                          QRegularExpression::DotMatchesEverythingOption);
    static const QRegularExpression trRe("<tr[^>]*>(.*?)</tr>", QRegularExpression::DotMatchesEverythingOption);
    static const QRegularExpression tdRe("<td[^>]*>(.*?)</td>", QRegularExpression::DotMatchesEverythingOption);

    QMap<QDate, QStringList> fetchedRows;
    auto tblIt = tblRe.globalMatch(html);
    while (tblIt.hasNext()) {
        const QString tableHtml = tblIt.next().captured(1);
        auto matchIt = trRe.globalMatch(tableHtml);
        while (matchIt.hasNext()) {
            const QString trContent = matchIt.next().captured(1);
            auto tdIt = tdRe.globalMatch(trContent);
            QStringList cells;
            while (tdIt.hasNext()) {
                QString cell = tdIt.next().captured(1);
                cell.remove(QRegularExpression("<[^>]*>"));
                cells.append(cell.trimmed());
            }

            // Diyanet table: [0] Gregorian Date, [1] Hijri Date, [2] Fajr, [3] Sunrise, [4] Dhuhr, [5] Asr, [6] Maghrib, [7] Isha
            QString formattedDate;
            QStringList rowData;
            if (cells.size() >= 8) {
                formattedDate = formatGregorianDate(cells[0]);
                const QString hijri = cells[1].simplified();
                rowData = QStringList{formattedDate, cells[2], cells[3], cells[4], cells[5], cells[6], cells[7], hijri};
            } else if (cells.size() == 7) {
                formattedDate = formatGregorianDate(cells[0]);
                rowData = QStringList{formattedDate, cells[1], cells[2], cells[3], cells[4], cells[5], cells[6], QString()};
            } else {
                continue;
            }

            const QDate parsedDate = QDate::fromString(formattedDate, "dd.MM.yyyy");
            if (!parsedDate.isValid()) {
                continue;
            }
            auto it = fetchedRows.find(parsedDate);
            if (it == fetchedRows.end() || (it.value().value(7).isEmpty() && !rowData.value(7).isEmpty())) {
                fetchedRows.insert(parsedDate, rowData);
            }
        }
    }

    if (fetchedRows.isEmpty()) {
        return false;
    }

    if (!m_db.isOpen() && !initDatabase()) return false;

    // Preserve existing dates for the same location so past months are not wiped
    QMap<QDate, QStringList> mergedRows;
    const QString targetNorm = normalizeLocationName(selectedLocation);
    {
        QSqlQuery existingQ(m_db);
        if (existingQ.exec("SELECT * FROM prayertimes")) {
            QSqlRecord rec = existingQ.record();
            if (rec.count() >= 8) {
                int colOffset = (rec.indexOf("id") == 0) ? 1 : 0;
                auto colIdx = [&](const char* name, int fallback) {
                    int idx = rec.indexOf(name);
                    return (idx >= 0) ? idx : fallback;
                };
                int sehirIdx = colIdx("sehir", colOffset);
                int tarihIdx = colIdx("tarih", colOffset + 1);
                int imsakIdx = colIdx("imsak", colOffset + 2);
                int gunesIdx = colIdx("gunes", colOffset + 3);
                int ogleIdx = colIdx("ogle", colOffset + 4);
                int ikindiIdx = colIdx("ikindi", colOffset + 5);
                int aksamIdx = colIdx("aksam", colOffset + 6);
                int yatsiIdx = colIdx("yatsi", colOffset + 7);
                int hijriIdx = rec.indexOf("hicri_tarih");
                if (hijriIdx < 0) hijriIdx = rec.indexOf("hicri");
                if (hijriIdx < 0) hijriIdx = rec.indexOf("hijri_date");

                while (existingQ.next()) {
                    const QString rowCity = existingQ.value(sehirIdx).toString().trimmed();
                    if (normalizeLocationName(rowCity) != targetNorm) {
                        mergedRows.clear();
                        break;
                    }
                    const QString formattedDate = formatGregorianDate(existingQ.value(tarihIdx).toString());
                    const QDate parsedDate = QDate::fromString(formattedDate, "dd.MM.yyyy");
                    if (!parsedDate.isValid()) continue;
                    mergedRows.insert(parsedDate, {
                        formattedDate,
                        existingQ.value(imsakIdx).toString().trimmed(),
                        existingQ.value(gunesIdx).toString().trimmed(),
                        existingQ.value(ogleIdx).toString().trimmed(),
                        existingQ.value(ikindiIdx).toString().trimmed(),
                        existingQ.value(aksamIdx).toString().trimmed(),
                        existingQ.value(yatsiIdx).toString().trimmed(),
                        (hijriIdx >= 0) ? existingQ.value(hijriIdx).toString().trimmed() : QString()
                    });
                }
            }
        }
    }

    for (auto it = fetchedRows.cbegin(); it != fetchedRows.cend(); ++it) {
        mergedRows.insert(it.key(), it.value());
    }

    m_db.transaction();
    QSqlQuery dropQ(m_db);
    dropQ.exec("DROP TABLE IF EXISTS prayertimes");
    dropQ.exec("DROP TABLE IF EXISTS namazvakitleri");
    dropQ.exec("CREATE TABLE IF NOT EXISTS prayertimes ("
               "id INTEGER PRIMARY KEY AUTOINCREMENT, sehir TEXT, tarih TEXT, "
               "imsak TEXT, gunes TEXT, ogle TEXT, "
               "ikindi TEXT, aksam TEXT, yatsi TEXT, hicri_tarih TEXT DEFAULT '')");

    int idCounter = 1;
    for (auto it = mergedRows.cbegin(); it != mergedRows.cend(); ++it) {
        const QStringList& row = it.value();
        QSqlQuery insQ(m_db);
        insQ.prepare("INSERT INTO prayertimes "
                     "(id, sehir, tarih, imsak, gunes, ogle, ikindi, aksam, yatsi, hicri_tarih) "
                     "VALUES (:id, :sehir, :tarih, :imsak, :gunes, :ogle, :ikindi, :aksam, :yatsi, :hicri_tarih)");
        insQ.bindValue(":id", idCounter++);
        insQ.bindValue(":sehir", selectedLocation);
        insQ.bindValue(":tarih", row[0]);
        insQ.bindValue(":imsak", row[1]);
        insQ.bindValue(":gunes", row[2]);
        insQ.bindValue(":ogle", row[3]);
        insQ.bindValue(":ikindi", row[4]);
        insQ.bindValue(":aksam", row[5]);
        insQ.bindValue(":yatsi", row[6]);
        insQ.bindValue(":hicri_tarih", row[7]);
        insQ.exec();
    }
    m_db.commit();

    hasLocationInDb = true;
    loadDailyTimes(selectedLocation);
    return true;
}
