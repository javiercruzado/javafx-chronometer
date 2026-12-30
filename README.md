# javafx-chronometer
A simple chronometer made with JavaFX.

## Build and run
Requires JDK 17+ and Maven (project in `ClockFx/`).

    cd ClockFx
    mvn test            # unit tests
    mvn javafx:run      # start the app

Data is stored in `working.xml` (and `clockfx.properties` for settings) in the working directory;
set `-Dclockfx.dataDir=<dir>` to use another folder.

## Features
- Start/Stop (button or `Ctrl+Space`), Reset, manual time edit; time is saved on stop, every minute and on close.
- Records: per-day history with statistics (total, average, best day, balance vs. target) and CSV export.
- Chart of expected vs. worked hours per year-month; configurable daily target hours and start date (Settings).
- System tray icon (when supported) showing the elapsed time.
