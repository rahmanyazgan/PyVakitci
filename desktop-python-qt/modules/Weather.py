# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

import datetime
import json
import math
import os
import sqlite3
import urllib.parse
import urllib.request
from PyQt5 import QtCore, QtGui, QtWidgets
from modules.Localization import tr, day_name, weather_description

WMO_CONDITIONS = {
    0: ("Açık", "sunny"),
    1: ("Az Bulutlu", "mostly_clear"),
    2: ("Parçalı Bulutlu", "partly_cloudy"),
    3: ("Çok Bulutlu", "cloudy"),
    45: ("Sisli", "foggy"),
    48: ("Kırağılı Sis", "foggy"),
    51: ("Hafif Çisenti", "rainy"),
    53: ("Çisenti", "rainy"),
    55: ("Yoğun Çisenti", "rainy"),
    56: ("Dondurucu Çisenti", "rainy"),
    57: ("Yoğun Dondurucu Çisenti", "rainy"),
    61: ("Hafif Yağmurlu", "rainy"),
    63: ("Yağmurlu", "rainy"),
    65: ("Şiddetli Yağmurlu", "showers"),
    66: ("Dondurucu Yağmur", "showers"),
    67: ("Şiddetli Dondurucu Yağmur", "showers"),
    71: ("Hafif Kar Yağışlı", "snowy"),
    73: ("Kar Yağışlı", "snowy"),
    75: ("Yoğun Kar Yağışlı", "snowy"),
    77: ("Kar Taneleri", "snowy"),
    80: ("Hafif Sağanak", "showers"),
    81: ("Sağanak Yağışlı", "showers"),
    82: ("Şiddetli Sağanak", "showers"),
    85: ("Hafif Kar Sağanağı", "snowy"),
    86: ("Yoğun Kar Sağanağı", "snowy"),
    95: ("Gök Gürültülü Fırtına", "storm"),
    96: ("Dolu ve Fırtına", "storm"),
    99: ("Şiddetli Dolu Fırtınası", "storm"),
}

WEEKDAY_NAMES = ["Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar"]

# Fallback coordinate table for Turkey's 81 provinces
TR_PROVINCE_COORDS = {
    "ADANA": (37.0000, 35.3213), "ADIYAMAN": (37.7648, 38.2786), "AFYONKARAHİSAR": (38.7507, 30.5567),
    "AĞRI": (39.7191, 43.0503), "AMASYA": (40.6499, 35.8353), "ANKARA": (39.9208, 32.8541),
    "ANTALYA": (36.8841, 30.7056), "ARTVİN": (41.1828, 41.8183), "AYDIN": (37.8560, 27.8416),
    "BALIKESİR": (39.6484, 27.8826), "BİLECİK": (40.1451, 29.9799), "BİNGÖL": (38.8854, 40.4980),
    "BİTLİS": (38.4006, 42.1095), "BOLU": (40.7392, 31.6089), "BURDUR": (37.7203, 30.2908),
    "BURSA": (40.1885, 29.0610), "ÇANAKKALE": (40.1553, 26.4142), "ÇANKIRI": (40.6013, 33.6134),
    "ÇORUM": (40.5506, 34.9556), "DENİZLİ": (37.7765, 29.0864), "DİYARBAKIR": (37.9144, 40.2306),
    "EDİRNE": (41.6818, 26.5623), "ELAZIĞ": (38.6810, 39.2264), "ERZİNCAN": (39.7500, 39.5000),
    "ERZURUM": (39.9000, 41.2700), "ESKİŞEHİR": (39.7767, 30.5206), "GAZİANTEP": (37.0662, 37.3833),
    "GİRESUN": (40.9128, 38.3895), "GÜMÜŞHANE": (40.4386, 39.5086), "HAKKARİ": (37.5833, 43.7333),
    "HATAY": (36.2021, 36.1606), "ISPARTA": (37.7648, 30.5566), "MERSİN": (36.8121, 34.6415),
    "İSTANBUL": (41.0082, 28.9784), "İZMİR": (38.4237, 27.1428), "KARS": (40.6013, 43.0975),
    "KASTAMONU": (41.3887, 33.7827), "KAYSERİ": (38.7312, 35.4787), "KIRKLARELİ": (41.7333, 27.2167),
    "KIRŞEHİR": (39.1425, 34.1709), "KOCAELİ": (40.8533, 29.8815), "KONYA": (37.8667, 32.4833),
    "KÜTAHYA": (39.4167, 29.9833), "MALATYA": (38.3552, 38.3095), "MANİSA": (38.6191, 27.4289),
    "KAHRAMANMARAŞ": (37.5858, 36.9371), "MARDİN": (37.3212, 40.7245), "MUĞLA": (37.2153, 28.3636),
    "MUŞ": (38.9462, 41.7539), "NEVŞEHİR": (38.6939, 34.6857), "NİĞDE": (37.9667, 34.6833),
    "ORDU": (40.9839, 37.8764), "RİZE": (41.0201, 40.5234), "SAKARYA": (40.7569, 30.3783),
    "SAMSUN": (41.2867, 36.3300), "SİİRT": (37.9333, 41.9500), "SİNOP": (42.0231, 35.1531),
    "SİVAS": (39.7477, 37.0179), "TEKİRDAĞ": (40.9833, 27.5167), "TOKAT": (40.3167, 36.5500),
    "TRABZON": (41.0027, 39.7168), "TUNCELİ": (39.1079, 39.5401), "ŞANLIURFA": (37.1591, 38.7969),
    "UŞAK": (38.6823, 29.4082), "VAN": (38.4891, 43.4089), "YOZGAT": (39.8181, 34.8147),
    "ZONGULDAK": (41.4564, 31.7987), "AKSARAY": (38.3687, 34.0370), "BAYBURT": (40.2552, 40.2249),
    "KARAMAN": (37.1759, 33.2287), "KIRIKKALE": (39.8468, 33.5153), "BATMAN": (37.8812, 41.1351),
    "ŞIRNAK": (37.4187, 42.4918), "BARTIN": (41.6344, 32.3375), "ARDAHAN": (41.1105, 42.7022),
    "IĞDIR": (39.9167, 44.0333), "YALOVA": (40.6500, 29.2667), "KARABÜK": (41.2061, 32.6204),
    "KİLİS": (36.7184, 37.1212), "OSMANİYE": (37.0742, 36.2478), "DÜZCE": (40.8438, 31.1565),
}

WEATHER_TABLE_SQL = """
CREATE TABLE IF NOT EXISTS weather (
    location_key TEXT PRIMARY KEY,
    city TEXT,
    district TEXT,
    fetched_date TEXT,
    temperature REAL,
    apparent_temperature REAL,
    humidity INTEGER,
    wind_speed REAL,
    weather_code INTEGER
)
"""

WEATHER_FORECAST_TABLE_SQL = """
CREATE TABLE IF NOT EXISTS weather_forecast (
    location_key TEXT NOT NULL,
    date TEXT NOT NULL,
    day_name TEXT,
    weather_code INTEGER,
    min_temp REAL,
    max_temp REAL,
    wind_speed REAL,
    precipitation_prob INTEGER DEFAULT 0,
    PRIMARY KEY (location_key, date),
    FOREIGN KEY (location_key) REFERENCES weather(location_key) ON DELETE CASCADE
)
"""


def _normalize_text(text):
    return str(text or "").strip().replace("İ", "i").replace("I", "ı").lower()


def _location_key(city, district):
    return f"{_normalize_text(city)}|{_normalize_text(district)}"


def get_weather_db_path(cache_dir=None):
    base_dir = cache_dir or os.path.join(QtCore.QDir.homePath(), ".PyVakitci-1.8")
    new_db = os.path.join(base_dir, "pyvakitci.db")
    legacy_db = os.path.join(base_dir, "diyanet.db")
    if not os.path.exists(new_db) and os.path.exists(legacy_db):
        try:
            os.replace(legacy_db, new_db)
        except OSError:
            pass
    return new_db


def save_weather_cache(result, country, city, district, cache_dir=None):
    db_path = get_weather_db_path(cache_dir)
    conn = None
    try:
        os.makedirs(os.path.dirname(db_path), exist_ok=True)
        conn = sqlite3.connect(db_path)
        conn.execute("PRAGMA foreign_keys = ON")
        with conn:
            conn.execute("DROP TABLE IF EXISTS hava_durumu")
            conn.execute(WEATHER_TABLE_SQL)
            conn.execute(WEATHER_FORECAST_TABLE_SQL)

            loc_key = _location_key(city, district)
            date_part = result.get("updated_date") or datetime.date.today().isoformat()
            time_part = result.get("updated_time") or datetime.datetime.now().strftime("%H:%M")
            fetched_date = f"{date_part} {time_part}".strip()

            conn.execute(
                """
                INSERT OR REPLACE INTO weather
                (location_key, city, district, fetched_date, temperature, apparent_temperature, humidity, wind_speed, weather_code)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    loc_key,
                    str(city or ""),
                    str(district or ""),
                    fetched_date,
                    float(result.get("temp", 0)),
                    float(result.get("feels_like", 0)),
                    int(result.get("humidity", 0)),
                    float(result.get("wind", 0)),
                    int(result.get("wcode", 0)),
                ),
            )
            conn.execute("DELETE FROM weather_forecast WHERE location_key = ?", (loc_key,))
            forecast_rows = [
                (
                    loc_key,
                    str(day.get("date", "")),
                    str(day.get("day", "")),
                    int(day.get("wcode", 0)),
                    float(day.get("min", 0)),
                    float(day.get("max", 0)),
                    float(day.get("wind", 0)),
                    int(day.get("precip", 0)),
                )
                for day in (result.get("daily") or [])
                if day.get("date")
            ]
            conn.executemany(
                """
                INSERT OR REPLACE INTO weather_forecast
                (location_key, date, day_name, weather_code, min_temp, max_temp, wind_speed, precipitation_prob)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                forecast_rows,
            )
    except Exception:
        pass
    finally:
        if conn:
            conn.close()


def load_weather_cache(country, city, district, cache_dir=None, today=None):
    db_path = get_weather_db_path(cache_dir)
    if not os.path.exists(db_path):
        return None

    today_dt = today or datetime.date.today()
    today_iso = today_dt.isoformat()

    conn = None
    row = None
    forecast_rows = []
    try:
        conn = sqlite3.connect(db_path)
        cur = conn.cursor()
        cur.execute("DROP TABLE IF EXISTS hava_durumu")
        loc_key = _location_key(city, district)
        cur.execute(
            "SELECT location_key, city, district, fetched_date, temperature, apparent_temperature, humidity, wind_speed, weather_code "
            "FROM weather WHERE location_key = ?",
            (loc_key,),
        )
        row = cur.fetchone()

        if row is None:
            cur.execute(
                "SELECT location_key, city, district, fetched_date, temperature, apparent_temperature, humidity, wind_speed, weather_code "
                "FROM weather ORDER BY fetched_date DESC"
            )
            all_rows = cur.fetchall()
            district_norm = _normalize_text(district)
            city_norm = _normalize_text(city)
            for candidate in all_rows:
                if district_norm and _normalize_text(candidate[2]) == district_norm:
                    row = candidate
                    break
                if city_norm and _normalize_text(candidate[1]) == city_norm:
                    row = candidate
                    break
            if row is None and not (city_norm or district_norm) and all_rows:
                row = all_rows[0]

        if row:
            cur.execute(
                "SELECT date, day_name, weather_code, min_temp, max_temp, wind_speed, precipitation_prob "
                "FROM weather_forecast WHERE location_key = ? ORDER BY date ASC",
                (row[0],),
            )
            forecast_rows = cur.fetchall()
        conn.commit()
    except Exception:
        return None
    finally:
        if conn:
            conn.close()

    if not row or not forecast_rows:
        return None

    _, _, _, fetched_date, temperature, apparent_temperature, humidity, wind_speed, weather_code = row

    daily_list = []
    for date_str, day_nm, dc_raw, tmin, tmax, w_spd, precip in forecast_rows:
        try:
            dt = datetime.date.fromisoformat(str(date_str))
            wday = dt.isoweekday()
            day_label = "Bugün" if date_str == today_iso else WEEKDAY_NAMES[dt.weekday()]
        except Exception:
            wday = 1
            day_label = str(day_nm or date_str)
        dc = int(dc_raw or 0)
        cond_name, icon_type = WMO_CONDITIONS.get(dc, ("Açık", "sunny"))
        daily_list.append({
            "date": str(date_str),
            "day": day_label,
            "weekday": wday,
            "wcode": dc,
            "condition": cond_name,
            "icon_type": icon_type,
            "max": round(float(tmax or 0)),
            "min": round(float(tmin or 0)),
            "precip": int(precip or 0),
            "wind": round(float(w_spd or 0)),
        })

    fetched_str = str(fetched_date or "").strip()
    updated_date = fetched_str[:10]
    updated_time = fetched_str[11:16] if len(fetched_str) >= 16 else ""

    wcode = int(weather_code or 0)
    cond_name, icon_type = WMO_CONDITIONS.get(wcode, ("Açık", "sunny"))
    result = {
        "temp": round(float(temperature or 0)),
        "feels_like": round(float(apparent_temperature or 0)),
        "humidity": int(humidity or 0),
        "wind": round(float(wind_speed or 0)),
        "is_day": 6 <= datetime.datetime.now().hour < 19,
        "wcode": wcode,
        "condition": cond_name,
        "icon_type": icon_type,
        "daily": daily_list,
        "updated_date": updated_date,
        "updated_time": updated_time,
        "offline": True,
    }

    if updated_date != today_iso:
        today_entry = next((d for d in daily_list if d["date"] >= today_iso), daily_list[-1])
        avg_temp = round((today_entry["max"] + today_entry["min"]) / 2)
        result["temp"] = avg_temp
        result["feels_like"] = avg_temp
        result["wcode"] = today_entry["wcode"]
        result["condition"] = today_entry["condition"]
        result["icon_type"] = today_entry["icon_type"]
        result["wind"] = today_entry.get("wind", result["wind"])

    return result


class WeatherFetchThread(QtCore.QThread):
    """Fetches current weather and 14-day forecast from Open-Meteo API."""

    data_ready = QtCore.pyqtSignal(dict)
    error_occurred = QtCore.pyqtSignal(str)

    def __init__(self, country, city, district, parent=None):
        super().__init__(parent)
        self.country = (country or "").strip()
        self.city = (city or "").strip()
        self.district = (district or "").strip()

    def _find_coordinates(self):
        queries = []
        if self.district and self.district != self.city:
            queries.append(self.district)
        if self.city:
            queries.append(self.city)

        for query in queries:
            try:
                q = urllib.parse.quote(query)
                url = f"https://geocoding-api.open-meteo.com/v1/search?name={q}&count=5&language=tr&format=json"
                req = urllib.request.Request(url, headers={"User-Agent": "PyVakitci/1.8"})
                with urllib.request.urlopen(req, timeout=6) as resp:
                    payload = json.loads(resp.read().decode("utf-8"))
                results = payload.get("results") or []
                if results:
                    if self.country in ("TÜRKİYE", "TURKIYE"):
                        for item in results:
                            if item.get("country_code") == "TR":
                                return float(item["latitude"]), float(item["longitude"])
                    return float(results[0]["latitude"]), float(results[0]["longitude"])
            except Exception:
                pass

        # Fallback to Turkish province coordinates
        city_upper = self.city.upper()
        if city_upper in TR_PROVINCE_COORDS:
            return TR_PROVINCE_COORDS[city_upper]
        district_upper = self.district.upper()
        if district_upper in TR_PROVINCE_COORDS:
            return TR_PROVINCE_COORDS[district_upper]

        # Default to Istanbul
        return 41.0082, 28.9784

    def run(self):
        try:
            lat, lon = self._find_coordinates()
            url = (
                f"https://api.open-meteo.com/v1/forecast?"
                f"latitude={lat:.4f}&longitude={lon:.4f}"
                f"&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m"
                f"&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max"
                f"&timezone=auto&forecast_days=14"
            )
            req = urllib.request.Request(url, headers={"User-Agent": "PyVakitci/1.8"})
            with urllib.request.urlopen(req, timeout=8) as resp:
                raw = json.loads(resp.read().decode("utf-8"))

            cur = raw.get("current", {})
            daily = raw.get("daily", {})

            wcode = int(cur.get("weather_code", 0))
            cond_name, icon_type = WMO_CONDITIONS.get(wcode, ("Açık", "sunny"))

            daily_list = []
            times = daily.get("time", [])
            codes = daily.get("weather_code", [])
            maxs = daily.get("temperature_2m_max", [])
            mins = daily.get("temperature_2m_min", [])
            probs = daily.get("precipitation_probability_max", [])
            winds = daily.get("wind_speed_10m_max", [])

            for i, date_str in enumerate(times):
                wday = 1
                try:
                    dt = datetime.date.fromisoformat(date_str)
                    wday = dt.isoweekday()
                    day_label = "Bugün" if i == 0 else WEEKDAY_NAMES[dt.weekday()]
                except Exception:
                    day_label = date_str
                dc = int(codes[i]) if i < len(codes) and codes[i] is not None else 0
                d_cond, d_icon = WMO_CONDITIONS.get(dc, ("Açık", "sunny"))
                tmax = round(maxs[i]) if i < len(maxs) and maxs[i] is not None else 0
                tmin = round(mins[i]) if i < len(mins) and mins[i] is not None else 0
                prob = int(probs[i]) if i < len(probs) and probs[i] is not None else 0
                wmax = round(winds[i]) if i < len(winds) and winds[i] is not None else 0
                daily_list.append({
                    "date": date_str,
                    "day": day_label,
                    "weekday": wday,
                    "wcode": dc,
                    "condition": d_cond,
                    "icon_type": d_icon,
                    "max": tmax,
                    "min": tmin,
                    "precip": prob,
                    "wind": wmax,
                })

            result = {
                "temp": round(cur.get("temperature_2m", 0)),
                "feels_like": round(cur.get("apparent_temperature", 0)),
                "humidity": int(cur.get("relative_humidity_2m", 0)),
                "wind": round(cur.get("wind_speed_10m", 0)),
                "is_day": bool(cur.get("is_day", 1)),
                "wcode": wcode,
                "condition": cond_name,
                "icon_type": icon_type,
                "daily": daily_list,
                "updated_date": datetime.date.today().isoformat(),
                "updated_time": datetime.datetime.now().strftime("%H:%M"),
                "offline": False,
            }
            self.data_ready.emit(result)
        except Exception as exc:
            self.error_occurred.emit(str(exc))


class WeatherWidget(QtWidgets.QWidget):
    """Animated current weather and scrollable multi-day forecast widget."""

    auto_sync_changed = QtCore.pyqtSignal(bool)

    AUTO_SYNC_INTERVAL_MS = 3600 * 1000
    AUTO_SYNC_ACTIVE_QSS = (
        "QPushButton {"
        "  background-color: #10B981;"
        "  color: #FFFFFF;"
        "  border: 1px solid #059669;"
        "  border-radius: 5px;"
        "  padding: 2px 6px;"
        "  font-weight: 600;"
        "}"
        "QPushButton:hover {"
        "  background-color: #059669;"
        "  border-color: #047857;"
        "}"
        "QPushButton:pressed {"
        "  background-color: #047857;"
        "}"
    )

    def __init__(self, parent=None, cache_dir=None):
        super().__init__(parent)
        self.setGeometry(QtCore.QRect(10, 8, 306, 378))
        self.setObjectName("hava_durumu_widget")
        self.anim_phase = 0.0
        self.theme = "varsayilan"
        self.cache_dir = cache_dir

        self.country = "TÜRKİYE"
        self.city = "İSTANBUL"
        self.district = "ESENYURT"
        self.loading = True
        self.error_message = ""
        self.data = None
        self.active_thread = None
        self._last_query_key = None
        self.scroll_offset = 0.0
        self._last_today_iso = datetime.date.today().isoformat()
        self.auto_sync_enabled = False

        # 1-hour automatic weather sync timer
        self.auto_sync_timer = QtCore.QTimer(self)
        self.auto_sync_timer.setInterval(self.AUTO_SYNC_INTERVAL_MS)
        self.auto_sync_timer.timeout.connect(lambda: self.update_weather(force=True))

        # Auto-sync toggle button
        self.refresh_btn = QtWidgets.QPushButton("↻", self)
        self.refresh_btn.setObjectName("weather_auto_sync_btn")
        self.refresh_btn.setGeometry(QtCore.QRect(196, 12, 96, 24))
        self.refresh_btn.setCheckable(True)
        self.refresh_btn.setCursor(QtCore.Qt.PointingHandCursor)
        self.refresh_btn.toggled.connect(self._on_auto_sync_toggled)
        self.retranslate_ui()

    def _update_auto_sync_ui(self):
        if not hasattr(self, "refresh_btn") or not self.refresh_btn:
            return
        self.refresh_btn.setText("↻ " + tr("hava_oto_yenile"))
        if self.auto_sync_enabled:
            self.refresh_btn.setStyleSheet(self.AUTO_SYNC_ACTIVE_QSS)
            self.refresh_btn.setToolTip(tr("hava_oto_yenile_acik_tooltip"))
        else:
            self.refresh_btn.setStyleSheet("")
            self.refresh_btn.setToolTip(tr("hava_oto_yenile_kapali_tooltip"))

    def _on_auto_sync_toggled(self, checked):
        self.auto_sync_enabled = bool(checked)
        self._update_auto_sync_ui()
        if self.auto_sync_enabled:
            self.auto_sync_timer.start(self.AUTO_SYNC_INTERVAL_MS)
            self.update_weather(force=True)
        else:
            self.auto_sync_timer.stop()
        self.auto_sync_changed.emit(self.auto_sync_enabled)

    def set_auto_sync(self, enabled):
        self.auto_sync_enabled = bool(enabled)
        self.refresh_btn.blockSignals(True)
        self.refresh_btn.setChecked(self.auto_sync_enabled)
        self.refresh_btn.blockSignals(False)
        self._update_auto_sync_ui()
        if self.auto_sync_enabled:
            self.auto_sync_timer.start(self.AUTO_SYNC_INTERVAL_MS)
        else:
            self.auto_sync_timer.stop()

    def retranslate_ui(self):
        self._update_auto_sync_ui()
        self.update()

    def set_theme(self, theme):
        self.theme = theme or "varsayilan"
        self.update()

    def _remaining_days_count(self):
        if not self.data:
            return 0
        today_iso = datetime.date.today().isoformat()
        return sum(1 for d in self.data.get("daily", []) if d.get("date", "") >= today_iso)

    def _max_scroll(self):
        daily = self.data.get("daily", []) if self.data else []
        total_h = len(daily) * 27.0 - 2.0 if daily else 0.0
        return max(0.0, total_h - 150.0)

    def _scroll_to_today(self):
        today_iso = datetime.date.today().isoformat()
        self._last_today_iso = today_iso
        if not self.data:
            self.scroll_offset = 0.0
            return
        daily = self.data.get("daily", [])
        idx = 0
        for i, d in enumerate(daily):
            if d.get("date", "") >= today_iso:
                idx = i
                break
        self.scroll_offset = max(0.0, min(idx * 27.0, self._max_scroll()))

    def wheelEvent(self, event):
        max_s = self._max_scroll()
        if max_s > 0:
            delta = event.angleDelta().y()
            step = -27.0 if delta < 0 else 27.0
            self.scroll_offset = max(0.0, min(self.scroll_offset - step, max_s))
            self.update()
            event.accept()
        else:
            super().wheelEvent(event)

    def set_location(self, country, city, district, theme="varsayilan", force=False):
        self.country = country or "TÜRKİYE"
        self.city = city or "İSTANBUL"
        self.district = district or self.city
        self.theme = theme or "varsayilan"

        key = f"{self.country}|{self.city}|{self.district}"
        if key != self._last_query_key or self.data is None:
            cached = load_weather_cache(self.country, self.city, self.district, self.cache_dir)
            if cached:
                self.data = cached
                self.loading = False
                self.error_message = ""
                self._scroll_to_today()

        if force or key != self._last_query_key or self.data is None or self._remaining_days_count() <= 4:
            if self.city:
                self._last_query_key = key
                self.update_weather(force=True)
        self.update()

    def update_weather(self, force=False):
        if self.active_thread is not None and self.active_thread.isRunning():
            return
        self.loading = True
        self.error_message = ""
        self.update()

        self.active_thread = WeatherFetchThread(self.country, self.city, self.district, self)
        self.active_thread.data_ready.connect(self._on_data_ready)
        self.active_thread.error_occurred.connect(self._on_error)
        self.active_thread.start()

    def _on_data_ready(self, data):
        save_weather_cache(data, self.country, self.city, self.district, self.cache_dir)
        self.data = data
        self.loading = False
        self.error_message = ""
        self._scroll_to_today()
        self.update()

    def _on_error(self, _error):
        self.loading = False
        if self.data is None:
            cached = load_weather_cache(self.country, self.city, self.district, self.cache_dir)
            if cached:
                self.data = cached
                self.error_message = ""
                self._scroll_to_today()
            else:
                self.error_message = tr("hava_hata")
        else:
            self.data["offline"] = True
            self.error_message = ""
        self.update()

    def step_animation(self):
        self.anim_phase += 0.06
        if self.anim_phase > 6.28318:
            self.anim_phase -= 6.28318
        today_iso = datetime.date.today().isoformat()
        if today_iso != self._last_today_iso:
            self._scroll_to_today()
            if self._remaining_days_count() <= 4 and self.city:
                self.update_weather(force=True)
        self.update()

    def _draw_weather_icon(self, p, cx, cy, scale, icon_type, is_day=True):
        p.save()
        p.translate(cx, cy)
        p.scale(scale, scale)

        pulse = (math.sin(self.anim_phase) + 1.0) * 0.5
        drift = math.sin(self.anim_phase) * 2.5

        if icon_type == "sunny":
            if is_day:
                # Rotating sun rays
                p.setPen(QtGui.QPen(QtGui.QColor(251, 191, 36, 200), 2.2, QtCore.Qt.SolidLine, QtCore.Qt.RoundCap))
                for i in range(8):
                    ang = self.anim_phase * 0.5 + i * (math.pi / 4.0)
                    r1, r2 = 14.0, 19.0 + pulse * 1.5
                    p.drawLine(
                        QtCore.QPointF(r1 * math.cos(ang), r1 * math.sin(ang)),
                        QtCore.QPointF(r2 * math.cos(ang), r2 * math.sin(ang)),
                    )
                p.setPen(QtCore.Qt.NoPen)
                p.setBrush(QtGui.QColor(251, 191, 36, 60))
                p.drawEllipse(QtCore.QPointF(0, 0), 15.0 + pulse * 2.0, 15.0 + pulse * 2.0)
                p.setBrush(QtGui.QColor(250, 204, 21))
                p.drawEllipse(QtCore.QPointF(0, 0), 11.0, 11.0)
            else:
                # Night crescent moon
                moon = QtGui.QPainterPath()
                moon.addEllipse(QtCore.QPointF(0, 0), 12.0, 12.0)
                cut = QtGui.QPainterPath()
                cut.addEllipse(QtCore.QPointF(-5.0, -3.0), 11.0, 11.0)
                p.setPen(QtCore.Qt.NoPen)
                p.setBrush(QtGui.QColor(254, 240, 138))
                p.drawPath(moon.subtracted(cut))

        elif icon_type in ("mostly_clear", "partly_cloudy"):
            p.setPen(QtCore.Qt.NoPen)
            p.setBrush(QtGui.QColor(250, 204, 21))
            p.drawEllipse(QtCore.QPointF(-6.0, -6.0), 9.5, 9.5)
            self._draw_cloud(p, drift * 0.6, 4.0, QtGui.QColor(241, 245, 249))

        elif icon_type in ("cloudy", "foggy"):
            self._draw_cloud(p, -3.0, -2.0, QtGui.QColor(148, 163, 184, 200))
            self._draw_cloud(p, drift * 0.6, 4.0, QtGui.QColor(226, 232, 240))

        elif icon_type in ("rainy", "showers"):
            self._draw_cloud(p, drift * 0.5, -2.0, QtGui.QColor(148, 163, 184))
            p.setPen(QtGui.QPen(QtGui.QColor(56, 189, 248), 2.0, QtCore.Qt.SolidLine, QtCore.Qt.RoundCap))
            for i, x_off in enumerate([-8.0, 0.0, 8.0]):
                y_off = (self.anim_phase * 6.0 + i * 3.0) % 10.0
                p.drawLine(QtCore.QPointF(x_off, 8.0 + y_off), QtCore.QPointF(x_off - 2.0, 13.0 + y_off))

        elif icon_type == "snowy":
            self._draw_cloud(p, drift * 0.5, -2.0, QtGui.QColor(203, 213, 225))
            p.setPen(QtCore.Qt.NoPen)
            p.setBrush(QtGui.QColor(255, 255, 255))
            for i, x_off in enumerate([-8.0, 0.0, 8.0]):
                y_off = (self.anim_phase * 4.0 + i * 3.0) % 10.0
                p.drawEllipse(QtCore.QPointF(x_off, 9.0 + y_off), 2.0, 2.0)

        elif icon_type == "storm":
            self._draw_cloud(p, drift * 0.5, -3.0, QtGui.QColor(100, 116, 139))
            bolt = QtGui.QPolygonF([
                QtCore.QPointF(1.0, 4.0),
                QtCore.QPointF(-4.0, 12.0),
                QtCore.QPointF(0.0, 12.0),
                QtCore.QPointF(-2.0, 19.0),
                QtCore.QPointF(5.0, 10.0),
                QtCore.QPointF(1.0, 10.0),
            ])
            p.setPen(QtCore.Qt.NoPen)
            p.setBrush(QtGui.QColor(250, 204, 21))
            p.drawPolygon(bolt)

        p.restore()

    def _draw_cloud(self, p, x, y, color):
        p.setPen(QtCore.Qt.NoPen)
        p.setBrush(color)
        path = QtGui.QPainterPath()
        path.setFillRule(QtCore.Qt.WindingFill)
        path.addRoundedRect(QtCore.QRectF(x - 13, y - 2, 26, 11), 5, 5)
        path.addEllipse(QtCore.QPointF(x - 5, y - 4), 7, 7)
        path.addEllipse(QtCore.QPointF(x + 3, y - 6), 8, 8)
        p.drawPath(path)

    def paintEvent(self, event):
        p = QtGui.QPainter(self)
        p.setRenderHint(QtGui.QPainter.Antialiasing)
        p.setRenderHint(QtGui.QPainter.TextAntialiasing)

        is_light = self.theme == "varsayilan"

        # 1. Main card background
        bg_rect = QtCore.QRectF(2, 2, 302, 372)
        if is_light:
            p.setPen(QtGui.QPen(QtGui.QColor(219, 227, 238), 1.2))
            p.setBrush(QtGui.QColor(255, 255, 255))
        elif self.theme == "zumrut":
            p.setPen(QtGui.QPen(QtGui.QColor(6, 78, 59), 1.2))
            p.setBrush(QtGui.QColor(6, 32, 24))
        elif self.theme == "gece_mavisi":
            p.setPen(QtGui.QPen(QtGui.QColor(30, 58, 138), 1.2))
            p.setBrush(QtGui.QColor(10, 22, 40))
        elif self.theme == "kehribar":
            p.setPen(QtGui.QPen(QtGui.QColor(120, 53, 15), 1.2))
            p.setBrush(QtGui.QColor(36, 22, 14))
        else:
            p.setPen(QtGui.QPen(QtGui.QColor(39, 39, 42), 1.2))
            p.setBrush(QtGui.QColor(18, 18, 20))
        p.drawRoundedRect(bg_rect, 10, 10)

        # 2. Location header
        muted_color = QtGui.QColor(100, 116, 139) if is_light else QtGui.QColor(148, 163, 184)
        title_color = QtGui.QColor(15, 23, 42) if is_light else QtGui.QColor(248, 250, 252)

        p.setPen(muted_color)
        p.setFont(QtGui.QFont("Segoe UI", 8, QtGui.QFont.Bold))
        loc_header = f"{self.country} • {self.city}" if (self.city and self.city != self.district) else self.country
        p.drawText(QtCore.QRectF(14, 10, 178, 15), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, loc_header)

        p.setPen(title_color)
        p.setFont(QtGui.QFont("Segoe UI", 12, QtGui.QFont.Bold))
        p.drawText(QtCore.QRectF(14, 25, 178, 22), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, self.district)

        if self.loading and self.data is None:
            p.setPen(muted_color)
            p.setFont(QtGui.QFont("Segoe UI", 10, QtGui.QFont.Bold))
            p.drawText(QtCore.QRectF(20, 150, 266, 40), QtCore.Qt.AlignCenter, tr("hava_yukleniyor"))
            return

        if self.error_message and self.data is None:
            p.setPen(QtGui.QColor(239, 68, 68))
            p.setFont(QtGui.QFont("Segoe UI", 9, QtGui.QFont.Bold))
            p.drawText(QtCore.QRectF(20, 150, 266, 40), QtCore.Qt.AlignCenter, tr("hava_hata"))
            return

        if not self.data:
            return

        # 3. Current weather hero card
        hero_rect = QtCore.QRectF(12, 52, 282, 102)
        hero_grad = QtGui.QLinearGradient(12, 52, 294, 154)
        if is_light:
            hero_grad.setColorAt(0.0, QtGui.QColor(2, 132, 199))
            hero_grad.setColorAt(1.0, QtGui.QColor(37, 99, 235))
            p.setPen(QtGui.QPen(QtGui.QColor(147, 197, 253), 1))
        else:
            hero_grad.setColorAt(0.0, QtGui.QColor(15, 23, 42, 240))
            hero_grad.setColorAt(1.0, QtGui.QColor(30, 58, 138, 220))
            p.setPen(QtGui.QPen(QtGui.QColor(56, 189, 248, 120), 1.2))
        p.setBrush(hero_grad)
        p.drawRoundedRect(hero_rect, 10, 10)

        p.setPen(QtGui.QColor(255, 255, 255))
        p.setFont(QtGui.QFont("Segoe UI", 26, QtGui.QFont.Bold))
        p.drawText(QtCore.QRectF(24, 58, 140, 44), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, f"{self.data['temp']}°C")

        cond_desc = weather_description(self.data["wcode"]) if "wcode" in self.data else self.data["condition"]
        p.setPen(QtGui.QColor(224, 242, 254))
        p.setFont(QtGui.QFont("Segoe UI", 10, QtGui.QFont.Bold))
        p.drawText(QtCore.QRectF(24, 104, 175, 20), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, cond_desc)

        today_dt = datetime.date.today()
        today_iso = today_dt.isoformat()
        if self.data.get("daily"):
            daily_list = self.data["daily"]
            today_entry = next((d for d in daily_list if d.get("date", "") >= today_iso), daily_list[0])
            p.setPen(QtGui.QColor(186, 230, 253))
            p.setFont(QtGui.QFont("Segoe UI", 8))
            p.drawText(
                QtCore.QRectF(24, 126, 185, 18),
                QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter,
                f"{tr('en_yuksek')}: {today_entry['max']}°   •   {tr('en_dusuk')}: {today_entry['min']}°",
            )

        self._draw_weather_icon(p, 242.0, 98.0, 1.45, self.data["icon_type"], self.data.get("is_day", True))

        # 4. Detail boxes (feels like, humidity, wind)
        details = [
            (tr("hava_hissedilen"), f"{self.data['feels_like']}°C"),
            (tr("hava_nem"), f"%{self.data['humidity']}"),
            (tr("hava_ruzgar"), f"{self.data['wind']} {tr('hava_ruzgar_birim')}"),
        ]
        for idx, (label, value) in enumerate(details):
            dx = 12.0 + idx * 96.0
            dy = 162.0
            if is_light:
                p.setPen(QtGui.QPen(QtGui.QColor(226, 232, 240), 1))
                p.setBrush(QtGui.QColor(248, 250, 252))
            else:
                p.setPen(QtGui.QPen(QtGui.QColor(51, 65, 85, 130), 1))
                p.setBrush(QtGui.QColor(30, 41, 59, 140))
            p.drawRoundedRect(QtCore.QRectF(dx, dy, 90.0, 46.0), 7, 7)

            p.setPen(muted_color)
            p.setFont(QtGui.QFont("Segoe UI", 7))
            p.drawText(QtCore.QRectF(dx + 4, dy + 5, 82, 14), QtCore.Qt.AlignCenter, label)

            p.setPen(title_color)
            p.setFont(QtGui.QFont("Segoe UI", 10, QtGui.QFont.Bold))
            p.drawText(QtCore.QRectF(dx + 4, dy + 20, 82, 20), QtCore.Qt.AlignCenter, value)

        # 5. Scrollable daily forecast rows
        daily = self.data.get("daily", [])
        base_y = 216.0
        list_h = 150.0
        row_h = 25.0
        row_step = 27.0
        max_s = self._max_scroll()
        if self.scroll_offset > max_s:
            self.scroll_offset = max_s

        p.save()
        p.setClipRect(QtCore.QRectF(10.0, base_y, 288.0, list_h))

        for idx, entry in enumerate(daily):
            sy = base_y + idx * row_step - self.scroll_offset
            if sy + row_h < base_y or sy > base_y + list_h:
                continue

            item_date = entry.get("date", "")
            is_today = (item_date == today_iso) if item_date else (idx == 0)

            if is_light:
                p.setPen(QtGui.QPen(QtGui.QColor(226, 232, 240), 1))
                p.setBrush(QtGui.QColor(239, 246, 255) if is_today else QtGui.QColor(248, 250, 252))
            else:
                p.setPen(QtGui.QPen(QtGui.QColor(51, 65, 85, 110), 1))
                p.setBrush(QtGui.QColor(30, 58, 138, 140) if is_today else QtGui.QColor(30, 41, 59, 120))
            p.drawRoundedRect(QtCore.QRectF(12.0, sy, 280.0, row_h), 6, 6)

            if is_today:
                day_text = tr("bugun")
            else:
                day_text = day_name(entry.get("weekday", 1))
                if item_date:
                    try:
                        dt_item = datetime.date.fromisoformat(item_date)
                        diff = (dt_item - today_dt).days
                        if diff < 0 or diff >= 7:
                            day_text = f"{dt_item.strftime('%d.%m')} {day_text[:3]}"
                    except Exception:
                        pass
            p.setPen(title_color)
            p.setFont(QtGui.QFont("Segoe UI", 8, QtGui.QFont.Bold if is_today else QtGui.QFont.Normal))
            p.drawText(QtCore.QRectF(20, sy, 75, row_h), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, day_text)

            self._draw_weather_icon(p, 108.0, sy + row_h / 2.0, 0.52, entry["icon_type"], True)

            day_cond = weather_description(entry["wcode"]) if "wcode" in entry else entry["condition"]
            cond_text = f"{day_cond} (%{entry['precip']})" if entry.get("precip", 0) >= 20 else day_cond
            p.setPen(muted_color)
            p.setFont(QtGui.QFont("Segoe UI", 7))
            p.drawText(QtCore.QRectF(124, sy, 103, row_h), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, cond_text)

            p.setPen(title_color)
            p.setFont(QtGui.QFont("Segoe UI", 8, QtGui.QFont.Bold))
            p.drawText(
                QtCore.QRectF(223, sy, 62, row_h),
                QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter,
                f"{entry['max']}° / {entry['min']}°",
            )

        p.restore()

        # Thin scrollbar thumb
        if max_s > 0.0:
            total_h = max_s + list_h
            thumb_h = max(20.0, list_h * (list_h / total_h))
            thumb_y = base_y + (self.scroll_offset / max_s) * (list_h - thumb_h)
            p.setPen(QtCore.Qt.NoPen)
            p.setBrush(QtGui.QColor(148, 163, 184, 120) if is_light else QtGui.QColor(148, 163, 184, 90))
            p.drawRoundedRect(QtCore.QRectF(295.0, thumb_y, 3.0, thumb_h), 1.5, 1.5)


# Backward compatibility aliases
HavaDurumuWidget = WeatherWidget
HavaDurumuThread = WeatherFetchThread
