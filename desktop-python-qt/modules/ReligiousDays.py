# -*- coding: utf-8 -*-

from contextlib import closing
import datetime
import sqlite3

from PyQt5 import QtCore, QtGui, QtWidgets

import modules.PyVakitci_rc  # noqa: F401
from modules.Localization import get_language, tr

_CREATE_TABLE_SQL = """
CREATE TABLE IF NOT EXISTS religious_days (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    year INTEGER NOT NULL,
    hijri_day TEXT NOT NULL,
    hijri_month TEXT NOT NULL,
    hijri_year TEXT NOT NULL,
    gregorian_day TEXT NOT NULL,
    gregorian_month_year TEXT NOT NULL,
    weekday TEXT NOT NULL,
    religious_day TEXT NOT NULL
)
"""

_INSERT_SQL = """
INSERT INTO religious_days (
    year, hijri_day, hijri_month, hijri_year,
    gregorian_day, gregorian_month_year, weekday, religious_day
) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
"""


def ensure_religious_days_table(db_path):
    """Ensure religious_days table exists and is seeded for all years in ReligiousDaysData."""
    if not db_path:
        return
    from modules.ReligiousDaysData import RELIGIOUS_DAYS_DATA

    with closing(sqlite3.connect(db_path)) as conn:
        with conn:
            conn.execute(_CREATE_TABLE_SQL)
            existing_years = {
                row[0]
                for row in conn.execute("SELECT DISTINCT year FROM religious_days")
            }
            rows = [
                (
                    int(r["year"]),
                    r["hijri_day"],
                    r["hijri_month"],
                    r["hijri_year"],
                    r["gregorian_day"],
                    r["gregorian_month_year"],
                    r["weekday"],
                    r["religious_day"],
                )
                for r in RELIGIOUS_DAYS_DATA
                if int(r["year"]) not in existing_years
            ]
            if rows:
                conn.executemany(_INSERT_SQL, rows)


_TR_MONTHS = {
    "OCAK": 1, "ŞUBAT": 2, "MART": 3, "NİSAN": 4,
    "MAYIS": 5, "HAZİRAN": 6, "TEMMUZ": 7, "AĞUSTOS": 8,
    "EYLÜL": 9, "EKİM": 10, "KASIM": 11, "ARALIK": 12,
}

_RELIGIOUS_DISPLAY_MAP = {
    "ÜÇ AYLARIN BAŞLANGICI": "Üç Aylar'ın Başlangıcı",
    "REGAİB KANDİLİ": "Regaib Kandili",
    "MİRAC KANDİLİ": "Miraç Kandili",
    "BERAT KANDİLİ": "Berat Kandili",
    "MEVLİD KANDİLİ": "Mevlid Kandili",
    "MEVLİT KANDİLİ": "Mevlid Kandili",
    "RAMAZAN BAŞLANGICI": "Ramazan'ın Başlangıcı",
    "KADİR GECESİ": "Kadir Gecesi",
    "AREFE": "Arefe",
    "RAMAZAN BAY. AREFESİ": "Arefe",
    "KURBAN BAY. AREFESİ": "Arefe",
    "HİCRİ YILBAŞI": "Hicri Yılbaşı",
    "AŞURE GÜNÜ": "Aşure Günü",
    "RAMAZAN BAYRAMI (1. Gün)": "Ramazan Bayramı (1. gün)",
    "RAMAZAN BAYRAMI (2. Gün)": "Ramazan Bayramı (2. gün)",
    "RAMAZAN BAYRAMI (3. Gün)": "Ramazan Bayramı (3. gün)",
    "RAMAZAN BAYRAMI 1. Gün": "Ramazan Bayramı (1. gün)",
    "RAMAZAN BAYRAMI 2. Gün": "Ramazan Bayramı (2. gün)",
    "RAMAZAN BAYRAMI 3. Gün": "Ramazan Bayramı (3. gün)",
    "KURBAN BAYRAMI (1. Gün)": "Kurban Bayramı (1. gün)",
    "KURBAN BAYRAMI (2. Gün)": "Kurban Bayramı (2. gün)",
    "KURBAN BAYRAMI (3. Gün)": "Kurban Bayramı (3. gün)",
    "KURBAN BAYRAMI (4. Gün)": "Kurban Bayramı (4. gün)",
    "KURBAN BAYRAMI 1. Gün": "Kurban Bayramı (1. gün)",
    "KURBAN BAYRAMI 2. Gün": "Kurban Bayramı (2. gün)",
    "KURBAN BAYRAMI 3. Gün": "Kurban Bayramı (3. gün)",
    "KURBAN BAYRAMI 4. Gün": "Kurban Bayramı (4. gün)",
}


def _parse_primary_gregorian_date(gregorian_day, gregorian_month_year):
    """Parse primary (year, month, day) from Diyanet table fields like '31/01' and 'EKİM/KASIM-2030'."""
    try:
        day_num = int(str(gregorian_day).split("/", 1)[0].strip())
        months_part, year_part = str(gregorian_month_year).rsplit("-", 1)
        month_name = months_part.split("/", 1)[0].strip().upper()
        month_num = _TR_MONTHS.get(month_name)
        if not month_num:
            return None
        return (int(year_part.strip()), month_num, day_num)
    except (ValueError, TypeError):
        return None


def get_religious_day_for_date(db_path, target_date):
    """Return formatted religious day name(s) for target_date if its year is in religious_days, else None."""
    target_key = (target_date.year, target_date.month, target_date.day)
    rows = None
    year_covered = False

    if db_path:
        try:
            ensure_religious_days_table(db_path)
            with closing(sqlite3.connect(db_path)) as conn:
                year_covered = conn.execute(
                    "SELECT 1 FROM religious_days WHERE year = ? LIMIT 1",
                    (target_date.year,),
                ).fetchone() is not None
                if year_covered:
                    rows = conn.execute(
                        "SELECT gregorian_day, gregorian_month_year, religious_day "
                        "FROM religious_days WHERE year = ? AND TRIM(religious_day) != '' ORDER BY id",
                        (target_date.year,),
                    ).fetchall()
        except sqlite3.Error:
            rows = None
            year_covered = False

    if not year_covered:
        from modules.ReligiousDaysData import RELIGIOUS_DAYS_DATA
        year_rows = [r for r in RELIGIOUS_DAYS_DATA if int(r["year"]) == target_date.year]
        if not year_rows:
            return None
        rows = [
            (r["gregorian_day"], r["gregorian_month_year"], r["religious_day"])
            for r in year_rows
            if r["religious_day"].strip()
        ]

    matches = []
    for g_day, g_my, rel_day in rows or []:
        if _parse_primary_gregorian_date(g_day, g_my) == target_key:
            raw = rel_day.strip()
            formatted = _RELIGIOUS_DISPLAY_MAP.get(raw, raw)
            if formatted not in matches:
                matches.append(formatted)
    return " / ".join(matches)


def _upper_localized(text):
    return text.replace("i", "İ").upper() if get_language() == "tr" else text.upper()


class ReligiousDaysDialog(QtWidgets.QDialog):
    """Diyanet-style Religious Days dialog backed by SQLite."""

    def __init__(self, db_path, parent=None):
        super().__init__(parent)
        self.db_path = db_path
        self.setWindowTitle(tr("dini_gunler"))
        self.setWindowIcon(QtGui.QIcon(":/resimler/cami.ico"))
        self.resize(760, 580)
        self._center_on_screen()

        app = QtWidgets.QApplication.instance()
        self._is_dark = bool(app and "QDialog" in app.styleSheet())

        self._build_ui()
        self._populate_years()

    def _center_on_screen(self):
        screen = QtWidgets.QDesktopWidget().screenGeometry()
        self.move((screen.width() - self.width()) // 2, (screen.height() - self.height()) // 2)

    def _build_ui(self):
        layout = QtWidgets.QVBoxLayout(self)
        layout.setContentsMargins(12, 12, 12, 12)
        layout.setSpacing(10)

        top_bar = QtWidgets.QHBoxLayout()
        top_bar.addSpacing(90)
        top_bar.addStretch()

        self.title_label = QtWidgets.QLabel(self)
        title_font = QtGui.QFont("Arial", 13, QtGui.QFont.Bold)
        self.title_label.setFont(title_font)
        self.title_label.setAlignment(QtCore.Qt.AlignCenter)
        accent = "#34d399" if self._is_dark else "#0f766e"
        self.title_label.setStyleSheet(f"color: {accent};")
        top_bar.addWidget(self.title_label)

        top_bar.addStretch()

        self.year_combo = QtWidgets.QComboBox(self)
        self.year_combo.setFixedWidth(90)
        self.year_combo.setFont(QtGui.QFont("Arial", 10, QtGui.QFont.Bold))
        self.year_combo.currentIndexChanged.connect(self._on_year_changed)
        top_bar.addWidget(self.year_combo)

        layout.addLayout(top_bar)

        self.table = QtWidgets.QTableWidget(self)
        self.table.setColumnCount(7)
        self.table.setEditTriggers(QtWidgets.QAbstractItemView.NoEditTriggers)
        self.table.setAlternatingRowColors(True)
        self.table.setSelectionBehavior(QtWidgets.QAbstractItemView.SelectRows)
        self.table.setSelectionMode(QtWidgets.QAbstractItemView.SingleSelection)
        self.table.verticalHeader().setVisible(False)
        self.table.horizontalHeader().setVisible(False)
        self.table.setFont(QtGui.QFont("Arial", 9))

        if self._is_dark:
            self.table.setStyleSheet(
                "QTableWidget { background-color: #12211d; alternate-background-color: #172a25; "
                "color: #e6f4ea; gridline-color: #24443b; border: 1px solid #24443b; }"
                "QTableWidget::item:selected { background-color: #10b981; color: #ffffff; }"
            )

        header = self.table.horizontalHeader()
        col_widths = (56, 118, 52, 56, 118, 132)
        for col, width in enumerate(col_widths):
            header.setSectionResizeMode(col, QtWidgets.QHeaderView.Fixed)
            self.table.setColumnWidth(col, width)
        header.setSectionResizeMode(6, QtWidgets.QHeaderView.Stretch)

        layout.addWidget(self.table)

    def _populate_years(self):
        years = []
        if self.db_path:
            try:
                with closing(sqlite3.connect(self.db_path)) as conn:
                    years = [
                        row[0]
                        for row in conn.execute(
                            "SELECT DISTINCT year FROM religious_days ORDER BY year"
                        ).fetchall()
                    ]
            except sqlite3.Error:
                years = []

        self.year_combo.blockSignals(True)
        self.year_combo.clear()
        for y in years:
            self.year_combo.addItem(str(y), y)

        if not years:
            self.year_combo.blockSignals(False)
            self.title_label.setText(tr("dini_gunler"))
            self._load_year(None)
            return

        current_year = datetime.date.today().year
        idx = self.year_combo.findData(current_year)
        if idx < 0:
            idx = min(range(len(years)), key=lambda i: abs(years[i] - current_year))
        self.year_combo.setCurrentIndex(idx)
        self.year_combo.blockSignals(False)
        self._load_year(self.year_combo.currentData())

    def _on_year_changed(self, _index):
        self._load_year(self.year_combo.currentData())

    def _make_header_item(self, text, bg_color, fg_color):
        item = QtWidgets.QTableWidgetItem(text)
        item.setTextAlignment(QtCore.Qt.AlignCenter)
        item.setFont(QtGui.QFont("Arial", 9, QtGui.QFont.Bold))
        item.setBackground(QtGui.QBrush(bg_color))
        item.setForeground(QtGui.QBrush(fg_color))
        item.setFlags(item.flags() & ~QtCore.Qt.ItemIsSelectable)
        return item

    def _load_year(self, year):
        if year is not None:
            self.title_label.setText(tr("dini_gunler_listesi").replace("%1", str(year)))

        rows = []
        if year is not None and self.db_path:
            try:
                with closing(sqlite3.connect(self.db_path)) as conn:
                    rows = conn.execute(
                        "SELECT hijri_day, hijri_month, hijri_year, gregorian_day, "
                        "gregorian_month_year, weekday, religious_day "
                        "FROM religious_days WHERE year = ? ORDER BY id",
                        (year,),
                    ).fetchall()
            except sqlite3.Error:
                rows = []

        self.table.clearSpans()
        self.table.setRowCount(2 + len(rows))

        if self._is_dark:
            top_bg, sub_bg, hdr_fg = QtGui.QColor("#1e3a34"), QtGui.QColor("#243b3a"), QtGui.QColor("#e6f4ea")
            hi_bg, hi_fg = QtGui.QColor("#1b3b2f"), QtGui.QColor("#fbbf24")
        else:
            top_bg, sub_bg, hdr_fg = QtGui.QColor("#0f766e"), QtGui.QColor("#e2e8f0"), QtGui.QColor("#ffffff")
            sub_fg = QtGui.QColor("#0f172a")
            hi_bg, hi_fg = QtGui.QColor("#fef3c7"), QtGui.QColor("#92400e")

        sub_header_fg = hdr_fg if self._is_dark else sub_fg

        # Row 0: Grouped Diyanet headers
        self.table.setSpan(0, 0, 1, 3)
        self.table.setSpan(0, 3, 1, 4)
        self.table.setItem(0, 0, self._make_header_item(tr("hicri_tarihler"), top_bg, hdr_fg))
        self.table.setItem(0, 3, self._make_header_item(tr("miladi_tarihler"), top_bg, hdr_fg))
        self.table.setRowHeight(0, 28)

        # Row 1: Column subheaders
        subheaders = (
            tr("gun"),
            tr("ay"),
            tr("yil"),
            tr("gun"),
            tr("ay_yil"),
            tr("haftanin_gunu"),
            _upper_localized(tr("dini_gunler")),
        )
        for col, text in enumerate(subheaders):
            self.table.setItem(1, col, self._make_header_item(text, sub_bg, sub_header_fg))
        self.table.setRowHeight(1, 26)

        # Row 2+: Data rows
        bold_font = QtGui.QFont("Arial", 9, QtGui.QFont.Bold)
        for idx, record in enumerate(rows):
            r = idx + 2
            is_special = bool(record[6] and record[6].strip())
            for col, value in enumerate(record):
                item = QtWidgets.QTableWidgetItem(str(value))
                align = QtCore.Qt.AlignLeft | QtCore.Qt.AlignVCenter if col == 6 else QtCore.Qt.AlignCenter
                item.setTextAlignment(align)
                if is_special:
                    item.setFont(bold_font)
                    item.setBackground(QtGui.QBrush(hi_bg))
                    if col == 6:
                        item.setForeground(QtGui.QBrush(hi_fg))
                self.table.setItem(r, col, item)
            self.table.setRowHeight(r, 25)
