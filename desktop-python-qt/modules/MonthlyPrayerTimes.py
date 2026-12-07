# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

import sqlite3
from PyQt5 import QtCore, QtGui, QtWidgets
from modules.Ui_PrayerTimes import Ui_Dialog
from modules.Localization import tr

class MonthlyPrayerTimes(QtWidgets.QDialog, Ui_Dialog):
    """Dialog showing monthly prayer times table loaded from SQLite database."""
    databaseExists = None
    veritabaniVarmi = None

    def __init__(self, db_file_path, parent=None):
        super().__init__(parent)
        self.setupUi(self)
        self.setWindowTitle(tr("aylik_vakitler"))
        self.tableView.setCornerButtonEnabled(False)
        
        db_file = QtCore.QFile(db_file_path)
        self.index = 0
        self.showPrayerTimes(db_file)
        
    def showPrayerTimes(self, db_file):
        """Load and display records from the database table."""
        if QtCore.QFile.exists(db_file) and db_file.size() > 0:
            if self.connectDatabase(db_file.fileName()):
                try:
                    records = self.fetchAllRecords()
                    if not records:
                        raise ValueError("Table is empty")
                    self.createTableModel(len(records))
                    self.fillTable(records)
                    self.exec_()
                    MonthlyPrayerTimes.databaseExists = True
                    MonthlyPrayerTimes.veritabaniVarmi = True
                except Exception:
                    QtWidgets.QMessageBox.information(
                        self,
                        "Information",
                        "Monthly prayer times database is empty. Database will be updated when closed.",
                        QtWidgets.QMessageBox.Ok
                    )
                    MonthlyPrayerTimes.databaseExists = False
                    MonthlyPrayerTimes.veritabaniVarmi = False
                finally:
                    if hasattr(self, "connection") and self.connection:
                        self.connection.close()
        else:
            MonthlyPrayerTimes.databaseExists = False
            MonthlyPrayerTimes.veritabaniVarmi = False
            
    def createTableModel(self, row_count=30):
        """Initialize table model with column headers."""
        self.rowCount = row_count
        self.colCount = 8
        self.model = QtGui.QStandardItemModel(self.rowCount, self.colCount)
        
        sehir_baslik = tr("sehir").replace(":", "").strip()
        column_names = [
            sehir_baslik, tr("tarih"), tr("imsak"), tr("gunes"),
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
    
    def fetchAllRecords(self):
        """Fetch all prayer time rows."""
        tablolar = {
            r[0] for r in self.cursor.execute(
                "SELECT name FROM sqlite_master WHERE type='table' AND name IN ('prayertimes', 'namazvakitleri')"
            ).fetchall()
        }
        if "prayertimes" not in tablolar and "namazvakitleri" in tablolar:
            self.cursor.execute("ALTER TABLE namazvakitleri RENAME TO prayertimes")
            self.connection.commit()
        self.cursor.execute("SELECT * FROM prayertimes")
        return self.cursor.fetchall()
    
    def fillTable(self, records):
        """Populate standard item model with records."""
        for row in range(len(records)):
            col_offset = 1 if len(records[row]) >= 9 else 0
            for col in range(min(self.colCount, len(records[row]) - col_offset)):
                item = QtGui.QStandardItem(str(records[row][col + col_offset]))
                self.model.setItem(row, col, item)
                
        self.cursor.close()
        self.connection.close()

    # Backward compatibility aliases
    def vakitleriGoster(self, f): return self.showPrayerTimes(f)
    def tabloModeliniOlustur(self, r=30): return self.createTableModel(r)
    def veritabaninaBaglan(self, p): return self.connectDatabase(p)
    def veritabanindakiTumBilgileriCek(self): return self.fetchAllRecords()
    def tabloyuDoldur(self, d): return self.fillTable(d)

# Backward compatibility alias
AylikVakitler = MonthlyPrayerTimes
