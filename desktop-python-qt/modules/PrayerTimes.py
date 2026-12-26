# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

import datetime
import sqlite3
import threading
from PyQt5 import QtCore
from bs4 import BeautifulSoup

from modules.NetworkClient import NetworkClient
from modules.DiyanetCountries import DiyanetCountries


class PrayerTimes(threading.Thread):
    """Fetches, stores, and loads yearly prayer times from Diyanet and SQLite."""

    connection_error = None
    current_date = None
    times = None
    fajr = None
    sunrise = None
    dhuhr = None
    asr = None
    maghrib = None
    isha = None
    hijri_date = None
    country = None
    city = None
    selected_city = None
    db_city = None
    district = None
    link = None
    is_date_valid = None
    date_error = None
    db_location_matched = None
    db_location = None

    # Turkish month names returned by Diyanet HTML tables
    MONTHS = {
        "Ocak": "01", "Şubat": "02", "Mart": "03", "Nisan": "04",
        "Mayıs": "05", "Haziran": "06", "Temmuz": "07", "Ağustos": "08",
        "Eylül": "09", "Ekim": "10", "Kasım": "11", "Aralık": "12",
    }

    def __init__(self, app, city):
        super().__init__()
        self.app = app
        PrayerTimes.selected_city = city
        PrayerTimes.db_city = city
        self.diyanet_countries = DiyanetCountries()

    def check_connection(self, url):
        client = NetworkClient(url)
        client.start()
        client.join(3)
        return bool(client.hasConnection)

    def run(self):
        self.app.rlock.acquire()
        try:
            PrayerTimes.times = ""
            PrayerTimes.fajr = ""
            PrayerTimes.sunrise = ""
            PrayerTimes.dhuhr = ""
            PrayerTimes.asr = ""
            PrayerTimes.maghrib = ""
            PrayerTimes.isha = ""
            PrayerTimes.hijri_date = ""
            PrayerTimes.connection_error = False
            PrayerTimes.date_error = False
            PrayerTimes.db_location_matched = None

            self.fetch_monthly_times(retry=True)
        finally:
            self.app.rlock.release()

    @staticmethod
    def normalize_location(text):
        if not text:
            return ""
        return str(text).strip().replace("i", "İ").replace("ı", "I").upper()

    @staticmethod
    def normalize_date(text):
        parts = str(text or "").strip().split(".")
        if len(parts) == 3:
            return f"{parts[0].zfill(2)}.{parts[1].zfill(2)}.{parts[2]}"
        return str(text or "").strip()

    @staticmethod
    def _migrate_table(conn, cursor):
        """Rename legacy namazvakitleri table and ensure hicri column exists without data loss."""
        tables = {
            r[0] for r in cursor.execute(
                "SELECT name FROM sqlite_master WHERE type='table' AND name IN ('prayertimes', 'namazvakitleri')"
            ).fetchall()
        }
        if "prayertimes" not in tables and "namazvakitleri" in tables:
            cursor.execute("ALTER TABLE namazvakitleri RENAME TO prayertimes")
            conn.commit()
            tables.add("prayertimes")
        if "prayertimes" not in tables:
            return []
        cols = [r[1].lower() for r in cursor.execute("PRAGMA table_info(prayertimes)").fetchall()]
        if "hicri" not in cols:
            cursor.execute("ALTER TABLE prayertimes ADD COLUMN hicri TEXT DEFAULT ''")
            conn.commit()
            cols.append("hicri")
        return cols

    @staticmethod
    def _parse_row(row, has_id=None, hicri_idx=None):
        """Parse legacy (no id) and modern (with id) prayertimes rows, with optional hicri column."""
        offset = (1 if has_id else 0) if has_id is not None else (1 if len(row) >= 9 else 0)
        if len(row) < offset + 8:
            return None
        location = str(row[offset]).strip()
        date_str = PrayerTimes.normalize_date(row[offset + 1])
        times = [str(v).strip() for v in row[offset + 2:offset + 8]]
        hijri = str(row[hicri_idx] or "").strip() if hicri_idx is not None and len(row) > hicri_idx else ""
        return location, date_str, times, hijri

    @staticmethod
    def _set_times(times, hijri_date=""):
        PrayerTimes.times = times
        PrayerTimes.fajr = times[0]
        PrayerTimes.sunrise = times[1]
        PrayerTimes.dhuhr = times[2]
        PrayerTimes.asr = times[3]
        PrayerTimes.maghrib = times[4]
        PrayerTimes.isha = times[5]
        PrayerTimes.hijri_date = hijri_date or ""
        PrayerTimes.is_date_valid = True
        PrayerTimes.date_error = False

    def _get_db_path(self):
        return getattr(self.app, "database_file", None) or getattr(self.app, "veritabaniDosyasi", None)

    def fetch_monthly_times(self, retry=True):
        db_path = self._get_db_path()
        if not db_path or not QtCore.QFile.exists(db_path) or QtCore.QFile(db_path).size() == 0:
            if retry:
                self.save_monthly_times(self.get_region_type())
                self.fetch_monthly_times(retry=False)
            return

        target_date = self.normalize_date(self.current_date or datetime.date.today().strftime("%d.%m.%Y"))
        conn = None
        needs_update = False
        try:
            conn = sqlite3.connect(db_path)
            cursor = conn.cursor()
            cols = self._migrate_table(conn, cursor)
            has_id = bool(cols and cols[0] == "id")
            hicri_idx = cols.index("hicri") if "hicri" in cols else None
            cursor.execute("SELECT * FROM prayertimes")
            rows = [
                parsed
                for r in cursor.fetchall()
                if (parsed := self._parse_row(r, has_id=has_id, hicri_idx=hicri_idx)) is not None
            ]

            if not rows:
                needs_update = True
            else:
                location = rows[0][0]
                PrayerTimes.db_location = location
                selected_norm = self.normalize_location(PrayerTimes.selected_city)
                location_matches = (not selected_norm) or (self.normalize_location(location) == selected_norm)
                today_row = next(((t, h) for _, d, t, h in rows if d == target_date), None)

                if location_matches:
                    PrayerTimes.db_location_matched = True
                    if today_row:
                        if not today_row[1] and retry and PrayerTimes.link:
                            needs_update = True
                        else:
                            self._set_times(*today_row)
                    else:
                        PrayerTimes.is_date_valid = False
                        if retry:
                            needs_update = True
                        elif not PrayerTimes.connection_error:
                            PrayerTimes.date_error = True
                else:
                    if retry:
                        PrayerTimes.db_location_matched = False
                        needs_update = True
                    elif today_row:
                        # Fallback to local DB times when offline
                        self._set_times(*today_row)
                        PrayerTimes.db_location_matched = True
                    else:
                        PrayerTimes.is_date_valid = False
                        PrayerTimes.db_location_matched = True if PrayerTimes.connection_error else False
        except sqlite3.OperationalError:
            needs_update = True
        finally:
            if conn:
                conn.close()

        if needs_update and retry:
            self.save_monthly_times(self.get_region_type())
            self.fetch_monthly_times(retry=False)

    def get_region_type(self):
        return "İlçe" if PrayerTimes.country in ("TÜRKİYE", 2) else "Şehir"

    def _parse_gregorian_date(self, text):
        try:
            parts = text.strip().split()
            if len(parts) >= 3 and parts[1] in self.MONTHS:
                day = int(parts[0])
                month = int(self.MONTHS[parts[1]])
                year = int(parts[2])
                return datetime.date(year, month, day)
        except Exception:
            pass
        return None

    @staticmethod
    def _parse_stored_date(date_str):
        text = str(date_str or "").strip()
        for fmt in ("%d.%m.%Y", "%Y-%m-%d"):
            try:
                return datetime.datetime.strptime(text, fmt).date()
            except ValueError:
                continue
        return None

    def save_monthly_times(self, region_type=None):
        url = DiyanetCountries.BASE_URL
        try:
            if (PrayerTimes.country is not None) and (PrayerTimes.city is not None) and PrayerTimes.link:
                if self.check_connection(url):
                    PrayerTimes.connection_error = False
                    db_path = self._get_db_path()

                    full_url = url + PrayerTimes.link
                    response = NetworkClient.session.get(full_url, timeout=15)
                    response.encoding = "utf-8"
                    soup = BeautifulSoup(response.text, "html.parser")
                    tables = soup.find_all("table", class_="vakit-table")
                    if not tables:
                        return

                    # Merge all tables (weekly + monthly + yearly) so year-end transitions keep remaining days
                    fetched_rows = {}
                    for table in tables:
                        for item in table.find_all("tr")[1:]:
                            cells = [td.get_text(strip=True) for td in item.find_all("td")]
                            if len(cells) >= 8:
                                parsed_date = self._parse_gregorian_date(cells[0])
                                hijri_str = " ".join(cells[1].split())
                                times = tuple(cells[2:8])
                            elif len(cells) == 7:
                                parsed_date = self._parse_gregorian_date(cells[0])
                                hijri_str = ""
                                times = tuple(cells[1:7])
                            else:
                                continue

                            if parsed_date is None:
                                continue
                            existing = fetched_rows.get(parsed_date)
                            if existing is None or (not existing[6] and hijri_str):
                                fetched_rows[parsed_date] = (*times, hijri_str)

                    if fetched_rows:
                        conn = sqlite3.connect(db_path)
                        try:
                            cursor = conn.cursor()
                            merged_rows = {}
                            target_city = str(self.db_city)
                            target_norm = self.normalize_location(target_city)

                            # Preserve existing dates for the same location so past months are not wiped
                            try:
                                cols = self._migrate_table(conn, cursor)
                                if cols:
                                    has_id = cols[0] == "id"
                                    hicri_idx = cols.index("hicri") if "hicri" in cols else None
                                    for raw_row in cursor.execute("SELECT * FROM prayertimes").fetchall():
                                        parsed = self._parse_row(raw_row, has_id=has_id, hicri_idx=hicri_idx)
                                        if not parsed:
                                            continue
                                        loc, d_str, t_vals, h_val = parsed
                                        if self.normalize_location(loc) != target_norm:
                                            merged_rows.clear()
                                            break
                                        d_obj = self._parse_stored_date(d_str)
                                        if d_obj is not None:
                                            merged_rows[d_obj] = (*t_vals, h_val)
                            except sqlite3.OperationalError:
                                merged_rows.clear()

                            merged_rows.update(fetched_rows)

                            cursor.execute("DROP TABLE IF EXISTS namazvakitleri")
                            cursor.execute("DROP TABLE IF EXISTS prayertimes")
                            cursor.execute(
                                "CREATE TABLE prayertimes ("
                                "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                                "sehir TEXT, tarih TEXT, imsak TEXT, gunes TEXT, "
                                "ogle TEXT, ikindi TEXT, aksam TEXT, yatsi TEXT, hicri TEXT)"
                            )

                            for d_obj in sorted(merged_rows):
                                fajr, sunrise, dhuhr, asr, maghrib, isha, hijri_str = merged_rows[d_obj]
                                cursor.execute(
                                    "INSERT INTO prayertimes (sehir, tarih, imsak, gunes, ogle, ikindi, aksam, yatsi, hicri) "
                                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                                    (target_city, d_obj.strftime("%d.%m.%Y"), fajr, sunrise, dhuhr, asr, maghrib, isha, hijri_str),
                                )

                            conn.commit()
                            PrayerTimes.date_error = False
                        finally:
                            conn.close()
                else:
                    PrayerTimes.connection_error = True
            else:
                PrayerTimes.connection_error = True
        except Exception as exc:
            PrayerTimes.connection_error = True
            print("Error while saving prayer times:", exc)


# Backward compatibility alias
Vakitler = PrayerTimes
