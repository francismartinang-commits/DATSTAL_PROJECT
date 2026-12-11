# DLSU Campus Map Finder

Group 2: Francis Ang, Joshua Balingit, Janine Nobleza
LBYCPDS (Data Structures and Algorithms), Java JDK 25

A text-only Java program that finds a walking path between two places on
the DLSU campus. It reads a map file, asks for your gender once, and finds
the path with the fewest stops using breadth-first search (BFS). A path never
goes through a restricted room or the comfort room (CR) of the other gender.

## Files

| File | What it is |
|------|------------|
| `src/DLSUMapFinder.java` | The program (required parts) |
| `src/DLSUMapFinderPlus.java` | Extra credit: hash table, binary search, Dijkstra |
| `src/Test.java` | Week 1 tests: array of places and queue |
| `src/Week2Test.java` | Week 2 tests: map loader and graph |
| `src/Week3Test.java` | Week 3 tests: sort, search, blocking rules, BFS |
| `src/Week4BugTest.java` | Week 4 tests: one check per fixed bug |
| `src/Week4PlacesTest.java` | Week 4 tests: different places, both genders |
| `src/Week4ExtraTest.java` | Tests for the extra credit |
| `dlsu_map.txt` | Our map: 15 places, 21 pathways |
| `mall_map.txt` | A second map for testing: 13 places, 15 pathways |
| `bad_map.txt`, `junk_map.txt` | Broken map files, to show the error messages |

## How to compile and run

You need JDK 11 or newer (we use JDK 25). Check with `javac -version`.

### In IntelliJ IDEA

1. Open the `DATSTAL_PROJECT` folder.
2. Open `src/DLSUMapFinder.java` and click the green Run button.
3. The program reads files from the project folder, so pressing Enter at
   "Map file [dlsu_map.txt]:" loads our map.

To run with a switch (`graph` or `trace`), choose Run > Edit Configurations
and type it in "Program arguments".

### From a terminal

Open a terminal in the `DATSTAL_PROJECT` folder, then:

```
javac -d out src/*.java
java -cp out DLSUMapFinder
```

On Windows Command Prompt, `src/*.java` also works. Run the other programs
the same way:

```
java -cp out DLSUMapFinder graph      (also prints the graph after loading)
java -cp out DLSUMapFinder trace      (shows each search and each BFS step)
java -cp out DLSUMapFinderPlus        (extra credit version)
java -cp out Test
java -cp out Week2Test
java -cp out Week3Test
java -cp out Week4BugTest
java -cp out Week4PlacesTest
java -cp out Week4ExtraTest
```

Every test program ends with "All tests passed." (80 checks for the required
parts, 14 for the extra credit).

## How to use it

1. Type your gender: `M` or `F` (`male` and `female` also work).
2. Choose from the menu:
   - `1` Load map file. Press Enter for `dlsu_map.txt`, or type a file name.
   - `2` Show all places from A to Z. A `*` marks places you can never use.
   - `3` Find path. Type a start and a destination (capitals do not matter).
   - `4` Quit.

Example (male user):

```
Start place : Andrew Stairs
Destination : Andrew Elevator

Fewest stops (BFS): 2 stops, 22 m
  Path: Andrew Stairs -> Andrew CR (Men) -> Andrew Elevator
  1. Andrew Stairs [STAIRS] -> Andrew CR (Men) [CR_M] (10 m)
  2. Andrew CR (Men) [CR_M] -> Andrew Elevator [ELEVATOR] (12 m)
```

## Map file format

One record per line. Blank lines and lines starting with `#` are skipped.

```
PLACE,<name>,<TYPE>
PATH,<place A>,<place B>,<meters>
```

`TYPE` is `PLACE`, `STAIRS`, `ELEVATOR`, `CR_M` (men's CR), `CR_F` (women's
CR) or `FORBIDDEN` (restricted room). Every `PATH` works in both directions.
All `PLACE` lines must come before the `PATH` lines that use them. A bad line
is reported with its line number and skipped; the rest of the file still
loads. One map holds up to 100 places.

## Data structures and algorithms (written by us, no java.util)

| Part | Where |
|------|-------|
| Array of places | `Place[] places` |
| Queue (circular array) | `class Queue` |
| Graph (adjacency lists) | `Edge[] adj`, `class Edge` |
| BFS | `bfs()` |
| Insertion sort (A-Z list) | `sortPlaces()` |
| Linear search | `find()` |
| Extra credit: hash table, binary search, Dijkstra | `DLSUMapFinderPlus.java` |

## Who wrote each part

Taken from our Git commit history.

| Student | Parts |
|---------|-------|
| Francis Ang (GitHub: Tin) | Git repository; `Place` class, array of places, `addPlace`, `norm`; Week 1 tests (`Test.java`); `Edge` class, adjacency lists, `find`, `hasPath`, `addPath`, `parse`; `dlsu_map.txt`; Week 4 bug fixes and path output; extra credit class; test map files |
| Joshua Balingit (GitHub: Jandrei-cpe) | `Queue` class (`add`, `poll`, `isEmpty`); `load` (file reading, BOM handling, error messages); `printGraph`; Week 2 tests (`Week2Test.java`) |
| Janine Nobleza (GitHub: Jaekyuu) | Insertion sort (`sortPlaces`); BFS (`bfs`) with the blocking rules; `ask`, `ready`, `list`, `route`, `show`; the menu and gender question in `main`; Week 3 tests (`Week3Test.java`) |

All three of us tested the program and wrote the report.

## Help sources

- Course lectures and lab materials for LBYCPDS.
- Claude (Anthropic AI) helped with the Week 4 bug fixes, the extra credit
  class, the Week 4 test programs, this README, the diagrams in the report
  and the presentation. We reviewed and tested everything it produced.
