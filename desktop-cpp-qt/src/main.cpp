#include <QApplication>
#include <QDir>
#include <QLockFile>
#include <QStyleFactory>
#include "MainWindow.h"

int main(int argc, char *argv[]) {
    QApplication app(argc, argv);

    QLockFile lockFile(QDir::tempPath() + "/pyvakitci_instance.lock");
    lockFile.setStaleLockTime(0);
    if (!lockFile.tryLock(100)) {
        return 0;
    }

    app.setApplicationName("PyVakitci");
    app.setApplicationDisplayName("PyVakitci");
    app.setOrganizationName("PyVakitci");
    app.setWindowIcon(QIcon(":/resimler/cami.ico"));
    app.setStyle(QStyleFactory::create("Fusion"));

    MainWindow w;

    QStringList args = app.arguments();
    int idx = args.indexOf("--grab-test");
    if (idx >= 0 && idx + 1 < args.size()) {
        w.testEkranGoruntuleriAl(args[idx + 1]);
    }

    return app.exec();
}

