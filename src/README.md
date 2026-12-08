# Toast Notification & Habit Tracker

A desktop Java Swing application for managing daily habits while displaying lightweight, non-blocking toast notifications.

## Features

- Add, rename, and delete daily habits.
- Mark a habit complete for the current day.
- Prevent duplicate habits and duplicate daily completions.
- View today’s completion percentage and remaining habits.
- See the selected habit’s current streak, best streak, seven-day consistency, and a 14-day completion history.
- Receive success, error, warning, and info toast messages.
- Toasts appear above the interface, fade out automatically, and do not interrupt normal interaction.

## Requirements

- Java Development Kit (JDK) 8 or later

## Build and run

Open a terminal in the project folder and run:

```powershell
javac -d work/classes outputs/HabitTrackerApp.java
java -cp work/classes HabitTrackerApp
```

## Project structure

```text
.
├── outputs/
│   └── HabitTrackerApp.java    # Application source
├── work/                       # Local build output (ignored by Git)
├── .gitignore
└── README.md
```

## How toast notifications work

The application uses the frame’s `JLayeredPane` to render each toast above the normal user interface. A Swing timer starts when a toast is shown, keeps it visible briefly, then fades it away and removes the component. This gives feedback without using blocking dialog boxes.

## Notes

Habit completion history is stored in memory for the current session. Closing the application clears the data.
