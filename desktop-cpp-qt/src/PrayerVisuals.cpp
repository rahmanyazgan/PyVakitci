#include "PrayerVisuals.h"
#include "Localization.h"
#include <QPainter>
#include <QPainterPath>
#include <QTime>
#include <QToolTip>
#include <QHelpEvent>
#include <cmath>
#include <random>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

static int toMinutes(const QString& timeStr) {
    QString clean = timeStr;
    clean.remove("<font color='#FF0000'>");
    clean.remove("</font>");
    clean = clean.trimmed();
    QStringList parts = clean.split(":");
    if (parts.size() >= 2) {
        return parts[0].toInt() * 60 + parts[1].toInt();
    }
    return 0;
}

static double minutesToAngle(int minutes) {
    // 24-hour cycle: 24:00 at top (-90 deg), 12:00 at bottom (90 deg)
    return (static_cast<double>(minutes) / 1440.0) * 360.0 - 90.0;
}

static QString nextPrayerLabel(const QString& activePrayer, const QString& nextPrayerStr) {
    Q_UNUSED(nextPrayerStr);
    static const QMap<QString, QString> nextMap = {
        {"imsak", "gunes"}, {"sabah", "gunes"},  {"gunes", "ogle"},
        {"ogle", "ikindi"}, {"ikindi", "aksam"}, {"aksam", "yatsi"},
        {"yatsi", "imsak"}
    };
    QString key = nextMap.value(activePrayer.toLower(), "imsak");
    return Localization::formatRemainingTo(key);
}

struct SkyThemePalette {
    QColor bg0, bg1, bg2;
    QColor glass;
    QColor outerBorder, glassBorder, heroBorder, cardBorder, accent;
};

static SkyThemePalette skyThemePalette(const QString& theme) {
    if (theme == "zumrut") {
        return {QColor(5, 20, 15),        QColor(9, 48, 36),
                QColor(14, 70, 52),       QColor(6, 30, 22),
                QColor(28, 92, 70),       QColor(52, 211, 153, 75),
                QColor(52, 211, 153, 100), QColor(52, 211, 153, 55),
                QColor(52, 211, 153)};
    }
    if (theme == "kehribar") {
        return {QColor(18, 13, 10),       QColor(44, 28, 18),
                QColor(64, 38, 20),       QColor(30, 20, 14),
                QColor(120, 53, 15),      QColor(251, 191, 36, 70),
                QColor(251, 191, 36, 95), QColor(251, 191, 36, 50),
                QColor(245, 158, 11)};
    }
    if (theme == "koyu") {
        return {QColor(15, 15, 20),        QColor(26, 27, 36),
                QColor(38, 40, 50),        QColor(22, 22, 28),
                QColor(56, 56, 68),        QColor(148, 163, 184, 65),
                QColor(148, 163, 184, 90), QColor(148, 163, 184, 48),
                QColor(96, 165, 250)};
    }
    if (theme == "gece_mavisi") {
        return {QColor(11, 15, 25),       QColor(23, 37, 84),
                QColor(30, 27, 75),       QColor(15, 23, 42),
                QColor(30, 58, 138),      QColor(56, 189, 248, 70),
                QColor(56, 189, 248, 95), QColor(56, 189, 248, 50),
                QColor(56, 189, 248)};
    }
    return {QColor(11, 15, 25),        QColor(23, 37, 84),
            QColor(30, 27, 75),        QColor(15, 23, 42),
            QColor(255, 255, 255, 30), QColor(255, 255, 255, 60),
            QColor(255, 255, 255, 80), QColor(255, 255, 255, 45),
            QColor(251, 191, 36)};
}

// ----------------- PrayerClockWidget -----------------

PrayerClockWidget::PrayerClockWidget(QWidget* parent) : QWidget(parent) {
    setGeometry(10, 8, 306, 376);
    setObjectName("vakit_saati_widget");
}

void PrayerClockWidget::updateData(const PrayerDisplayData& data) {
    m_data = data;
    update();
}

void PrayerClockWidget::stepAnimation() {
    m_animPhase += 0.06;
    if (m_animPhase > 6.28318)
        m_animPhase -= 6.28318;
    update();
}

void PrayerClockWidget::paintEvent(QPaintEvent*) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    p.setRenderHint(QPainter::TextAntialiasing);

    bool isLight = (m_data.theme == "varsayilan");

    // 1. Background card
    QRectF bgRect(2, 2, 302, 372);
    if (isLight) {
        p.setPen(QPen(QColor(219, 227, 238), 1.2));
        p.setBrush(QColor(255, 255, 255));
    } else if (m_data.theme == "zumrut") {
        p.setPen(QPen(QColor(6, 78, 59), 1.2));
        p.setBrush(QColor(6, 32, 24));
    } else if (m_data.theme == "gece_mavisi") {
        p.setPen(QPen(QColor(30, 58, 138), 1.2));
        p.setBrush(QColor(10, 22, 40));
    } else if (m_data.theme == "kehribar") {
        p.setPen(QPen(QColor(120, 53, 15), 1.2));
        p.setBrush(QColor(36, 22, 14));
    } else { // koyu
        p.setPen(QPen(QColor(39, 39, 42), 1.2));
        p.setBrush(QColor(18, 18, 20));
    }
    p.drawRoundedRect(bgRect, 10, 10);

    // 2. Top header (Location, Date & Time)
    QString locationHeader =
        (m_data.city.isEmpty() || m_data.city == m_data.selectedLocation)
            ? m_data.country
            : QString("%1 • %2").arg(m_data.country, m_data.city);

    QString displayTime = m_data.currentTime;
    if (displayTime.split(":").size() < 3) {
        displayTime = QTime::currentTime().toString("hh:mm:ss");
    }

    QFont locationFont("Segoe UI", 8, QFont::Bold);
    QFont districtFont("Segoe UI", 12, QFont::Bold);
    QFont dateFont("Segoe UI", 8);

    if (isLight) {
        p.setPen(QColor(100, 116, 139));
        p.setFont(locationFont);
        p.drawText(QRectF(14, 10, 160, 15), Qt::AlignLeft | Qt::AlignVCenter, locationHeader);

        p.setPen(QColor(15, 23, 42));
        p.setFont(districtFont);
        p.drawText(QRectF(14, 25, 160, 22), Qt::AlignLeft | Qt::AlignVCenter, m_data.selectedLocation);

        p.setPen(QColor(71, 85, 105));
        p.setFont(dateFont);
        p.drawText(QRectF(140, 10, 150, 15), Qt::AlignRight | Qt::AlignVCenter, m_data.gregorianDate);
        p.drawText(QRectF(110, 25, 180, 15), Qt::AlignRight | Qt::AlignVCenter, m_data.hijriDate);
        p.drawText(QRectF(140, 40, 150, 15), Qt::AlignRight | Qt::AlignVCenter, displayTime);
    } else {
        p.setPen(QColor(148, 163, 184));
        p.setFont(locationFont);
        p.drawText(QRectF(14, 10, 160, 15), Qt::AlignLeft | Qt::AlignVCenter, locationHeader);

        p.setPen(QColor(248, 250, 252));
        p.setFont(districtFont);
        p.drawText(QRectF(14, 25, 160, 22), Qt::AlignLeft | Qt::AlignVCenter, m_data.selectedLocation);

        p.setPen(QColor(148, 163, 184));
        p.setFont(dateFont);
        p.drawText(QRectF(140, 10, 150, 15), Qt::AlignRight | Qt::AlignVCenter, m_data.gregorianDate);
        p.drawText(QRectF(110, 25, 180, 15), Qt::AlignRight | Qt::AlignVCenter, m_data.hijriDate);
        p.drawText(QRectF(140, 40, 150, 15), Qt::AlignRight | Qt::AlignVCenter, displayTime);
    }

    // 3. Prayer clock dial
    double cx = 153.0;
    double cy = 154.0;
    double outerRadius = 92.0;
    double innerRadius = 76.0;

    int fajrMin = toMinutes(m_data.prayerTimes.value("imsak", "06:00"));
    int sunriseMin = toMinutes(m_data.prayerTimes.value("gunes", "07:25"));
    int dhuhrMin = toMinutes(m_data.prayerTimes.value("ogle", "12:54"));
    int asrMin = toMinutes(m_data.prayerTimes.value("ikindi", "15:45"));
    int maghribMin = toMinutes(m_data.prayerTimes.value("aksam", "18:13"));
    int ishaMin = toMinutes(m_data.prayerTimes.value("yatsi", "19:33"));

    struct SliceInfo {
        QString key;
        int startMin;
        int endMin;
        QColor color;
        QString label;
    };

    QVector<SliceInfo> slices = {
        {"imsak", fajrMin, sunriseMin, QColor(249, 115, 22), "Sabah"},
        {"gunes", sunriseMin, dhuhrMin, QColor(14, 165, 233), "Güneş"},
        {"ogle", dhuhrMin, asrMin, QColor(234, 179, 8), "Öğle"},
        {"ikindi", asrMin, maghribMin, QColor(245, 158, 11), "İkindi"},
        {"aksam", maghribMin, ishaMin, QColor(168, 85, 247), "Akşam"},
        {"yatsi", ishaMin, fajrMin + 1440, QColor(59, 130, 246), "Yatsı"}
    };

    // Dial background ring
    QColor ringColor = isLight ? QColor(226, 232, 240) : QColor(39, 39, 42, 160);
    p.setPen(QPen(ringColor, 14, Qt::SolidLine, Qt::FlatCap));
    p.setBrush(Qt::NoBrush);
    double midRadius = (outerRadius + innerRadius) / 2.0;
    p.drawEllipse(QPointF(cx, cy), midRadius, midRadius);

    // Colored prayer arcs
    for (const auto& slice : slices) {
        int spanMin = slice.endMin - slice.startMin;
        if (spanMin < 0)
            spanMin += 1440;

        double startDeg = -minutesToAngle(slice.startMin);
        double spanDeg = -(static_cast<double>(spanMin) / 1440.0 * 360.0);

        bool isActive = (slice.key == m_data.activePrayer);
        double penWidth = isActive ? 15.0 : 13.0;
        QColor color = slice.color;
        if (isActive) {
            double pulse = (std::sin(m_animPhase) + 1.0) * 0.5;
            color.setAlpha(static_cast<int>(210 + 45 * pulse));
        } else {
            color.setAlpha(isLight ? 110 : 130);
        }

        p.setPen(QPen(color, penWidth, Qt::SolidLine, Qt::FlatCap));
        QRectF arcRect(cx - midRadius, cy - midRadius, midRadius * 2.0, midRadius * 2.0);
        p.drawArc(arcRect, static_cast<int>(startDeg * 16.0),
                  static_cast<int>(spanDeg * 16.0));
    }

    // Hour markers (06, 12, 18, 24)
    QFont hourFont("Segoe UI", 7, QFont::Bold);
    p.setFont(hourFont);
    struct HourMarker {
        int hour;
        QString text;
    };
    QVector<HourMarker> markers = {
        {0, "24"}, {6, "06"}, {12, "12"}, {18, "18"}
    };
    for (const auto& marker : markers) {
        double angleRad = minutesToAngle(marker.hour * 60) * (M_PI / 180.0);
        double tx = cx + (outerRadius + 10.0) * std::cos(angleRad);
        double ty = cy + (outerRadius + 10.0) * std::sin(angleRad);
        p.setPen(isLight ? QColor(100, 116, 139) : QColor(148, 163, 184));
        p.drawText(QRectF(tx - 12, ty - 8, 24, 16), Qt::AlignCenter, marker.text);
    }

    // Prayer time pins
    struct PinInfo {
        QString key;
        int minutes;
        QString label;
        QColor color;
    };
    QVector<PinInfo> pins = {
        {"imsak", fajrMin, Localization::tr("imsak"), QColor("#ea580c")},
        {"gunes", sunriseMin, Localization::tr("gunes"), QColor("#0ea5e9")},
        {"ogle", dhuhrMin, Localization::tr("ogle"), QColor("#eab308")},
        {"ikindi", asrMin, Localization::tr("ikindi"), QColor("#f97316")},
        {"aksam", maghribMin, Localization::tr("aksam"), QColor("#a855f7")},
        {"yatsi", ishaMin, Localization::tr("yatsi"), QColor("#3b82f6")}
    };

    for (const auto& pin : pins) {
        double angleRad = minutesToAngle(pin.minutes) * (M_PI / 180.0);
        double px = cx + midRadius * std::cos(angleRad);
        double py = cy + midRadius * std::sin(angleRad);
        bool isActive = (pin.key == m_data.activePrayer);
        double dotRadius = isActive ? 5.2 : 3.8;
        p.setPen(QPen(QColor(255, 255, 255), 1.5));
        p.setBrush(isActive ? QColor("#ffffff") : pin.color);
        p.drawEllipse(QPointF(px, py), dotRadius, dotRadius);
    }

    // 4. Live current time hand
    QStringList parts = m_data.currentTime.split(":");
    double currentMin = 0.0;
    if (parts.size() >= 2) {
        double seconds = (parts.size() >= 3) ? parts[2].toDouble() : 0.0;
        currentMin = parts[0].toDouble() * 60.0 + parts[1].toDouble() + (seconds / 60.0);
    }
    double exactAngleDeg = (currentMin / 1440.0) * 360.0 - 90.0;
    double exactHandRad = exactAngleDeg * (M_PI / 180.0);

    double hx = cx + (outerRadius + 2.0) * std::cos(exactHandRad);
    double hy = cy + (outerRadius + 2.0) * std::sin(exactHandRad);
    p.setPen(QPen(QColor(239, 68, 68), 2.5, Qt::SolidLine, Qt::RoundCap));
    p.drawLine(QPointF(cx, cy), QPointF(hx, hy));

    p.setPen(QPen(QColor(255, 255, 255), 2.0));
    p.setBrush(QColor(239, 68, 68));
    p.drawEllipse(QPointF(hx, hy), 4.5, 4.5);

    // 5. Center HUD glass
    double centerRadius = 53.0;
    QRadialGradient hudGrad(cx, cy, centerRadius);
    if (isLight) {
        p.setPen(QPen(QColor(186, 230, 253), 1.5));
        hudGrad.setColorAt(0.0, QColor(240, 249, 255));
        hudGrad.setColorAt(1.0, QColor(224, 242, 254));
    } else {
        p.setPen(QPen(QColor(71, 85, 105, 180), 1.5));
        hudGrad.setColorAt(0.0, QColor(30, 41, 59, 250));
        hudGrad.setColorAt(1.0, QColor(15, 23, 42, 255));
    }
    p.setBrush(hudGrad);
    p.drawEllipse(QPointF(cx, cy), centerRadius, centerRadius);

    // Center HUD text
    QColor remainingTitleColor = isLight ? QColor(100, 116, 139) : QColor(148, 163, 184);
    p.setPen(remainingTitleColor);
    p.setFont(QFont("Segoe UI", 8));
    p.drawText(QRectF(cx - 52, cy - 18, 104, 16), Qt::AlignCenter,
               nextPrayerLabel(m_data.activePrayer, m_data.nextPrayer));

    QColor remainingColor = isLight ? QColor(217, 119, 6) : QColor(251, 191, 36);
    p.setPen(remainingColor);
    p.setFont(QFont("Segoe UI", 14, QFont::Bold));
    p.drawText(QRectF(cx - 52, cy, 104, 24), Qt::AlignCenter, m_data.remainingTime);

    // 6. Bottom prayer mini cards (2 rows x 3 columns)
    struct MiniCard {
        QString label;
        QString time;
        QString key;
    };
    QVector<MiniCard> cards = {
        {Localization::tr("imsak"), m_data.prayerTimes.value("imsak", "--:--"), "imsak"},
        {Localization::tr("gunes"), m_data.prayerTimes.value("gunes", "--:--"), "gunes"},
        {Localization::tr("ogle"), m_data.prayerTimes.value("ogle", "--:--"), "ogle"},
        {Localization::tr("ikindi"), m_data.prayerTimes.value("ikindi", "--:--"), "ikindi"},
        {Localization::tr("aksam"), m_data.prayerTimes.value("aksam", "--:--"), "aksam"},
        {Localization::tr("yatsi"), m_data.prayerTimes.value("yatsi", "--:--"), "yatsi"}
    };

    double startX = 12.0;
    double startY = 265.0;
    double cardW = 90.0;
    double cardH = 46.0;
    double gapX = 6.0;
    double gapY = 6.0;

    for (int idx = 0; idx < cards.size(); ++idx) {
        int row = idx / 3;
        int col = idx % 3;
        double kx = startX + col * (cardW + gapX);
        double ky = startY + row * (cardH + gapY);
        QRectF cardRect(kx, ky, cardW, cardH);

        bool isActive = (cards[idx].key == m_data.activePrayer);
        if (isLight) {
            if (isActive) {
                double pulse = (std::sin(m_animPhase) + 1.0) * 0.5;
                int borderAlpha = static_cast<int>(180 + 75 * pulse);
                p.setPen(QPen(QColor(37, 99, 235, borderAlpha), 1.6));
                p.setBrush(QColor(239, 246, 255));
            } else {
                p.setPen(QPen(QColor(226, 232, 240), 1.0));
                p.setBrush(QColor(248, 250, 252));
            }
        } else {
            if (isActive) {
                double pulse = (std::sin(m_animPhase) + 1.0) * 0.5;
                int borderAlpha = static_cast<int>(180 + 75 * pulse);
                p.setPen(QPen(QColor(56, 189, 248, borderAlpha), 1.6));
                p.setBrush(QColor(30, 58, 138, 180));
            } else {
                p.setPen(QPen(QColor(51, 65, 85, 120), 1.0));
                p.setBrush(QColor(30, 41, 59, 140));
            }
        }
        p.drawRoundedRect(cardRect, 7, 7);

        // Prayer name
        if (isLight) {
            p.setPen(isActive ? QColor(29, 78, 216) : QColor(100, 116, 139));
        } else {
            p.setPen(isActive ? QColor(56, 189, 248) : QColor(148, 163, 184));
        }
        p.setFont(QFont("Segoe UI", 8, isActive ? QFont::Bold : QFont::Normal));
        p.drawText(QRectF(kx + 6, ky + 5, cardW - 12, 16),
                   Qt::AlignLeft | Qt::AlignVCenter, cards[idx].label);

        // Prayer time
        if (isLight) {
            p.setPen(isActive ? QColor(220, 38, 38) : QColor(15, 23, 42));
        } else {
            p.setPen(isActive ? QColor(251, 191, 36) : QColor(255, 255, 255));
        }
        p.setFont(QFont("Segoe UI", 11, QFont::Bold));
        p.drawText(QRectF(kx + 6, ky + 21, cardW - 12, 20),
                   Qt::AlignRight | Qt::AlignVCenter, cards[idx].time);
    }
}

// ----------------- SkyWidget -----------------

SkyWidget::SkyWidget(QWidget* parent) : QWidget(parent) {
    setGeometry(10, 8, 306, 376);
    setObjectName("gokyuzu_widget");
    generateStars();
}

void SkyWidget::generateStars() {
    m_stars.clear();
    std::mt19937 gen(42);
    std::uniform_real_distribution<double> distX(10.0, 296.0);
    std::uniform_real_distribution<double> distY(10.0, 160.0);
    std::uniform_real_distribution<double> distR(0.8, 2.2);
    std::uniform_real_distribution<double> distP(0.0, 6.28);
    for (int i = 0; i < 40; ++i) {
        m_stars.append({distX(gen), distY(gen), distR(gen), distP(gen)});
    }
}

void SkyWidget::updateData(const PrayerDisplayData& data) {
    m_data = data;
    update();
}

void SkyWidget::stepAnimation() {
    m_animPhase += 0.06;
    if (m_animPhase > 6.28318)
        m_animPhase -= 6.28318;
    update();
}

void SkyWidget::paintEvent(QPaintEvent*) {
    QPainter p(this);
    p.setRenderHint(QPainter::Antialiasing);
    p.setRenderHint(QPainter::TextAntialiasing);

    double w = 302.0, h = 372.0;
    QRectF bgRect(2, 2, w, h);

    // 1. Background gradient bound to selected color theme
    SkyThemePalette pal = skyThemePalette(m_data.theme);
    bool isNight = (m_data.activePrayer == "yatsi" ||
                    m_data.activePrayer == "sabah" ||
                    m_data.activePrayer == "aksam");

    QLinearGradient skyGrad(0, 0, 0, h);
    skyGrad.setColorAt(0.0, pal.bg0);
    skyGrad.setColorAt(0.55, pal.bg1);
    skyGrad.setColorAt(1.0, pal.bg2);

    p.setPen(QPen(pal.outerBorder, 1.2));
    p.setBrush(skyGrad);
    p.drawRoundedRect(bgRect, 10, 10);

    // 2. Sky elements (Stars/Crescent or Sun Halo)
    if (isNight) {
        for (const auto& star : m_stars) {
            double twinkle = (std::sin(m_animPhase * 2.0 + star.phase) + 1.0) * 0.5;
            int alpha = static_cast<int>(90 + 165 * twinkle);
            p.setPen(Qt::NoPen);
            p.setBrush(QColor(255, 255, 255, alpha));
            p.drawEllipse(QPointF(star.x, star.y), star.r, star.r);
        }

        // Crescent Moon
        double mx = 258.0, my = 38.0;
        QPainterPath moonPath;
        moonPath.addEllipse(QPointF(mx, my), 14.0, 14.0);
        QPainterPath cutout;
        cutout.addEllipse(QPointF(mx - 6.0, my - 4.0), 13.0, 13.0);
        QPainterPath crescent = moonPath.subtracted(cutout);
        p.setPen(Qt::NoPen);
        p.setBrush(QColor(254, 240, 138, 240));
        p.drawPath(crescent);
    } else {
        double sx = 258.0, sy = 38.0;
        double pulse = (std::sin(m_animPhase) + 1.0) * 0.5;
        double haloRadius = 22.0 + 3.0 * pulse;
        p.setPen(Qt::NoPen);
        p.setBrush(QColor(254, 240, 138, 50));
        p.drawEllipse(QPointF(sx, sy), haloRadius, haloRadius);
        p.setBrush(QColor(253, 224, 71, 220));
        p.drawEllipse(QPointF(sx, sy), 13.0, 13.0);
    }

    // 3. Top frosted-glass capsule (Location)
    QRectF topCapsule(12, 12, 210, 52);
    p.setPen(QPen(pal.glassBorder, 1));
    p.setBrush(QColor(pal.glass.red(), pal.glass.green(), pal.glass.blue(), 145));
    p.drawRoundedRect(topCapsule, 8, 8);

    p.setPen(QColor(226, 232, 240));
    p.setFont(QFont("Segoe UI", 8, QFont::Bold));
    p.drawText(QRectF(22, 18, 190, 15), Qt::AlignLeft | Qt::AlignVCenter,
               QString("%1 • %2").arg(m_data.country, m_data.city));

    p.setPen(QColor(255, 255, 255));
    p.setFont(QFont("Segoe UI", 12, QFont::Bold));
    p.drawText(QRectF(22, 34, 190, 22), Qt::AlignLeft | Qt::AlignVCenter,
               m_data.selectedLocation);

    // 4. Center hero card (Live Clock & Countdown)
    QRectF heroRect(12, 72, 282, 88);
    p.setPen(QPen(pal.heroBorder, 1.2));
    p.setBrush(QColor(pal.glass.red(), pal.glass.green(), pal.glass.blue(), 175));
    p.drawRoundedRect(heroRect, 10, 10);

    // Live clock
    p.setPen(QColor(255, 255, 255));
    p.setFont(QFont("Segoe UI", 18, QFont::Bold));
    QString displayTime = m_data.currentTime;
    if (displayTime.split(":").size() < 3) {
        displayTime = QTime::currentTime().toString("hh:mm:ss");
    }
    p.drawText(QRectF(24, 92, 130, 36), Qt::AlignLeft | Qt::AlignVCenter, displayTime);

    // Right side: Countdown
    p.setPen(QColor(203, 213, 225));
    p.setFont(QFont("Segoe UI", 8));
    p.drawText(QRectF(130, 82, 152, 18), Qt::AlignRight | Qt::AlignVCenter,
               nextPrayerLabel(m_data.activePrayer, m_data.nextPrayer));

    p.setPen(QColor(251, 191, 36));
    p.setFont(QFont("Segoe UI", 17, QFont::Bold));
    p.drawText(QRectF(140, 102, 142, 30), Qt::AlignRight | Qt::AlignVCenter,
               m_data.remainingTime);

    p.setPen(QColor(226, 232, 240, 180));
    p.setFont(QFont("Segoe UI", 7));
    p.drawText(QRectF(24, 136, 258, 16), Qt::AlignCenter,
               QString("%1  •  %2").arg(m_data.gregorianDate, m_data.hijriDate));

    // 5. Bottom 6 prayer cards (2x3 grid)
    struct MiniCard {
        QString label;
        QString time;
        QString key;
    };
    QVector<MiniCard> cards = {
        {Localization::tr("imsak"), m_data.prayerTimes.value("imsak", "--:--"), "imsak"},
        {Localization::tr("gunes"), m_data.prayerTimes.value("gunes", "--:--"), "gunes"},
        {Localization::tr("ogle"), m_data.prayerTimes.value("ogle", "--:--"), "ogle"},
        {Localization::tr("ikindi"), m_data.prayerTimes.value("ikindi", "--:--"), "ikindi"},
        {Localization::tr("aksam"), m_data.prayerTimes.value("aksam", "--:--"), "aksam"},
        {Localization::tr("yatsi"), m_data.prayerTimes.value("yatsi", "--:--"), "yatsi"}
    };

    double startX = 12.0;
    double startY = 176.0;
    double cardW = 89.0;
    double cardH = 82.0;
    double gapX = 7.0;
    double gapY = 10.0;

    for (int idx = 0; idx < cards.size(); ++idx) {
        int row = idx / 3;
        int col = idx % 3;
        double kx = startX + col * (cardW + gapX);
        double ky = startY + row * (cardH + gapY);
        QRectF cardRect(kx, ky, cardW, cardH);

        bool isActive = (cards[idx].key == m_data.activePrayer);
        if (isActive) {
            double pulse = (std::sin(m_animPhase) + 1.0) * 0.5;
            int borderAlpha = static_cast<int>(180 + 75 * pulse);
            p.setPen(QPen(QColor(pal.accent.red(), pal.accent.green(),
                                 pal.accent.blue(), borderAlpha),
                          2.0));
            p.setBrush(QColor(pal.glass.red(), pal.glass.green(), pal.glass.blue(), 225));
        } else {
            p.setPen(QPen(pal.cardBorder, 1.0));
            p.setBrush(QColor(pal.glass.red(), pal.glass.green(), pal.glass.blue(), 150));
        }

        p.drawRoundedRect(cardRect, 10, 10);

        // Prayer name
        p.setPen(isActive ? pal.accent : QColor(203, 213, 225));
        p.setFont(QFont("Segoe UI", 9, isActive ? QFont::Bold : QFont::Normal));
        p.drawText(QRectF(kx + 4, ky + 12, cardW - 8, 20), Qt::AlignCenter, cards[idx].label);

        // Prayer time
        p.setPen(QColor(255, 255, 255));
        p.setFont(QFont("Segoe UI", 14, QFont::Bold));
        p.drawText(QRectF(kx + 4, ky + 36, cardW - 8, 28), Qt::AlignCenter, cards[idx].time);
    }
}
