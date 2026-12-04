# Quiz Battle Arena

## Project structure

```text
src/
└── main/
    └── java/
        └── quizbattlearena/
            ├── algorithms/  # Counting Sort implementation
            ├── quiz/        # Quiz questions, players, and scoring
            └── ui/          # Swing windows and screens
build/                       # Generated class files
```

## Build and run

Requires a JDK. From the project root, run these commands in PowerShell:

```powershell
New-Item -ItemType Directory -Force build\classes
$sources = Get-ChildItem -Recurse src\main\java -Filter *.java | ForEach-Object { $_.FullName }
javac -d build\classes $sources
java -cp build\classes quizbattlearena.ui.MainMenu
```

The sorting algorithm can also be run by itself:

```powershell
java -cp build\classes quizbattlearena.algorithms.CountingSort
```
