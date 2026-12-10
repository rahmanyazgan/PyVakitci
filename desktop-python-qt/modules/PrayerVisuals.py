# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

import math
import random
from PyQt5 import QtCore, QtGui, QtWidgets
from modules.Localization import tr, format_remaining_label


def get_prayer_upper(prayer_key):
    key = str(prayer_key).lower().strip()
    if key == "sabah":
        key = "imsak"
    return tr(key).upper()


def get_next_prayer_label(active_prayer):
    next_map = {
        "imsak": "gunes",
        "sabah": "gunes",
        "gunes": "ogle",
        "ogle": "ikindi",
        "ikindi": "aksam",
        "aksam": "yatsi",
        "yatsi": "imsak",
    }
    key = next_map.get(str(active_prayer).lower().strip(), "imsak")
    return format_remaining_label(key)


def _sky_theme_palette(theme):
    if theme == "zumrut":
        return {
            "bg": (QtGui.QColor(5, 20, 15), QtGui.QColor(9, 48, 36), QtGui.QColor(14, 70, 52)),
            "glass": (6, 30, 22),
            "outerBorder": QtGui.QColor(28, 92, 70),
            "glassBorder": QtGui.QColor(52, 211, 153, 75),
            "heroBorder": QtGui.QColor(52, 211, 153, 100),
            "cardBorder": QtGui.QColor(52, 211, 153, 55),
            "accent": QtGui.QColor(52, 211, 153),
        }
    if theme == "kehribar":
        return {
            "bg": (QtGui.QColor(18, 13, 10), QtGui.QColor(44, 28, 18), QtGui.QColor(64, 38, 20)),
            "glass": (30, 20, 14),
            "outerBorder": QtGui.QColor(120, 53, 15),
            "glassBorder": QtGui.QColor(251, 191, 36, 70),
            "heroBorder": QtGui.QColor(251, 191, 36, 95),
            "cardBorder": QtGui.QColor(251, 191, 36, 50),
            "accent": QtGui.QColor(245, 158, 11),
        }
    if theme == "koyu":
        return {
            "bg": (QtGui.QColor(15, 15, 20), QtGui.QColor(26, 27, 36), QtGui.QColor(38, 40, 50)),
            "glass": (22, 22, 28),
            "outerBorder": QtGui.QColor(56, 56, 68),
            "glassBorder": QtGui.QColor(148, 163, 184, 65),
            "heroBorder": QtGui.QColor(148, 163, 184, 90),
            "cardBorder": QtGui.QColor(148, 163, 184, 48),
            "accent": QtGui.QColor(96, 165, 250),
        }
    if theme == "gece_mavisi":
        return {
            "bg": (QtGui.QColor(11, 15, 25), QtGui.QColor(23, 37, 84), QtGui.QColor(30, 27, 75)),
            "glass": (15, 23, 42),
            "outerBorder": QtGui.QColor(30, 58, 138),
            "glassBorder": QtGui.QColor(56, 189, 248, 70),
            "heroBorder": QtGui.QColor(56, 189, 248, 95),
            "cardBorder": QtGui.QColor(56, 189, 248, 50),
            "accent": QtGui.QColor(56, 189, 248),
        }
    return {
        "bg": (QtGui.QColor(11, 15, 25), QtGui.QColor(23, 37, 84), QtGui.QColor(30, 27, 75)),
        "glass": (15, 23, 42),
        "outerBorder": QtGui.QColor(255, 255, 255, 30),
        "glassBorder": QtGui.QColor(255, 255, 255, 60),
        "heroBorder": QtGui.QColor(255, 255, 255, 80),
        "cardBorder": QtGui.QColor(255, 255, 255, 45),
        "accent": QtGui.QColor(251, 191, 36),
    }


class PrayerClockWidget(QtWidgets.QWidget):
    """
    24-hour circular prayer clock dial.
    Displays color-coded prayer arcs, live time hand, glowing prayer pins,
    a central digital HUD, and mini prayer cards at the bottom.
    """

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setGeometry(QtCore.QRect(10, 8, 306, 376))
        self.setObjectName("vakit_saati_widget")
        self.anim_phase = 0.0

        self.country = "TÜRKİYE"
        self.city = "İSTANBUL"
        self.district = "ESENYURT"
        self.gregorian_date = ""
        self.hijri_date = ""
        self.religious_day = ""
        self.current_time_str = "00:00:00"
        self.active_prayer = "imsak"
        self.next_prayer_name = "Güneş"
        self.remaining_time_str = "00:00:00"
        self.theme = "varsayilan"

        self.prayer_times = {
            "imsak": "06:00",
            "gunes": "07:25",
            "ogle": "12:54",
            "ikindi": "15:45",
            "aksam": "18:13",
            "yatsi": "19:33",
        }

    def _to_minutes(self, time_str):
        try:
            parts = str(time_str).replace("<font color='#FF0000'>", "").replace("</font>", "").split(":")
            return int(parts[0]) * 60 + int(parts[1])
        except Exception:
            return 0

    def update_data(
        self,
        country,
        city,
        district,
        gregorian,
        hijri,
        religious_day,
        time_str,
        active_prayer,
        next_prayer_name,
        remaining_time_str,
        prayer_times,
        theme,
    ):
        self.country = country or "TÜRKİYE"
        self.city = city or ""
        self.district = district or city or ""
        self.gregorian_date = gregorian or ""
        self.hijri_date = hijri or ""
        self.religious_day = religious_day or ""
        self.current_time_str = time_str or "00:00:00"
        self.active_prayer = active_prayer or "imsak"
        self.next_prayer_name = next_prayer_name or ""
        self.remaining_time_str = remaining_time_str or "00:00:00"
        self.prayer_times = prayer_times or self.prayer_times
        self.theme = theme or "varsayilan"
        self.update()

    def step_animation(self):
        self.anim_phase += 0.06
        if self.anim_phase > 6.28318:
            self.anim_phase -= 6.28318
        self.update()

    def paintEvent(self, event):
        p = QtGui.QPainter(self)
        p.setRenderHint(QtGui.QPainter.Antialiasing)
        p.setRenderHint(QtGui.QPainter.TextAntialiasing)

        is_light = self.theme == "varsayilan"

        # 1. Background card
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

        # 2. Header (location, date, and clock)
        time_display = self.current_time_str
        if len(time_display.split(":")) < 3:
            time_display = QtCore.QTime.currentTime().toString("hh:mm:ss")

        location_title = f"{self.country} • {self.city}" if (self.city and self.city != self.district) else self.country
        muted_color = QtGui.QColor(100, 116, 139) if is_light else QtGui.QColor(148, 163, 184)
        title_color = QtGui.QColor(15, 23, 42) if is_light else QtGui.QColor(248, 250, 252)
        date_color = QtGui.QColor(71, 85, 105) if is_light else QtGui.QColor(148, 163, 184)

        p.setPen(muted_color)
        p.setFont(QtGui.QFont("Segoe UI", 8, QtGui.QFont.Bold))
        p.drawText(QtCore.QRectF(14, 10, 160, 15), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, location_title)

        p.setPen(title_color)
        p.setFont(QtGui.QFont("Segoe UI", 12, QtGui.QFont.Bold))
        p.drawText(QtCore.QRectF(14, 25, 160, 22), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, self.district)

        p.setPen(date_color)
        p.setFont(QtGui.QFont("Segoe UI", 8))
        p.drawText(QtCore.QRectF(140, 10, 150, 15), QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter, self.gregorian_date)
        p.drawText(QtCore.QRectF(110, 25, 180, 15), QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter, self.hijri_date)
        p.drawText(QtCore.QRectF(140, 40, 150, 15), QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter, time_display)

        # 3. Circular prayer dial
        cx, cy = 153.0, 154.0
        r_outer = 92.0
        r_inner = 76.0
        r_mid = (r_outer + r_inner) / 2.0

        def minutes_to_angle(mins):
            # 24-hour cycle: 12:00 at top (-90 deg), 00:00 at bottom (90 deg)
            return (mins / 1440.0) * 360.0 - 90.0

        fajr_min = self._to_minutes(self.prayer_times.get("imsak", "06:00"))
        sunrise_min = self._to_minutes(self.prayer_times.get("gunes", "07:25"))
        dhuhr_min = self._to_minutes(self.prayer_times.get("ogle", "12:54"))
        asr_min = self._to_minutes(self.prayer_times.get("ikindi", "15:45"))
        maghrib_min = self._to_minutes(self.prayer_times.get("aksam", "18:13"))
        isha_min = self._to_minutes(self.prayer_times.get("yatsi", "19:33"))

        segments = [
            ("imsak", fajr_min, sunrise_min, QtGui.QColor(249, 115, 22), tr("imsak")),
            ("gunes", sunrise_min, dhuhr_min, QtGui.QColor(14, 165, 233), tr("gunes")),
            ("ogle", dhuhr_min, asr_min, QtGui.QColor(234, 179, 8), tr("ogle")),
            ("ikindi", asr_min, maghrib_min, QtGui.QColor(245, 158, 11), tr("ikindi")),
            ("aksam", maghrib_min, isha_min, QtGui.QColor(168, 85, 247), tr("aksam")),
            ("yatsi", isha_min, fajr_min + 1440, QtGui.QColor(59, 130, 246), tr("yatsi")),
        ]

        # Base dial ring
        ring_color = QtGui.QColor(226, 232, 240) if is_light else QtGui.QColor(39, 39, 42, 160)
        p.setPen(QtGui.QPen(ring_color, 14, QtCore.Qt.SolidLine, QtCore.Qt.FlatCap))
        p.drawEllipse(QtCore.QPointF(cx, cy), r_mid, r_mid)

        # Colored prayer arcs
        arc_rect = QtCore.QRectF(cx - r_mid, cy - r_mid, r_outer + r_inner, r_outer + r_inner)
        for key, start_min, end_min, color, _ in segments:
            span_min = end_min - start_min
            if span_min < 0:
                span_min += 1440

            start_deg = -minutes_to_angle(start_min)
            span_deg = -(span_min / 1440.0 * 360.0)

            is_active = key == self.active_prayer
            pen_width = 15 if is_active else 13
            arc_color = QtGui.QColor(color)
            if is_active:
                pulse = (math.sin(self.anim_phase) + 1.0) * 0.5
                arc_color.setAlpha(int(210 + 45 * pulse))
            else:
                arc_color.setAlpha(110 if is_light else 130)

            p.setPen(QtGui.QPen(arc_color, pen_width, QtCore.Qt.SolidLine, QtCore.Qt.FlatCap))
            p.drawArc(arc_rect, int(start_deg * 16), int(span_deg * 16))

        # Hour markers (06, 12, 18, 24)
        p.setFont(QtGui.QFont("Segoe UI", 7, QtGui.QFont.Bold))
        for hour, label in [(0, "24"), (6, "06"), (12, "12"), (18, "18")]:
            ang_rad = math.radians(minutes_to_angle(hour * 60))
            tx = cx + (r_outer + 10) * math.cos(ang_rad)
            ty = cy + (r_outer + 10) * math.sin(ang_rad)
            p.setPen(muted_color)
            p.drawText(QtCore.QRectF(tx - 12, ty - 8, 24, 16), QtCore.Qt.AlignCenter, label)

        # Prayer time pins
        pins = [
            ("imsak", fajr_min, QtGui.QColor("#ea580c")),
            ("gunes", sunrise_min, QtGui.QColor("#0ea5e9")),
            ("ogle", dhuhr_min, QtGui.QColor("#eab308")),
            ("ikindi", asr_min, QtGui.QColor("#f97316")),
            ("aksam", maghrib_min, QtGui.QColor("#a855f7")),
            ("yatsi", isha_min, QtGui.QColor("#3b82f6")),
        ]
        for key, mins, color in pins:
            ang_rad = math.radians(minutes_to_angle(mins))
            px = cx + r_mid * math.cos(ang_rad)
            py = cy + r_mid * math.sin(ang_rad)
            is_active = key == self.active_prayer
            dot_r = 5.2 if is_active else 3.8
            p.setPen(QtGui.QPen(QtGui.QColor(255, 255, 255), 1.5))
            p.setBrush(QtGui.QColor("#ffffff") if is_active else color)
            p.drawEllipse(QtCore.QPointF(px, py), dot_r, dot_r)

        # 4. Live clock hand
        parts = self.current_time_str.split(":")
        try:
            current_min = int(parts[0]) * 60 + int(parts[1]) + (int(parts[2]) / 60.0 if len(parts) > 2 else 0)
        except Exception:
            current_min = 0
        hand_rad = math.radians(minutes_to_angle(current_min))

        hx = cx + (r_outer + 2) * math.cos(hand_rad)
        hy = cy + (r_outer + 2) * math.sin(hand_rad)
        p.setPen(QtGui.QPen(QtGui.QColor(239, 68, 68), 2.5, QtCore.Qt.SolidLine, QtCore.Qt.RoundCap))
        p.drawLine(QtCore.QPointF(cx, cy), QtCore.QPointF(hx, hy))

        p.setPen(QtGui.QPen(QtGui.QColor(255, 255, 255), 2))
        p.setBrush(QtGui.QColor(239, 68, 68))
        p.drawEllipse(QtCore.QPointF(hx, hy), 4.5, 4.5)

        # 5. Center HUD
        center_r = 53.0
        hud_grad = QtGui.QRadialGradient(cx, cy, center_r)
        if is_light:
            p.setPen(QtGui.QPen(QtGui.QColor(186, 230, 253), 1.5))
            hud_grad.setColorAt(0, QtGui.QColor(240, 249, 255))
            hud_grad.setColorAt(1, QtGui.QColor(224, 242, 254))
        else:
            p.setPen(QtGui.QPen(QtGui.QColor(71, 85, 105, 180), 1.5))
            hud_grad.setColorAt(0, QtGui.QColor(30, 41, 59, 250))
            hud_grad.setColorAt(1, QtGui.QColor(15, 23, 42, 255))
        p.setBrush(hud_grad)
        p.drawEllipse(QtCore.QPointF(cx, cy), center_r, center_r)

        p.setPen(muted_color)
        p.setFont(QtGui.QFont("Segoe UI", 8))
        p.drawText(QtCore.QRectF(cx - 52, cy - 18, 104, 16), QtCore.Qt.AlignCenter, get_next_prayer_label(self.active_prayer))

        p.setPen(QtGui.QColor(217, 119, 6) if is_light else QtGui.QColor(251, 191, 36))
        p.setFont(QtGui.QFont("Segoe UI", 14, QtGui.QFont.Bold))
        p.drawText(QtCore.QRectF(cx - 52, cy, 104, 24), QtCore.Qt.AlignCenter, self.remaining_time_str)

        # 6. Bottom prayer mini-cards (2 rows x 3 columns)
        cards = [
            (tr("imsak"), self.prayer_times.get("imsak", "--:--"), "imsak"),
            (tr("gunes"), self.prayer_times.get("gunes", "--:--"), "gunes"),
            (tr("ogle"), self.prayer_times.get("ogle", "--:--"), "ogle"),
            (tr("ikindi"), self.prayer_times.get("ikindi", "--:--"), "ikindi"),
            (tr("aksam"), self.prayer_times.get("aksam", "--:--"), "aksam"),
            (tr("yatsi"), self.prayer_times.get("yatsi", "--:--"), "yatsi"),
        ]

        start_x, start_y = 12.0, 265.0
        card_w, card_h = 90.0, 46.0
        gap_x, gap_y = 6.0, 6.0

        for idx, (label, time_val, key) in enumerate(cards):
            row = idx // 3
            col = idx % 3
            kx = start_x + col * (card_w + gap_x)
            ky = start_y + row * (card_h + gap_y)
            card_rect = QtCore.QRectF(kx, ky, card_w, card_h)

            is_active = key == self.active_prayer
            if is_light:
                if is_active:
                    pulse = (math.sin(self.anim_phase) + 1.0) * 0.5
                    p.setPen(QtGui.QPen(QtGui.QColor(37, 99, 235, int(180 + 75 * pulse)), 1.6))
                    p.setBrush(QtGui.QColor(239, 246, 255))
                else:
                    p.setPen(QtGui.QPen(QtGui.QColor(226, 232, 240), 1))
                    p.setBrush(QtGui.QColor(248, 250, 252))
            else:
                if is_active:
                    pulse = (math.sin(self.anim_phase) + 1.0) * 0.5
                    p.setPen(QtGui.QPen(QtGui.QColor(56, 189, 248, int(180 + 75 * pulse)), 1.6))
                    p.setBrush(QtGui.QColor(30, 58, 138, 180))
                else:
                    p.setPen(QtGui.QPen(QtGui.QColor(51, 65, 85, 120), 1))
                    p.setBrush(QtGui.QColor(30, 41, 59, 140))

            p.drawRoundedRect(card_rect, 7, 7)

            if is_light:
                p.setPen(QtGui.QColor(29, 78, 216) if is_active else QtGui.QColor(100, 116, 139))
            else:
                p.setPen(QtGui.QColor(56, 189, 248) if is_active else QtGui.QColor(148, 163, 184))
            p.setFont(QtGui.QFont("Segoe UI", 8, QtGui.QFont.Bold if is_active else QtGui.QFont.Normal))
            p.drawText(QtCore.QRectF(kx + 6, ky + 5, card_w - 12, 16), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, label)

            if is_light:
                p.setPen(QtGui.QColor(220, 38, 38) if is_active else QtGui.QColor(15, 23, 42))
            else:
                p.setPen(QtGui.QColor(251, 191, 36) if is_active else QtGui.QColor(255, 255, 255))
            p.setFont(QtGui.QFont("Segoe UI", 11, QtGui.QFont.Bold))
            p.drawText(QtCore.QRectF(kx + 6, ky + 21, card_w - 12, 20), QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter, time_val)


class SkyWidget(QtWidgets.QWidget):
    """
    Dynamic sky and atmospheric prayer view.
    Features a theme-matched gradient, twinkling stars, crescent moon or sun halo,
    glassmorphism info capsules, and a live countdown card.
    """

    def __init__(self, parent=None):
        super().__init__(parent)
        self.setGeometry(QtCore.QRect(10, 8, 306, 376))
        self.setObjectName("gokyuzu_widget")
        self.anim_phase = 0.0

        self.country = "TÜRKİYE"
        self.city = "İSTANBUL"
        self.district = "ESENYURT"
        self.gregorian_date = ""
        self.hijri_date = ""
        self.current_time_str = "00:00:00"
        self.active_prayer = "imsak"
        self.next_prayer_name = "Güneş"
        self.remaining_time_str = "00:00:00"
        self.theme = "varsayilan"

        self.prayer_times = {
            "imsak": "06:00",
            "gunes": "07:25",
            "ogle": "12:54",
            "ikindi": "15:45",
            "aksam": "18:13",
            "yatsi": "19:33",
        }

        # Deterministic star positions for nighttime sky
        rng = random.Random(42)
        self.stars = [
            (rng.uniform(10, 296), rng.uniform(10, 160), rng.uniform(0.8, 2.2), rng.uniform(0, 6.28))
            for _ in range(40)
        ]

    def update_data(
        self,
        country,
        city,
        district,
        gregorian,
        hijri,
        religious_day,
        time_str,
        active_prayer,
        next_prayer_name,
        remaining_time_str,
        prayer_times,
        theme,
    ):
        self.country = country or "TÜRKİYE"
        self.city = city or ""
        self.district = district or city or ""
        self.gregorian_date = gregorian or ""
        self.hijri_date = hijri or ""
        self.current_time_str = time_str or "00:00:00"
        self.active_prayer = active_prayer or "imsak"
        self.next_prayer_name = next_prayer_name or ""
        self.remaining_time_str = remaining_time_str or "00:00:00"
        self.prayer_times = prayer_times or self.prayer_times
        self.theme = theme or "varsayilan"
        self.update()

    def step_animation(self):
        self.anim_phase += 0.06
        if self.anim_phase > 6.28318:
            self.anim_phase -= 6.28318
        self.update()

    def paintEvent(self, event):
        p = QtGui.QPainter(self)
        p.setRenderHint(QtGui.QPainter.Antialiasing)
        p.setRenderHint(QtGui.QPainter.TextAntialiasing)

        w, h = 302.0, 372.0
        bg_rect = QtCore.QRectF(2, 2, w, h)

        # 1. Theme-matched sky gradient
        palette = _sky_theme_palette(self.theme)
        gr, gg, gb = palette["glass"]
        c0, c1, c2 = palette["bg"]
        is_night = self.active_prayer in ("yatsi", "sabah", "aksam")

        sky_grad = QtGui.QLinearGradient(0, 0, 0, h)
        sky_grad.setColorAt(0.0, c0)
        sky_grad.setColorAt(0.55, c1)
        sky_grad.setColorAt(1.0, c2)

        p.setPen(QtGui.QPen(palette["outerBorder"], 1.2))
        p.setBrush(sky_grad)
        p.drawRoundedRect(bg_rect, 10, 10)

        # 2. Sky elements (stars + crescent moon or sun halo)
        if is_night:
            for x, y, r, phase in self.stars:
                twinkle = (math.sin(self.anim_phase * 2.0 + phase) + 1.0) * 0.5
                p.setPen(QtCore.Qt.NoPen)
                p.setBrush(QtGui.QColor(255, 255, 255, int(90 + 165 * twinkle)))
                p.drawEllipse(QtCore.QPointF(x, y), r, r)

            mx, my = 258.0, 38.0
            moon_path = QtGui.QPainterPath()
            moon_path.addEllipse(QtCore.QPointF(mx, my), 14.0, 14.0)
            cutout = QtGui.QPainterPath()
            cutout.addEllipse(QtCore.QPointF(mx - 6.0, my - 4.0), 13.0, 13.0)
            p.setPen(QtCore.Qt.NoPen)
            p.setBrush(QtGui.QColor(254, 240, 138, 240))
            p.drawPath(moon_path.subtracted(cutout))
        else:
            sx, sy = 258.0, 38.0
            pulse = (math.sin(self.anim_phase) + 1.0) * 0.5
            halo_r = 22.0 + 3.0 * pulse
            p.setPen(QtCore.Qt.NoPen)
            p.setBrush(QtGui.QColor(254, 240, 138, 50))
            p.drawEllipse(QtCore.QPointF(sx, sy), halo_r, halo_r)
            p.setBrush(QtGui.QColor(253, 224, 71, 220))
            p.drawEllipse(QtCore.QPointF(sx, sy), 13.0, 13.0)

        # 3. Top glass capsule (location)
        p.setPen(QtGui.QPen(palette["glassBorder"], 1))
        p.setBrush(QtGui.QColor(gr, gg, gb, 145))
        p.drawRoundedRect(QtCore.QRectF(12, 12, 210, 52), 8, 8)

        p.setPen(QtGui.QColor(226, 232, 240))
        p.setFont(QtGui.QFont("Segoe UI", 8, QtGui.QFont.Bold))
        p.drawText(QtCore.QRectF(22, 18, 190, 15), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, f"{self.country} • {self.city}")

        p.setPen(QtGui.QColor(255, 255, 255))
        p.setFont(QtGui.QFont("Segoe UI", 12, QtGui.QFont.Bold))
        p.drawText(QtCore.QRectF(22, 34, 190, 22), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, self.district)

        # 4. Center hero card (live clock & countdown)
        p.setPen(QtGui.QPen(palette["heroBorder"], 1.2))
        p.setBrush(QtGui.QColor(gr, gg, gb, 175))
        p.drawRoundedRect(QtCore.QRectF(12, 72, 282, 88), 10, 10)

        p.setPen(QtGui.QColor(255, 255, 255))
        p.setFont(QtGui.QFont("Segoe UI", 18, QtGui.QFont.Bold))
        time_display = self.current_time_str
        if len(time_display.split(":")) < 3:
            time_display = QtCore.QTime.currentTime().toString("hh:mm:ss")
        p.drawText(QtCore.QRectF(24, 92, 130, 36), QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter, time_display)

        p.setPen(QtGui.QColor(203, 213, 225))
        p.setFont(QtGui.QFont("Segoe UI", 8))
        p.drawText(QtCore.QRectF(130, 82, 152, 18), QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter, get_next_prayer_label(self.active_prayer))

        p.setPen(QtGui.QColor(251, 191, 36))
        p.setFont(QtGui.QFont("Segoe UI", 17, QtGui.QFont.Bold))
        p.drawText(QtCore.QRectF(140, 102, 142, 30), QtCore.Qt.AlignRight | QtCore.Qt.AlignVCenter, self.remaining_time_str)

        p.setPen(QtGui.QColor(226, 232, 240, 180))
        p.setFont(QtGui.QFont("Segoe UI", 7))
        p.drawText(QtCore.QRectF(24, 136, 258, 16), QtCore.Qt.AlignCenter, f"{self.gregorian_date}  •  {self.hijri_date}")

        # 5. Bottom 6 prayer cards
        cards = [
            (tr("imsak"), self.prayer_times.get("imsak", "--:--"), "imsak"),
            (tr("gunes"), self.prayer_times.get("gunes", "--:--"), "gunes"),
            (tr("ogle"), self.prayer_times.get("ogle", "--:--"), "ogle"),
            (tr("ikindi"), self.prayer_times.get("ikindi", "--:--"), "ikindi"),
            (tr("aksam"), self.prayer_times.get("aksam", "--:--"), "aksam"),
            (tr("yatsi"), self.prayer_times.get("yatsi", "--:--"), "yatsi"),
        ]

        start_x, start_y = 12.0, 176.0
        card_w, card_h = 89.0, 82.0
        gap_x, gap_y = 7.0, 10.0
        accent = palette["accent"]

        for idx, (label, time_val, key) in enumerate(cards):
            row = idx // 3
            col = idx % 3
            kx = start_x + col * (card_w + gap_x)
            ky = start_y + row * (card_h + gap_y)
            card_rect = QtCore.QRectF(kx, ky, card_w, card_h)

            is_active = key == self.active_prayer
            if is_active:
                pulse = (math.sin(self.anim_phase) + 1.0) * 0.5
                border_alpha = int(180 + 75 * pulse)
                p.setPen(QtGui.QPen(QtGui.QColor(accent.red(), accent.green(), accent.blue(), border_alpha), 2.0))
                p.setBrush(QtGui.QColor(gr, gg, gb, 225))
            else:
                p.setPen(QtGui.QPen(palette["cardBorder"], 1))
                p.setBrush(QtGui.QColor(gr, gg, gb, 150))

            p.drawRoundedRect(card_rect, 10, 10)

            p.setPen(accent if is_active else QtGui.QColor(203, 213, 225))
            p.setFont(QtGui.QFont("Segoe UI", 9, QtGui.QFont.Bold if is_active else QtGui.QFont.Normal))
            p.drawText(QtCore.QRectF(kx + 4, ky + 12, card_w - 8, 20), QtCore.Qt.AlignCenter, label)

            p.setPen(QtGui.QColor(255, 255, 255))
            p.setFont(QtGui.QFont("Segoe UI", 14, QtGui.QFont.Bold))
            p.drawText(QtCore.QRectF(kx + 4, ky + 36, card_w - 8, 28), QtCore.Qt.AlignCenter, time_val)


# Backward compatibility aliases
VakitSaatiWidget = PrayerClockWidget
GokyuzuWidget = SkyWidget
