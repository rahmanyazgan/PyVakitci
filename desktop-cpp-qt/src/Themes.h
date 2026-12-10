#ifndef THEMES_H
#define THEMES_H

#include <QString>
#include <QStringList>
#include <QMap>

struct ThemeData {
    QString name;
    QString qss;
};

class Themes {
public:
    static QStringList themeKeys();
    static const QMap<QString, ThemeData>& themes();
    static QString commonQss();
    static QString themeQss(const QString& themeKey);
};

#endif // THEMES_H
