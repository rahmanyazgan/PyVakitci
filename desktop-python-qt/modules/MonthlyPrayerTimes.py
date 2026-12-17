# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

import datetime
import sqlite3
from PyQt5 import QtCore, QtGui, QtWidgets
from modules.Ui_PrayerTimes import Ui_Dialog
from modules.Localization import get_language, tr


class MonthlyPrayerTimes(QtWidgets.QDialog, Ui_Dialog):
    """Dialog showing yearly prayer times filtered by month from SQLite database."""
    databaseExists = None
    veritabaniVarmi = None

    def __init__(self, db_file_path, parent=None):
        super().__init__(parent)
        self.setupUi(self)
        self.setWindowTitle(tr("aylik_vakitler"))
        self.setWindowIcon(QtGui.QIcon(":/resimler/cami.ico"))
        self.titleLabel.setText(tr("aylik_vakitler"))

        app = QtWidgets.QApplication.instance()
        is_dark = bool(app and "QDialog" in app.styleSheet())
        accent = "#34d399" if is_dark else "#0f766e"
        self.titleLabel.setStyleSheet(f"color: {accent};")

        self.tableView.horizontalHeader().setSectionResizeMode(QtWidgets.QHeaderView.Stretch)
        self.tableView.verticalHeader().setSectionResizeMode(QtWidgets.QHeaderView.Fixed)
        self.tableView.verticalHeader().setDefaultSectionSize(26)

        self.connection = None
        self.cursor = None
        self._has_id = False
        self._use_explicit_cols = False

        self.monthComboBox.currentIndexChanged.connect(self._on_month_changed)

        db_file = QtCore.QFile(db_file_path)
        self.index = 0
        self.showPrayerTimes(db_file)

    @staticmethod
    def _parse_year_month(date_str):
        text = str(date_str or "").strip()
        if "." in text:
            parts = text.split(".")
            if len(parts) == 3 and parts[1].isdigit() and parts[2].isdigit():
                return int(parts[2]), int(parts[1])
        elif "-" in text:
            parts = text.split("-")
            if len(parts) == 3 and parts[0].isdigit() and parts[1].isdigit():
                return int(parts[0]), int(parts[1])
        return None

    @staticmethod
    def _format_month_label(year, month):
        locale = QtCore.QLocale(get_language())
        name = locale.standaloneMonthName(month) or str(month)
        if name:
            name = name[0].upper() + name[1:]
        return f"{name} {year}"

    def _populate_months(self):
        self.monthComboBox.blockSignals(True)
        self.monthComboBox.clear()

        self.cursor.execute("SELECT DISTINCT tarih FROM prayertimes")
        ym_set = set()
        for (date_val,) in self.cursor.fetchall():
            parsed = self._parse_year_month(date_val)
            if parsed:
                ym_set.add(parsed)

        sorted_ym = sorted(ym_set)
        for year, month in sorted_ym:
            self.monthComboBox.addItem(self._format_month_label(year, month), year * 100 + month)

        today = datetime.date.today()
        current_key = today.year * 100 + today.month
        target_idx = self.monthComboBox.findData(current_key)
        if target_idx < 0:
            for idx in range(self.monthComboBox.count()):
                data = self.monthComboBox.itemData(idx)
                if data is not None and (data % 100) == today.month:
                    target_idx = idx
                    break
        if target_idx < 0 and self.monthComboBox.count() > 0:
            target_idx = 0

        if target_idx >= 0:
            self.monthComboBox.setCurrentIndex(target_idx)

        self.monthComboBox.blockSignals(False)
        return sorted_ym

    def _on_month_changed(self, index):
        if index < 0 or not self.connection:
            return
        key = self.monthComboBox.itemData(index)
        if not key:
            return
        year, month = divmod(key, 100)
        records = self.fetchMonthRecords(year, month)
        self.createTableModel(len(records))
        self.fillTable(records)

    def showPrayerTimes(self, db_file):
        """Load available months and display the current month's records from the database."""
        if QtCore.QFile.exists(db_file) and db_file.size() > 0:
            if self.connectDatabase(db_file.fileName()):
                try:
                    self._prepare_table_schema()
                    months = self._populate_months()
                    if not months:
                        raise ValueError("Table is empty")

                    key = self.monthComboBox.currentData()
                    year, month = divmod(key, 100)
                    records = self.fetchMonthRecords(year, month)
                    if not records:
                        raise ValueError("Month is empty")

                    self.createTableModel(len(records))
                    self.fillTable(records)
                    self.exec_()
                    MonthlyPrayerTimes.databaseExists = True
                    MonthlyPrayerTimes.veritabaniVarmi = True
                except Exception:
                    QtWidgets.QMessageBox.information(
                        self,
                        "Information",
                        "Yearly prayer times database is empty. Database will be updated when closed.",
                        QtWidgets.QMessageBox.Ok,
                    )
                    MonthlyPrayerTimes.databaseExists = False
                    MonthlyPrayerTimes.veritabaniVarmi = False
                finally:
                    if self.connection:
                        self.connection.close()
                        self.connection = None
        else:
            MonthlyPrayerTimes.databaseExists = False
            MonthlyPrayerTimes.veritabaniVarmi = False

    def createTableModel(self, row_count=30):
        """Initialize table model with column headers."""
        self.rowCount = row_count
        self.colCount = 8
        self.model = QtGui.QStandardItemModel(self.rowCount, self.colCount)

        city_header = tr("sehir").replace(":", "").strip()
        column_names = [
            city_header, tr("tarih"), tr("imsak"), tr("gunes"),
            tr("ogle"), tr("ikindi"), tr("aksam"), tr("yatsi"),
        ]

        for idx, col_name in enumerate(column_names):
            self.model.setHorizontalHeaderItem(idx, QtGui.QStandardItem(col_name))

        self.tableView.setModel(self.model)

    def connectDatabase(self, db_path):
        """Connect to SQLite database."""
        try:
            self.connection = sqlite3.connect(db_path)
            self.cursor = self.connection.cursor()
            return True
        except sqlite3.OperationalError:
            print("Database not found.")
            MonthlyPrayerTimes.databaseExists = False
            MonthlyPrayerTimes.veritabaniVarmi = False
            return False

    def _prepare_table_schema(self):
        tables = {
            r[0] for r in self.cursor.execute(
                "SELECT name FROM sqlite_master WHERE type='table' AND name IN ('prayertimes', 'namazvakitleri')"
            ).fetchall()
        }
        if "prayertimes" not in tables and "namazvakitleri" in tables:
            self.cursor.execute("ALTER TABLE namazvakitleri RENAME TO prayertimes")
            self.connection.commit()
        cols = [r[1].lower() for r in self.cursor.execute("PRAGMA table_info(prayertimes)").fetchall()]
        self._has_id = bool(cols and cols[0] == "id")
        expected = {"sehir", "tarih", "imsak", "gunes", "ogle", "ikindi", "aksam", "yatsi"}
        self._use_explicit_cols = expected.issubset(set(cols))

    def fetchMonthRecords(self, year, month):
        """Fetch only the selected month's prayer time rows from SQLite."""
        dot_padded = f"%.{month:02d}.{year}"
        dot_short = f"%.{month}.{year}"
        iso_padded = f"{year}-{month:02d}-%"

        select_sql = (
            "SELECT sehir, tarih, imsak, gunes, ogle, ikindi, aksam, yatsi "
            if self._use_explicit_cols
            else "SELECT * "
        )
        self.cursor.execute(
            f"{select_sql}FROM prayertimes WHERE tarih LIKE ? OR tarih LIKE ? OR tarih LIKE ?",
            (dot_padded, dot_short, iso_padded),
        )
        return self.cursor.fetchall()

    def fetchAllRecords(self):
        """Fetch all prayer time rows."""
        self._prepare_table_schema()
        self.cursor.execute("SELECT * FROM prayertimes")
        return self.cursor.fetchall()

    def fillTable(self, records):
        """Populate standard item model with records and highlight today if visible."""
        col_offset = 0 if self._use_explicit_cols else (1 if getattr(self, "_has_id", False) else 0)
        today = datetime.date.today()
        today_dot = today.strftime("%d.%m.%Y")
        today_iso = today.strftime("%Y-%m-%d")
        today_row = -1

        for row in range(len(records)):
            date_val = str(records[row][1 + col_offset]).strip()
            if date_val in (today_dot, today_iso):
                today_row = row
            for col in range(min(self.colCount, len(records[row]) - col_offset)):
                item = QtGui.QStandardItem(str(records[row][col + col_offset]))
                if row == today_row:
                    font = item.font()
                    font.setBold(True)
                    item.setFont(font)
                self.model.setItem(row, col, item)

        if today_row >= 0:
            self.tableView.selectRow(today_row)

    # Backward compatibility aliases
    def vakitleriGoster(self, f): return self.showPrayerTimes(f)
    def tabloModeliniOlustur(self, r=30): return self.createTableModel(r)
    def veritabaninaBaglan(self, p): return self.connectDatabase(p)
    def veritabanindakiTumBilgileriCek(self): return self.fetchAllRecords()
    def tabloyuDoldur(self, d): return self.fillTable(d)


# Backward compatibility alias
AylikVakitler = MonthlyPrayerTimes
