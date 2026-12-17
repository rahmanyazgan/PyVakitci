#ifndef DIALOGS_H
#define DIALOGS_H

#include <QDialog>
#include <QTableView>
#include <QTableWidget>
#include <QStandardItemModel>
#include <QSqlDatabase>

class QLabel;
class QComboBox;

class MonthlyPrayerTimesDialog : public QDialog {
    Q_OBJECT
public:
    explicit MonthlyPrayerTimesDialog(const QString& dbPath, QWidget* parent = nullptr);
    bool hasDatabase = true;
    int rowCount = 0;

private:
    QSqlDatabase openDatabase();
    void loadMonth(int year, int month);

    QString m_dbPath;
    QComboBox* m_monthCombo = nullptr;
    QTableView* m_tableView = nullptr;
    QStandardItemModel* m_model = nullptr;
};

class ReligiousDaysDialog : public QDialog {
    Q_OBJECT
public:
    explicit ReligiousDaysDialog(const QString& dbPath, QWidget* parent = nullptr);

private:
    QSqlDatabase openDatabase();
    void loadYear(int year);

    QString m_dbPath;
    QLabel* m_titleLabel = nullptr;
    QComboBox* m_yearCombo = nullptr;
    QTableWidget* m_table = nullptr;
};

class AboutDialog : public QDialog {
    Q_OBJECT
public:
    explicit AboutDialog(QWidget* parent = nullptr);
};

#endif // DIALOGS_H
