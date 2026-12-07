#include "PrayerTimes.h"
#include "HttpClient.h"
#include "DiyanetCountries.h"
#include <QSqlQuery>
#include <QSqlError>
#include <QSqlRecord>
#include <QFile>
#include <QRegularExpression>
#include <QVector>

Vakitler::Vakitler(const QString& dbYolu, QObject* parent)
    : QObject(parent), m_dbYolu(dbYolu) {
    veritabaniHazirla();
}

Vakitler::~Vakitler() {
    if (m_db.isOpen()) {
        m_db.close();
    }
}

bool Vakitler::veritabaniHazirla() {
    if (QSqlDatabase::contains("PyVakitciConnection")) {
        m_db = QSqlDatabase::database("PyVakitciConnection");
        if (m_db.databaseName() != m_dbYolu) {
            m_db.close();
            m_db.setDatabaseName(m_dbYolu);
        }
    } else {
        m_db = QSqlDatabase::addDatabase("QSQLITE", "PyVakitciConnection");
        m_db.setDatabaseName(m_dbYolu);
    }

    if (!m_db.isOpen()) {
        if (!m_db.open()) {
            return false;
        }
    }

    QSqlQuery q(m_db);
    auto tabloVarMi = [&m_db = m_db](const QString& ad) {
        QSqlQuery tq(m_db);
        tq.prepare("SELECT 1 FROM sqlite_master WHERE type='table' AND name=:ad LIMIT 1");
        tq.bindValue(":ad", ad);
        return tq.exec() && tq.next();
    };
    if (!tabloVarMi("prayertimes") && tabloVarMi("namazvakitleri")) {
        q.exec("ALTER TABLE namazvakitleri RENAME TO prayertimes");
    }
    q.exec("CREATE TABLE IF NOT EXISTS prayertimes ("
           "id INTEGER PRIMARY KEY AUTOINCREMENT, sehir TEXT, tarih TEXT, "
           "imsak TEXT, gunes TEXT, ogle TEXT, "
           "ikindi TEXT, aksam TEXT, yatsi TEXT)");
    return true;
}

QMap<QString, QString> Vakitler::asMap() const {
    return {
        {"imsak", imsak},
        {"gunes", gunes},
        {"ogle", ogle},
        {"ikindi", ikindi},
        {"aksam", aksam},
        {"yatsi", yatsi}
    };
}

static QString yerAdiNormalize(const QString& ad) {
    QString s = ad.trimmed();
    s.replace(QChar(0x0130), QLatin1Char('i'));
    s.replace(QLatin1Char('I'), QChar(0x0131));
    return s.toLower();
}

QString Vakitler::miladiTarihiFormatla(const QString& tarihStr) {
    static const QMap<QString, QString> aylar = {
        {"Ocak", "01"}, {"Şubat", "02"}, {"Mart", "03"}, {"Nisan", "04"},
        {"Mayıs", "05"}, {"Haziran", "06"}, {"Temmuz", "07"}, {"Ağustos", "08"},
        {"Eylül", "09"}, {"Ekim", "10"}, {"Kasım", "11"}, {"Aralık", "12"}
    };
    QString temiz = tarihStr.trimmed();
    QStringList veri = temiz.split(QRegularExpression("\\s+"));
    if (veri.size() >= 3 && aylar.contains(veri[1])) {
        int gunInt = veri[0].toInt();
        QString gun = QString("%1").arg(gunInt, 2, 10, QChar('0'));
        QString ay = aylar[veri[1]];
        QString yil = veri[2];
        return QString("%1.%2.%3").arg(gun, ay, yil);
    }
    for (const char* fmt : {"dd.MM.yyyy", "d.M.yyyy", "yyyy-MM-dd"}) {
        QDate parsed = QDate::fromString(temiz, fmt);
        if (parsed.isValid()) {
            return parsed.toString("dd.MM.yyyy");
        }
    }
    return QString();
}

bool Vakitler::gunlukVakitleriYukle(const QString& seciliYer, const QDate& tarih, bool yerZorunlu) {
    if (!m_db.isOpen() && !veritabaniHazirla()) return false;

    veritabanindakiYerBilgisi = true;
    tarihHatasi = false;
    kayitliSehir.clear();

    // Hem 9 sütunlu C++ (id, sehir, tarih, ...) hem 8 sütunlu Python (Şehir, Tarih, ...) şemasını destekle
    QSqlQuery qAll(m_db);
    if (!qAll.exec("SELECT * FROM prayertimes")) {
        veritabanindakiYerBilgisi = false;
        return false;
    }

    int colCount = qAll.record().count();
    if (colCount < 8) {
        veritabanindakiYerBilgisi = false;
        return false;
    }
    int colOffset = (colCount >= 9) ? 1 : 0;

    QString bugunStr = tarih.toString("dd.MM.yyyy");
    QString bugunShort = tarih.toString("d.M.yyyy");
    QString bugunIso = tarih.toString("yyyy-MM-dd");
    bool satirVar = false;

    while (qAll.next()) {
        QString satirSehir = qAll.value(colOffset).toString().trimmed();
        if (!satirVar) {
            satirVar = true;
            kayitliSehir = satirSehir;
            if (!seciliYer.isEmpty() && yerAdiNormalize(kayitliSehir) != yerAdiNormalize(seciliYer)) {
                veritabanindakiYerBilgisi = false;
                if (yerZorunlu) {
                    return false;
                }
            }
        }

        QString satirTarih = qAll.value(colOffset + 1).toString().trimmed();
        if (satirTarih == bugunStr || satirTarih == bugunShort || satirTarih == bugunIso ||
            miladiTarihiFormatla(satirTarih) == bugunStr) {
            if (!satirSehir.isEmpty()) kayitliSehir = satirSehir;
            imsak = qAll.value(colOffset + 2).toString().trimmed();
            gunes = qAll.value(colOffset + 3).toString().trimmed();
            ogle = qAll.value(colOffset + 4).toString().trimmed();
            ikindi = qAll.value(colOffset + 5).toString().trimmed();
            aksam = qAll.value(colOffset + 6).toString().trimmed();
            yatsi = qAll.value(colOffset + 7).toString().trimmed();
            emit vakitlerGuncellendi();
            return true;
        }
    }

    if (!satirVar) {
        veritabanindakiYerBilgisi = false;
        return false;
    }

    tarihHatasi = true;
    return false;
}

bool Vakitler::diyanetAylikVakitleriKaydet(const QString& seciliYer, const QString& link) {
    if (link.isEmpty() || seciliYer.isEmpty()) {
        return false;
    }

    QString url = DiyanetUlkeler::BASE_URL + link;
    bool ok = false;
    QByteArray raw = HttpClient::get(url, 10000, &ok);
    if (!ok || raw.isEmpty()) {
        return false;
    }

    QString html = QString::fromUtf8(raw);

    // Diyanet sayfasında 1. vakit-table haftalık (7 gün), 2. vakit-table aylık (30 gün) tablodur
    int tblIdx = html.indexOf("vakit-table");
    if (tblIdx >= 0) {
        int secondIdx = html.indexOf("vakit-table", tblIdx + 11);
        if (secondIdx >= 0) {
            tblIdx = secondIdx;
        }
        int endTbl = html.indexOf("</table>", tblIdx);
        if (endTbl > tblIdx) {
            html = html.mid(tblIdx, endTbl - tblIdx);
        }
    }

    static const QRegularExpression trRe("<tr[^>]*>(.*?)</tr>", QRegularExpression::DotMatchesEverythingOption);
    static const QRegularExpression tdRe("<td[^>]*>(.*?)</td>", QRegularExpression::DotMatchesEverythingOption);

    QVector<QStringList> satirlar;
    auto matchIt = trRe.globalMatch(html);
    while (matchIt.hasNext()) {
        auto m = matchIt.next();
        QString trContent = m.captured(1);
        auto tdIt = tdRe.globalMatch(trContent);
        QStringList hucreler;
        while (tdIt.hasNext()) {
            QString c = tdIt.next().captured(1);
            c.remove(QRegularExpression("<[^>]*>"));
            hucreler.append(c.trimmed());
        }

        // Diyanet tablosu: [0] Miladi Tarih, [1] Hicri Tarih, [2] İmsak, [3] Güneş, [4] Öğle, [5] İkindi, [6] Akşam, [7] Yatsı
        if (hucreler.size() >= 8) {
            QString formatliTarih = miladiTarihiFormatla(hucreler[0]);
            if (!formatliTarih.isEmpty()) {
                satirlar.append({formatliTarih, hucreler[2], hucreler[3], hucreler[4], hucreler[5], hucreler[6], hucreler[7]});
            }
        } else if (hucreler.size() == 7) {
            QString formatliTarih = miladiTarihiFormatla(hucreler[0]);
            if (!formatliTarih.isEmpty()) {
                satirlar.append({formatliTarih, hucreler[1], hucreler[2], hucreler[3], hucreler[4], hucreler[5], hucreler[6]});
            }
        }
    }

    if (satirlar.isEmpty()) {
        return false;
    }

    if (!m_db.isOpen() && !veritabaniHazirla()) return false;

    m_db.transaction();
    QSqlQuery dropQ(m_db);
    dropQ.exec("DROP TABLE IF EXISTS prayertimes");
    dropQ.exec("DROP TABLE IF EXISTS namazvakitleri");
    dropQ.exec("CREATE TABLE IF NOT EXISTS prayertimes ("
               "id INTEGER PRIMARY KEY AUTOINCREMENT, sehir TEXT, tarih TEXT, "
               "imsak TEXT, gunes TEXT, ogle TEXT, "
               "ikindi TEXT, aksam TEXT, yatsi TEXT)");

    int idCounter = 1;
    for (const QStringList& s : satirlar) {
        QSqlQuery insQ(m_db);
        insQ.prepare("INSERT INTO prayertimes VALUES (:id, :sehir, :tarih, :imsak, :gunes, :ogle, :ikindi, :aksam, :yatsi)");
        insQ.bindValue(":id", idCounter++);
        insQ.bindValue(":sehir", seciliYer);
        insQ.bindValue(":tarih", s[0]);
        insQ.bindValue(":imsak", s[1]);
        insQ.bindValue(":gunes", s[2]);
        insQ.bindValue(":ogle", s[3]);
        insQ.bindValue(":ikindi", s[4]);
        insQ.bindValue(":aksam", s[5]);
        insQ.bindValue(":yatsi", s[6]);
        insQ.exec();
    }
    m_db.commit();

    veritabanindakiYerBilgisi = true;
    gunlukVakitleriYukle(seciliYer);
    return true;
}
