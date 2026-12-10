#include "Dialogs.h"
#include "Localization.h"
#include "PrayerTimes.h"
#include <QHeaderView>
#include <QSqlDatabase>
#include <QSqlQuery>
#include <QSqlRecord>
#include <QVBoxLayout>
#include <QHBoxLayout>
#include <QComboBox>
#include <QDate>
#include <QIcon>
#include <QLabel>
#include <QTabWidget>
#include <QPushButton>
#include <QShortcut>
#include <QGuiApplication>
#include <QScreen>
#include <QApplication>

MonthlyPrayerTimesDialog::MonthlyPrayerTimesDialog(const QString& dbPath, QWidget* parent)
    : QDialog(parent) {
    setObjectName("Vakitler");
    resize(720, 550);
    setMinimumSize(720, 550);
    setMaximumSize(720, 550);
    setWindowTitle(Localization::tr("aylik_vakitler"));
    setWindowIcon(QIcon(":/resimler/cami.ico"));

    QFont font("Arial", 10);
    setFont(font);

    QVBoxLayout* layout = new QVBoxLayout(this);
    layout->setContentsMargins(0, 0, 0, 0);

    m_tableView = new QTableView(this);
    m_tableView->setFont(font);
    m_tableView->setEditTriggers(QAbstractItemView::NoEditTriggers);
    m_tableView->setAlternatingRowColors(true);
    m_tableView->setSelectionMode(QAbstractItemView::SingleSelection);
    m_tableView->setSelectionBehavior(QAbstractItemView::SelectRows);
    m_tableView->setCornerButtonEnabled(false);
    m_tableView->setObjectName("vakitler_tableView");
    layout->addWidget(m_tableView);

    QShortcut* esc = new QShortcut(QKeySequence(Qt::Key_Escape), this);
    connect(esc, &QShortcut::activated, this, &QDialog::close);

    QSqlDatabase db;
    if (QSqlDatabase::contains("PyVakitciConnection")) {
        db = QSqlDatabase::database("PyVakitciConnection");
    } else {
        db = QSqlDatabase::addDatabase("QSQLITE", "PyVakitciAylikConn");
        db.setDatabaseName(dbPath);
        db.open();
    }

    QSqlQuery query(db);
    bool queryOk = query.exec("SELECT sehir, tarih, imsak, gunes, ogle, ikindi, aksam, yatsi FROM prayertimes");
    int colOffset = 0;
    if (!queryOk) {
        queryOk = query.exec("SELECT * FROM prayertimes");
        if (!queryOk) {
            hasDatabase = false;
            return;
        }
        colOffset = (query.record().count() >= 9) ? 1 : 0;
    }

    QList<QStringList> rows;
    while (query.next()) {
        QStringList row;
        for (int i = 0; i < 8; ++i) {
            row.append(query.value(i + colOffset).toString());
        }
        rows.append(row);
    }

    if (rows.isEmpty()) {
        hasDatabase = false;
        return;
    }
    rowCount = rows.size();

    QString cityHeader = Localization::tr("sehir");
    cityHeader.remove(':');
    cityHeader = cityHeader.trimmed();
    QStringList headers = {
        cityHeader, Localization::tr("tarih"), Localization::tr("imsak"),
        Localization::tr("gunes"), Localization::tr("ogle"), Localization::tr("ikindi"),
        Localization::tr("aksam"), Localization::tr("yatsi")
    };
    m_model = new QStandardItemModel(rows.size(), 8, this);
    m_model->setHorizontalHeaderLabels(headers);

    for (int r = 0; r < rows.size(); ++r) {
        for (int c = 0; c < 8; ++c) {
            QStandardItem* item = new QStandardItem(rows[r][c]);
            item->setTextAlignment(Qt::AlignLeft | Qt::AlignVCenter);
            m_model->setItem(r, c, item);
        }
    }

    m_tableView->setModel(m_model);
    QHeaderView* hh = m_tableView->horizontalHeader();
    QHeaderView* vh = m_tableView->verticalHeader();
    hh->setSectionResizeMode(QHeaderView::Stretch);
    hh->setMinimumSectionSize(70);
    vh->setSectionResizeMode(QHeaderView::Fixed);
    vh->setDefaultSectionSize(28);

    if (QScreen* screen = QGuiApplication::primaryScreen()) {
        QRect g = screen->geometry();
        move((g.width() - width()) / 2, (g.height() - height()) / 2);
    }
}

ReligiousDaysDialog::ReligiousDaysDialog(const QString& dbPath, QWidget* parent)
    : QDialog(parent), m_dbPath(dbPath) {
    setObjectName("DiniGunler");
    resize(760, 580);
    setMinimumSize(700, 480);
    setWindowTitle(Localization::tr("dini_gunler"));
    setWindowIcon(QIcon(":/resimler/cami.ico"));

    QFont baseFont("Arial", 10);
    setFont(baseFont);

    const bool isDarkTheme = qApp && qApp->styleSheet().contains("QDialog");
    const QString titleColor = isDarkTheme ? "#60a5fa" : "#991b1b";

    QVBoxLayout* mainLayout = new QVBoxLayout(this);
    mainLayout->setContentsMargins(12, 10, 12, 12);
    mainLayout->setSpacing(8);

    QHBoxLayout* topBar = new QHBoxLayout();
    topBar->setSpacing(8);

    m_titleLabel = new QLabel(this);
    m_titleLabel->setAlignment(Qt::AlignCenter);
    QFont titleFont("Arial", 13, QFont::Bold);
    m_titleLabel->setFont(titleFont);
    m_titleLabel->setStyleSheet("color: " + titleColor + ";");

    m_yearCombo = new QComboBox(this);
    m_yearCombo->setFixedWidth(90);
    m_yearCombo->setFont(QFont("Arial", 10, QFont::Bold));

    topBar->addStretch(1);
    topBar->addWidget(m_titleLabel);
    topBar->addStretch(1);
    topBar->addWidget(m_yearCombo);
    mainLayout->addLayout(topBar);

    m_table = new QTableWidget(this);
    m_table->setColumnCount(7);
    m_table->setFont(baseFont);
    m_table->setEditTriggers(QAbstractItemView::NoEditTriggers);
    m_table->setAlternatingRowColors(true);
    m_table->setSelectionMode(QAbstractItemView::SingleSelection);
    m_table->setSelectionBehavior(QAbstractItemView::SelectRows);
    m_table->verticalHeader()->setVisible(false);
    m_table->horizontalHeader()->setVisible(false);
    m_table->setShowGrid(true);

    QHeaderView* hh = m_table->horizontalHeader();
    hh->setSectionResizeMode(QHeaderView::Interactive);
    m_table->setColumnWidth(0, 60);
    m_table->setColumnWidth(1, 125);
    m_table->setColumnWidth(2, 55);
    m_table->setColumnWidth(3, 60);
    m_table->setColumnWidth(4, 110);
    m_table->setColumnWidth(5, 115);
    hh->setSectionResizeMode(6, QHeaderView::Stretch);
    mainLayout->addWidget(m_table);

    QShortcut* esc = new QShortcut(QKeySequence(Qt::Key_Escape), this);
    connect(esc, &QShortcut::activated, this, &QDialog::close);

    QSqlDatabase db = openDatabase();
    PrayerTimes::ensureReligiousDaysSeeded(db);

    QSqlQuery yq(db);
    if (yq.exec("SELECT DISTINCT year FROM religious_days ORDER BY year")) {
        while (yq.next()) {
            int y = yq.value(0).toInt();
            m_yearCombo->addItem(QString::number(y), y);
        }
    }

    int targetIdx = m_yearCombo->findData(QDate::currentDate().year());
    if (targetIdx < 0 && m_yearCombo->count() > 0) {
        targetIdx = 0;
    }
    if (targetIdx >= 0) {
        m_yearCombo->setCurrentIndex(targetIdx);
        loadYear(m_yearCombo->currentData().toInt());
    }

    connect(m_yearCombo, QOverload<int>::of(&QComboBox::currentIndexChanged), this, [this](int idx) {
        if (idx >= 0) {
            loadYear(m_yearCombo->itemData(idx).toInt());
        }
    });

    if (QScreen* screen = QGuiApplication::primaryScreen()) {
        QRect g = screen->geometry();
        move((g.width() - width()) / 2, (g.height() - height()) / 2);
    }
}

QSqlDatabase ReligiousDaysDialog::openDatabase() {
    QSqlDatabase db;
    if (QSqlDatabase::contains("PyVakitciConnection")) {
        db = QSqlDatabase::database("PyVakitciConnection");
        if (db.databaseName() == m_dbPath) {
            if (!db.isOpen()) db.open();
            return db;
        }
    }
    if (QSqlDatabase::contains("PyVakitciReligiousConn")) {
        db = QSqlDatabase::database("PyVakitciReligiousConn");
        if (db.databaseName() != m_dbPath) {
            db.close();
            db.setDatabaseName(m_dbPath);
        }
    } else {
        db = QSqlDatabase::addDatabase("QSQLITE", "PyVakitciReligiousConn");
        db.setDatabaseName(m_dbPath);
    }
    if (!db.isOpen()) db.open();
    return db;
}

void ReligiousDaysDialog::loadYear(int year) {
    m_titleLabel->setText(Localization::tr("dini_gunler_listesi").arg(year));
    m_table->clearSpans();
    m_table->setRowCount(0);

    QSqlDatabase db = openDatabase();
    QSqlQuery query(db);
    query.prepare("SELECT hijri_day, hijri_month, hijri_year, gregorian_day, gregorian_month_year, weekday, religious_day "
                  "FROM religious_days WHERE year = :year ORDER BY id");
    query.bindValue(":year", year);

    QList<QStringList> rows;
    if (query.exec()) {
        while (query.next()) {
            QStringList r;
            for (int i = 0; i < 7; ++i) {
                r.append(query.value(i).toString());
            }
            rows.append(r);
        }
    }

    m_table->setRowCount(2 + rows.size());

    const bool isDark = qApp && qApp->styleSheet().contains("QDialog");
    const QColor hdrBg0 = isDark ? QColor("#1e3a5f") : QColor("#dbeafe");
    const QColor hdrFg0 = isDark ? QColor("#f8fafc") : QColor("#1e3a8a");
    const QColor hdrBg1 = isDark ? QColor("#273449") : QColor("#eff6ff");
    const QColor hdrFg1 = isDark ? QColor("#e2e8f0") : QColor("#1e293b");

    QFont hdrFont("Arial", 10, QFont::Bold);
    auto makeHeaderItem = [&](const QString& text, const QColor& bg, const QColor& fg) {
        QTableWidgetItem* item = new QTableWidgetItem(text);
        item->setFont(hdrFont);
        item->setTextAlignment(Qt::AlignCenter);
        item->setBackground(bg);
        item->setForeground(fg);
        item->setFlags(Qt::ItemIsEnabled);
        return item;
    };

    m_table->setSpan(0, 0, 1, 3);
    m_table->setSpan(0, 3, 1, 4);
    m_table->setItem(0, 0, makeHeaderItem(Localization::tr("hicri_tarihler"), hdrBg0, hdrFg0));
    m_table->setItem(0, 3, makeHeaderItem(Localization::tr("miladi_tarihler"), hdrBg0, hdrFg0));
    m_table->setRowHeight(0, 28);

    const QStringList subHeaders = {
        Localization::tr("gun"),
        Localization::tr("ay"),
        Localization::tr("yil"),
        Localization::tr("gun"),
        Localization::tr("ay_yil"),
        Localization::tr("haftanin_gunu"),
        Localization::tr("dini_gunler").toUpper()
    };
    for (int c = 0; c < 7; ++c) {
        m_table->setItem(1, c, makeHeaderItem(subHeaders[c], hdrBg1, hdrFg1));
    }
    m_table->setRowHeight(1, 26);

    QFont boldFont("Arial", 10, QFont::Bold);
    for (int i = 0; i < rows.size(); ++i) {
        const int r = i + 2;
        const QStringList& data = rows[i];
        const bool isSpecial = !data[6].trimmed().isEmpty();
        for (int c = 0; c < 7; ++c) {
            QTableWidgetItem* item = new QTableWidgetItem(data[c]);
            item->setTextAlignment(c == 6 ? (Qt::AlignLeft | Qt::AlignVCenter) : Qt::AlignCenter);
            if (isSpecial) {
                item->setFont(boldFont);
            }
            m_table->setItem(r, c, item);
        }
        m_table->setRowHeight(r, 26);
    }
}

AboutDialog::AboutDialog(QWidget* parent)
    : QDialog(parent) {
    setObjectName("Dialog");
    resize(418, 231);
    setMinimumSize(418, 231);
    setMaximumSize(418, 231);
    setWindowTitle(Localization::tr("hakkinda"));
    setWindowIcon(QIcon(":/resimler/hakkinda.png"));

    QFont font("Arial", 10);
    setFont(font);

    QLabel* logoLabel = new QLabel(this);
    logoLabel->setGeometry(12, 8, 48, 48);
    logoLabel->setPixmap(QPixmap(":/resimler/cami.ico"));
    logoLabel->setScaledContents(true);

    QLabel* titleLabel = new QLabel("PyVakitci 1.8", this);
    titleLabel->setGeometry(74, 21, 171, 31);
    QFont titleFont("Arial", 16, QFont::Bold);
    titleLabel->setFont(titleFont);

    QTabWidget* tabWidget = new QTabWidget(this);
    tabWidget->setGeometry(9, 60, 401, 130);
    QFont tabFont("Arial", 11);
    tabWidget->setFont(tabFont);

    const bool isDarkTheme = qApp && qApp->styleSheet().contains("QDialog");
    const QString linkColor = isDarkTheme ? "#60a5fa" : "#0000ff";

    QWidget* aboutTab = new QWidget();
    QLabel* aboutLabel = new QLabel(aboutTab);
    aboutLabel->setGeometry(14, 15, 365, 81);
    aboutLabel->setWordWrap(true);
    aboutLabel->setText(
        "<!DOCTYPE HTML PUBLIC \"-//W3C//DTD HTML 4.0//EN\" \"http://www.w3.org/TR/REC-html40/strict.dtd\">\n"
        "<html><head><meta name=\"qrichtext\" content=\"1\" /></head><body style=\" font-family:'Arial'; font-size:10pt;\">\n"
        "<p style=\" margin:0px;\"><span style=\" font-size:9pt;\">" + Localization::tr("hakkinda_aciklama") + "</span></p>\n"
        "<p style=\" margin-top:8px; margin-bottom:0px;\"><span style=\" font-size:9pt; font-weight:600;\">Web:</span>"
        "<span style=\" font-size:9pt;\"> </span><a href=\"https://github.com/rahmanyazgan/PyVakitci\">"
        "<span style=\" font-size:9pt; text-decoration: underline; color:" + linkColor + ";\">PyVakitci Projesi</span></a></p></body></html>"
    );
    aboutLabel->setOpenExternalLinks(true);
    tabWidget->addTab(aboutTab, Localization::tr("hakkinda"));

    QWidget* infoTab = new QWidget();
    QLabel* infoLabel = new QLabel(infoTab);
    infoLabel->setGeometry(14, 15, 365, 76);
    infoLabel->setWordWrap(true);
    infoLabel->setText(
        "<html><head/><body><p><span style=\" font-size:9pt;\">" + Localization::tr("oneri_sikayet") + "</span></p>"
        "<p><span style=\" font-size:9pt; font-weight:600;\">E-Posta:</span><span style=\" font-size:9pt;\"> </span>"
        "<a href=\"mailto:rahmanyazgan@gmail.com\"><span style=\" font-size:9pt; text-decoration: underline; color:" + linkColor + ";\">rahmanyazgan@gmail.com</span></a></p></body></html>"
    );
    infoLabel->setOpenExternalLinks(true);
    tabWidget->addTab(infoTab, Localization::tr("bilgilendirme"));

    QPushButton* closeBtn = new QPushButton(Localization::tr("cikis"), this);
    closeBtn->setGeometry(330, 196, 80, 28);
    QFont btnFont("Arial", 11);
    closeBtn->setFont(btnFont);
    closeBtn->setIcon(QIcon(":/resimler/cikis.png"));
    connect(closeBtn, &QPushButton::clicked, this, &QDialog::close);

    QShortcut* esc = new QShortcut(QKeySequence(Qt::Key_Escape), this);
    connect(esc, &QShortcut::activated, this, &QDialog::close);

    if (QScreen* screen = QGuiApplication::primaryScreen()) {
        QRect g = screen->geometry();
        move((g.width() - width()) / 2, (g.height() - height()) / 2);
    }
}
