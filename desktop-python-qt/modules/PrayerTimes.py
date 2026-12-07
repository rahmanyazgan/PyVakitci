# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

import datetime, re, requests, sqlite3, threading
from PyQt5 import QtGui, QtCore, QtWidgets
from bs4 import BeautifulSoup

from modules.NetworkClient import NetworkClient, SiteyeBaglan
from modules.DiyanetCountries import DiyanetCountries, DiyanetUlkeler

class Vakitler(threading.Thread):
    baglantiSorunu = None
    simdikiTarih = None
    saatler = None
    imsak = None
    gunes = None
    ogle = None
    ikindi = None
    aksam = None
    yatsi = None
    ulke = None
    sehir = None
    seciliSehir = None
    ilce = None
    link = None
    tarihDogrumu = None
    tarihHatasi = None
    veritabanindakiYerBilgisi = None
    veritabanindakiYer = None

    AYLAR = {
        "Ocak": "01", "Şubat": "02", "Mart": "03", "Nisan": "04",
        "Mayıs": "05", "Haziran": "06", "Temmuz": "07", "Ağustos": "08",
        "Eylül": "09", "Ekim": "10", "Kasım": "11", "Aralık": "12"
    }

    def __init__(self, sinif, sehir):
        threading.Thread.__init__(self)
        
        self.pyvakitci = sinif
        Vakitler.seciliSehir = sehir
        Vakitler.veritabaniSehir = sehir
        self.diyanetUlkeler = DiyanetUlkeler()
        
    def siteyeBaglantiVarMi(self, url):
        siteyeBaglan = SiteyeBaglan(url)
        siteyeBaglan.start()
        siteyeBaglan.join(3)
        
        if siteyeBaglan.baglantiVarmi:
            return True
        else:
            return False

    def run(self):
        self.pyvakitci.rlock.acquire()
        try:
            Vakitler.saatler = ""
            Vakitler.imsak = ""
            Vakitler.gunes = ""
            Vakitler.ogle = ""
            Vakitler.ikindi = ""
            Vakitler.aksam = ""
            Vakitler.yatsi = ""
            Vakitler.baglantiSorunu = False
            Vakitler.tarihHatasi = False
            Vakitler.veritabanindakiYerBilgisi = None

            self.diyanetAylikVakitleriAl(yenidenDene=True)
        finally:
            self.pyvakitci.rlock.release()

    @staticmethod
    def _yerNormalize(metin):
        if not metin:
            return ""
        return str(metin).strip().replace("i", "İ").replace("ı", "I").upper()

    @staticmethod
    def _tarihNormalize(metin):
        parcalar = str(metin or "").strip().split(".")
        if len(parcalar) == 3:
            return "{}.{}.{}".format(parcalar[0].zfill(2), parcalar[1].zfill(2), parcalar[2])
        return str(metin or "").strip()

    @staticmethod
    def _tabloyuGecir(connect, cursor):
        """Eski namazvakitleri tablosunu veri kaybetmeden prayertimes adına taşır."""
        tablolar = {
            r[0] for r in cursor.execute(
                "SELECT name FROM sqlite_master WHERE type='table' AND name IN ('prayertimes', 'namazvakitleri')"
            ).fetchall()
        }
        if "prayertimes" not in tablolar and "namazvakitleri" in tablolar:
            cursor.execute("ALTER TABLE namazvakitleri RENAME TO prayertimes")
            connect.commit()

    @staticmethod
    def _satiriCozumle(satir):
        """8 sütunlu (eski Python) ve 9 sütunlu (standart id'li) prayertimes satırlarını çözümler."""
        offset = 1 if len(satir) >= 9 else 0
        if len(satir) < offset + 8:
            return None
        yer = str(satir[offset]).strip()
        tarih = Vakitler._tarihNormalize(satir[offset + 1])
        vakitler = [str(v).strip() for v in satir[offset + 2 : offset + 8]]
        return yer, tarih, vakitler

    @staticmethod
    def _vakitleriAta(vakitler):
        Vakitler.saatler = vakitler
        Vakitler.imsak = vakitler[0]
        Vakitler.gunes = vakitler[1]
        Vakitler.ogle = vakitler[2]
        Vakitler.ikindi = vakitler[3]
        Vakitler.aksam = vakitler[4]
        Vakitler.yatsi = vakitler[5]
        Vakitler.tarihDogrumu = True
        Vakitler.tarihHatasi = False

    def diyanetAylikVakitleriAl(self, yenidenDene=True):
        veritabaniYolu = self.pyvakitci.veritabaniDosyasi
        if not veritabaniYolu or not QtCore.QFile.exists(veritabaniYolu) or QtCore.QFile(veritabaniYolu).size() == 0:
            if yenidenDene:
                self.diyanetAylikVakitleriKaydet(self.ilceSehirKontrolu())
                self.diyanetAylikVakitleriAl(yenidenDene=False)
            return

        hedefTarih = self._tarihNormalize(self.simdikiTarih or datetime.date.today().strftime("%d.%m.%Y"))
        connect = None
        guncellemeGerekli = False
        try:
            connect = sqlite3.connect(veritabaniYolu)
            cursor = connect.cursor()
            self._tabloyuGecir(connect, cursor)
            cursor.execute("SELECT * FROM prayertimes")
            satirlar = [cozum for s in cursor.fetchall() if (cozum := self._satiriCozumle(s)) is not None]

            if not satirlar:
                guncellemeGerekli = True
            else:
                yerBilgisi = satirlar[0][0]
                Vakitler.veritabanindakiYer = yerBilgisi
                seciliNorm = self._yerNormalize(Vakitler.seciliSehir)
                yerEslesiyor = (not seciliNorm) or (self._yerNormalize(yerBilgisi) == seciliNorm)
                bugunVakitleri = next((v for _, t, v in satirlar if t == hedefTarih), None)

                if yerEslesiyor:
                    Vakitler.veritabanindakiYerBilgisi = True
                    if bugunVakitleri:
                        self._vakitleriAta(bugunVakitleri)
                    else:
                        Vakitler.tarihDogrumu = False
                        if yenidenDene:
                            guncellemeGerekli = True
                        elif not Vakitler.baglantiSorunu:
                            Vakitler.tarihHatasi = True
                else:
                    if yenidenDene:
                        Vakitler.veritabanindakiYerBilgisi = False
                        guncellemeGerekli = True
                    elif bugunVakitleri:
                        # Çevrimdışıysa yerel veritabanındaki bugünün vakitlerini yedek olarak kullan
                        self._vakitleriAta(bugunVakitleri)
                        Vakitler.veritabanindakiYerBilgisi = True
                    else:
                        Vakitler.tarihDogrumu = False
                        Vakitler.veritabanindakiYerBilgisi = True if Vakitler.baglantiSorunu else False
        except sqlite3.OperationalError:
            guncellemeGerekli = True
        finally:
            if connect:
                connect.close()

        if guncellemeGerekli and yenidenDene:
            self.diyanetAylikVakitleriKaydet(self.ilceSehirKontrolu())
            self.diyanetAylikVakitleriAl(yenidenDene=False)

    def ilceSehirKontrolu(self):
        if Vakitler.ulke in ("TÜRKİYE", 2):
            return "İlçe"
        else:
            return "Şehir"

    def _miladiTarihiCozumle(self, metin, varsayilanTarih):
        try:
            parcalar = metin.strip().split()
            if len(parcalar) >= 3 and parcalar[1] in self.AYLAR:
                gun = parcalar[0].zfill(2)
                ay = self.AYLAR[parcalar[1]]
                yil = parcalar[2]
                return "{}.{}.{}".format(gun, ay, yil)
        except Exception:
            pass
        return varsayilanTarih.date().strftime('%d.%m.%Y')

    def diyanetAylikVakitleriKaydet(self, ilceSehir):
        url = DiyanetUlkeler.BASE_URL
        
        try:
            if (Vakitler.ulke is not None) and (Vakitler.sehir is not None) and Vakitler.link:
                if self.siteyeBaglantiVarMi(url):
                    Vakitler.baglantiSorunu = False
                    veritabaniYolu = self.pyvakitci.veritabaniDosyasi

                    tamUrl = url + Vakitler.link
                    response = SiteyeBaglan.session.get(tamUrl, timeout=15)
                    response.encoding = "utf-8"
                    soup = BeautifulSoup(response.text, "html.parser")
                    table = soup.find_all("table", class_="vakit-table")
                    if not table:
                        return

                    hedefTablo = table[1] if len(table) > 1 else table[0]
                    aylik_vakitler = hedefTablo.find_all("tr")

                    if len(aylik_vakitler) > 1:
                        aylik_vakitler = aylik_vakitler[1:]

                        connect = sqlite3.connect(veritabaniYolu)
                        try:
                            cursor = connect.cursor()
                            cursor.execute("DROP TABLE IF EXISTS namazvakitleri")
                            cursor.execute("DROP TABLE IF EXISTS prayertimes")
                            cursor.execute(
                                "CREATE TABLE prayertimes ("
                                "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                                "sehir TEXT, tarih TEXT, imsak TEXT, gunes TEXT, "
                                "ogle TEXT, ikindi TEXT, aksam TEXT, yatsi TEXT)"
                            )

                            temp_date = datetime.datetime.now()

                            for item in aylik_vakitler:
                                hucreler = [td.get_text(strip=True) for td in item.find_all("td")]
                                if len(hucreler) >= 8:
                                    tarih = self._miladiTarihiCozumle(hucreler[0], temp_date)
                                    imsak, gunes, ogle, ikindi, aksam, yatsi = hucreler[2:8]
                                elif len(hucreler) == 7:
                                    tarih = self._miladiTarihiCozumle(hucreler[0], temp_date)
                                    imsak, gunes, ogle, ikindi, aksam, yatsi = hucreler[1:7]
                                else:
                                    continue

                                cursor.execute(
                                    "INSERT INTO prayertimes (sehir, tarih, imsak, gunes, ogle, ikindi, aksam, yatsi) "
                                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                                    (str(self.veritabaniSehir), tarih, imsak, gunes, ogle, ikindi, aksam, yatsi)
                                )
                                temp_date = temp_date + datetime.timedelta(days=1)

                            connect.commit()
                            Vakitler.tarihHatasi = False
                        finally:
                            connect.close()
                else:
                    Vakitler.baglantiSorunu = True
            else:
                Vakitler.baglantiSorunu = True
        except Exception as e:
            Vakitler.baglantiSorunu = True
            print("Error while saving prayer times:", e)

# Backward compatibility alias
PrayerTimes = Vakitler