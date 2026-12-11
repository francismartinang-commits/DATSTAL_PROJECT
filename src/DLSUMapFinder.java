/*
 * DLSUMapFinder.java - Campus Map Finder (Group 2)          FINAL BUILD
 *   Week 1: Place array, addPlace, Queue
 *   Week 2: Edge, adj[], parse, load, printGraph
 *   Week 3: BFS, insertion sort, linear search, menu, error messages
 *   Week 4: bug fixes, testing with different places
 * Extra credit (hash table, binary search, Dijkstra) is a separate class:
 * DLSUMapFinderPlus.java, which reuses everything in this file.
 * Build: javac DLSUMapFinder.java
 * Run:   java DLSUMapFinder [graph] [trace]
 *   graph = print the graph after every map load
 *   trace = show each search and each BFS queue step
 * No java.util collections are used: every structure is made by hand.
 */
import java.io.*;

/** The whole program: data structures, algorithms and the menu. */
public class DLSUMapFinder {
    static final int MAX = 100;                // most places one map may hold
    static final String[] TYPES =              // Place.type indexes this list
            {"PLACE", "STAIRS", "ELEVATOR", "CR_M", "CR_F", "FORBIDDEN"};
    static final int CR_M = 3, CR_F = 4, FORBIDDEN = 5;

    /* ------------------------ data structures ------------------------- */

    /** One campus location: an element of the places array. */
    static class Place {
        String name, key;                      // key = normalized name
        int type;                              // index into TYPES

        /** Keep the name and the type, and build the search key. */
        Place(String name, int type) {
            this.name = name; this.type = type; key = norm(name);
        }
    }

    /** FIFO queue of ints kept in a circular array; BFS uses it. */
    static class Queue {
        int[] a = new int[MAX]; int head, size;

        /** Add v at the back: false when the queue is full. */
        boolean add(int v) {
            if (size == MAX) return false;
            a[(head + size++) % MAX] = v;      // next free slot, wraps around
            return true;
        }

        /** Remove and return the front item: -1 when the queue is empty. */
        int poll() {
            if (size == 0) return -1;
            int v = a[head];
            head = (head + 1) % MAX; size--;
            return v;
        }

        /** True when nothing is waiting in the queue. */
        boolean isEmpty() { return size == 0; }
    }

    /** One direction of a pathway: a node of a graph adjacency list. */
    static class Edge {
        int to, w; Edge next;                  // target id, meters, next edge

        /** Make an edge to place 'to' that sits in front of 'next'. */
        Edge(int to, int w, Edge next) {
            this.to = to; this.w = w; this.next = next;
        }
    }

    /** Reads one split map line: an error text, or null if accepted. */
    interface Parser { String parse(String[] f); }

    static Place[] places = new Place[MAX];    // the array of places
    static Edge[] adj = new Edge[MAX];         // graph: one list per place
    static int n, paths;                       // places and pathways stored
    static int[] order = new int[MAX];         // place ids sorted A-Z
    static int sortedN = -1;                   // n when order[] was built
    static char gender;                        // 'M' or 'F'
    static boolean showGraph, trace;           // debug switches (see header)
    static int compares;                       // steps of the latest search
    static Parser parser = DLSUMapFinder::parse;   // extra credit swaps it
    static BufferedReader in =
            new BufferedReader(new InputStreamReader(System.in));

    /* ------------------------------ WEEK 1 ----------------------------- */

    /** Trim, squeeze spaces, lower-case: makes name matching forgiving. */
    static String norm(String s) {
        return s.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    /** Add a place at the end of the array: returns its id, or -1 if full. */
    static int addPlace(String name, int type) {
        if (n == MAX) return -1;
        places[n] = new Place(name, type);
        sortedN = -1;                          // order[] is now out of date
        return n++;
    }

    /* ------------------------------ WEEK 2 ----------------------------- */

    /** Is there already a pathway between places a and b? */
    static boolean hasPath(int a, int b) {
        for (Edge e = adj[a]; e != null; e = e.next)
            if (e.to == b) return true;
        return false;
    }

    /** Store a two-way pathway: one edge in each direction. */
    static void addPath(int a, int b, int w) {
        adj[a] = new Edge(b, w, adj[a]);
        adj[b] = new Edge(a, w, adj[b]);
        paths++;
    }

    /** Handle one split line: returns an error text, or null if accepted. */
    static String parse(String[] f) {
        if (f[0].equalsIgnoreCase("PLACE")) {      // PLACE,name,TYPE
            if (f.length != 3 || f[1].isEmpty()) return "use PLACE,name,TYPE";
            int t = 0;
            while (t < TYPES.length && !TYPES[t].equalsIgnoreCase(f[2])) t++;
            if (t == TYPES.length) return "unknown type '" + f[2] + "'";
            if (n == MAX) return "too many places (limit " + MAX + ")";
            if (find(f[1]) >= 0) return "duplicate place '" + f[1] + "'";
            addPlace(f[1], t);
            return null;
        }
        if (f[0].equalsIgnoreCase("PATH")) {       // PATH,placeA,placeB,meters
            if (f.length != 4) return "use PATH,placeA,placeB,meters";
            int a = find(f[1]), b = find(f[2]), w = 0;
            if (a < 0 || b < 0) return "unknown place in pathway";
            if (a == b) return "a pathway must join two different places";
            if (hasPath(a, b)) return "this pathway is already in the map";
            try { w = Integer.parseInt(f[3]); }
            catch (NumberFormatException e) { /* w stays 0 -> rejected */ }
            if (w < 1 || w > 100000)
                return "meters must be a whole number, 1 to 100000";
            addPath(a, b, w);
            return null;
        }
        return "unknown record '" + f[0] + "'";
    }

    /** Menu 1: read a map file. An unusable file never destroys the map. */
    static void load(String file) {
        int bad = 0;                           // rejected lines
        boolean failed = false;                // could the file be used?
        file = file.replace("\"", "").trim();  // BUG 6: Copy-as-path quotes
        if (file.isEmpty()) file = "dlsu_map.txt";
        Place[] oldPlaces = places; Edge[] oldAdj = adj;    // BUG 2: keep
        int oldN = n, oldPaths = paths;                     // the old map
        places = new Place[MAX]; adj = new Edge[MAX]; n = paths = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            for (int ln = 1; (line = br.readLine()) != null; ln++) {
                line = line.replace("\uFEFF", "").trim();   // drop BOM
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] f = line.split(",", -1);
                for (int i = 0; i < f.length; i++) f[i] = f[i].trim();
                String err = parser.parse(f);
                if (err != null && ++bad <= 10)
                    System.out.println("  Line " + ln + " skipped: " + err);
            }
        } catch (FileNotFoundException e) {
            System.out.println("Error: cannot open map file '" + file + "' "
                + "(missing or unreadable).\nCheck the name and the folder.");
            failed = true;
        } catch (IOException e) {
            System.out.println("Error: failed while reading '" + file + "'.");
            failed = true;
        }
        if (bad > 10) System.out.println("  (" + (bad - 10) + " more skipped)");
        if (!failed && n == 0) {
            System.out.println("Error: the file holds no valid places.");
            failed = true;
        }
        if (failed) {                          // put the old map back
            places = oldPlaces; adj = oldAdj; n = oldN; paths = oldPaths;
            sortedN = -1;
            if (n > 0) System.out.println("The earlier map is still loaded.");
            return;
        }
        sortPlaces();                          // BUG 1: menu 2 needs this
        System.out.println("Map loaded. Places: " + n + ", pathways: " + paths
            + (bad > 0 ? ", skipped lines: " + bad : "") + ".");
        if (showGraph) printGraph();           // BUG 3: switch did nothing
    }

    /** Print every place (index, name, type) with its neighbors. */
    static void printGraph() {
        System.out.println("\nGraph (" + n + " places, " + paths
            + " pathways):");
        for (int i = 0; i < n; i++) {
            int type = places[i].type;
            System.out.printf("  [%2d] %s%s ->", i, places[i].name,
                type == 0 ? "" : " {" + TYPES[type] + "}");
            for (Edge e = adj[i]; e != null; e = e.next)
                System.out.print(" [" + places[e.to].name + " " + e.w + " m]");
            System.out.println();
        }
    }

    /* ------------------------------ WEEK 3 ----------------------------- */

    /** Insertion sort of place ids by name, A-Z. O(n^2), fine for n<=100. */
    static void sortPlaces() {
        for (int i = 0; i < n; i++) order[i] = i;
        for (int i = 1; i < n; i++) {
            int v = order[i], j = i - 1;
            while (j >= 0
                   && places[order[j]].key.compareTo(places[v].key) > 0) {
                order[j + 1] = order[j];       // shift larger names right
                j--;
            }
            order[j + 1] = v;
        }
        sortedN = n;
    }

    /** Linear search by name (ignores case and spaces): id, or -1. O(n). */
    static int find(String name) {
        String k = norm(name);
        compares = 0;
        for (int i = 0; i < n; i++) {
            compares++;
            if (places[i].key.equals(k)) return i;
        }
        return -1;
    }

    /** Routing rule: forbidden areas and other-gender CRs are off-limits. */
    static boolean blocked(int v) {
        int t = places[v].type;
        return t == FORBIDDEN || (t == CR_M && gender != 'M')
                              || (t == CR_F && gender != 'F');
    }

    /** BFS: fewest stops from s to t, skipping blocked places. O(n + e). */
    static boolean bfs(int s, int t, int[] prev, int[] dist) {
        for (int i = 0; i < n; i++) prev[i] = -1;       // -1 = not visited
        Queue q = new Queue();
        prev[s] = s; dist[s] = 0; q.add(s);
        if (trace) System.out.println("  queue add  : " + places[s].name);
        while (!q.isEmpty()) {
            int u = q.poll();
            if (trace) System.out.println("  queue poll : " + places[u].name);
            if (u == t) return true;
            for (Edge e = adj[u]; e != null; e = e.next) {
                if (blocked(e.to)) {                    // never enter these
                    if (trace) System.out.println("  blocked    : "
                        + places[e.to].name);
                } else if (prev[e.to] < 0) {
                    prev[e.to] = u;                     // how we got here
                    dist[e.to] = dist[u] + e.w;         // meters so far
                    q.add(e.to);
                    if (trace) System.out.println("  queue add  : "
                        + places[e.to].name);
                }
            }
        }
        return false;
    }

    /** Meters of the pathway between places a and b (-1 if none). */
    static int meters(int a, int b) {
        for (Edge e = adj[a]; e != null; e = e.next)
            if (e.to == b) return e.w;
        return -1;
    }

    /** Print the route s -> t in prev[]: the path, then each pathway. */
    static void show(String title, int[] prev, int s, int t, int meters) {
        int[] path = new int[n];
        int len = 0;
        for (int v = t; ; v = prev[v]) {       // walk back from t to s
            path[len++] = v;
            if (v == s) break;
        }
        System.out.println("\n" + title + ": " + (len - 1)
            + (len == 2 ? " stop, " : " stops, ") + meters + " m");
        String line = "  Path: " + places[path[len - 1]].name;
        for (int i = len - 2; i >= 0; i--)
            line += " -> " + places[path[i]].name;
        System.out.println(line);
        for (int i = len - 1, k = 1; i > 0; i--, k++) {
            int a = path[i], b = path[i - 1];
            System.out.println("  " + k + ". " + label(a) + " -> "
                + label(b) + " (" + meters(a, b) + " m)");
        }
    }

    /** A place's name, with its type in brackets unless it is a PLACE. */
    static String label(int v) {
        int type = places[v].type;
        return places[v].name + (type == 0 ? "" : " [" + TYPES[type] + "]");
    }

    /** Ask a question, return the trimmed answer; exit if input closes. */
    static String ask(String prompt) {
        System.out.print(prompt);
        try {
            String s = in.readLine();
            if (s != null) return s.trim();
        } catch (IOException e) { /* handled like end of input */ }
        System.out.println("\nInput closed. Goodbye!");
        System.exit(0);
        return "";
    }

    /** Is a map loaded? Prints an error when it is not. */
    static boolean ready() {
        if (n == 0)
            System.out.println("Error: no map loaded. Choose 1 first.");
        return n > 0;
    }

    /** find() plus a trace line (when trace is on) that shows the search. */
    static int lookup(String name) {
        int id = find(name);
        if (trace) System.out.println("  [search] '" + name + "' -> "
            + (id < 0 ? "not found" : "id " + id) + " after " + compares
            + " comparisons");
        return id;
    }

    /** Menu 2: every place in alphabetical order (uses the sorted ids). */
    static void list() {
        if (sortedN != n) sortPlaces();
        boolean marked = false;                // any place avoided?
        System.out.println("\nCampus places, A-Z (" + n + "):");
        for (int i = 0; i < n; i++) {
            int v = order[i];
            marked |= blocked(v);
            System.out.printf("%s%3d. %-30s %-9s%s%n", blocked(v) ? "*" : " ",
                i + 1, places[v].name, TYPES[places[v].type],
                trace ? "  places[" + v + "]" : "");
        }
        if (marked)                            // BUG 4: only when needed
            System.out.println("* = avoided: never used in your routes.");
    }

    /** Menu 3: check both places, then print the BFS route or an error. */
    static void route() {
        String a = ask("Start place : "), b = ask("Destination : ");
        if (a.isEmpty() || b.isEmpty()) {                   // BUG 7
            System.out.println("Error: please type a start and a "
                + "destination.");
            return;
        }
        int s = lookup(a), t = lookup(b);
        if (s < 0) System.out.println("Error: unknown place '" + a + "'.");
        if (t < 0) System.out.println("Error: unknown place '" + b + "'.");
        if (s < 0 || t < 0) {
            System.out.println("Tip: choose option 2 to see the valid names.");
            return;
        }
        int bad = blocked(s) ? s : blocked(t) ? t : -1;
        if (bad >= 0) {
            System.out.println("Error: '" + places[bad].name
                + "' is off-limits for you (restricted area or "
                + "the other gender's CR).");
            return;
        }
        if (s == t) {
            System.out.println("You are already at '" + places[s].name + "'.");
            return;
        }
        int[] prev = new int[n], dist = new int[n];
        if (!bfs(s, t, prev, dist)) {
            System.out.println("No valid path exists from '" + places[s].name
                + "' to '" + places[t].name + "' that avoids restricted "
                + "areas and the other gender's CRs.");
            return;
        }
        show("Fewest stops (BFS)", prev, s, t, dist[t]);
    }

    /* ------------------------------- menu ------------------------------ */

    /** Read the switches, ask the gender once, then run the 4-choice menu. */
    public static void main(String[] args) {
        for (String arg : args) {
            if (arg.equalsIgnoreCase("graph")) showGraph = true;
            if (arg.equalsIgnoreCase("trace")) trace = true;
        }
        System.out.println("=== DLSU Campus Map Finder ===");
        while (gender == 0) {                  // asked once, at start-up
            String g = ask("Enter your gender (M/F): ").toUpperCase();
            if (g.equals("M") || g.equals("MALE")) gender = 'M';
            else if (g.equals("F") || g.equals("FEMALE")) gender = 'F';
            else System.out.println("Invalid input. Please type M or F.");
        }
        while (true) {
            System.out.println("\n1) Load map file\n2) Show places (A-Z)\n"
                + "3) Find path\n4) Quit");
            try {
                switch (ask("Choose 1-4: ")) {
                    case "1": load(ask("Map file [dlsu_map.txt]: ")); break;
                    case "2": if (ready()) list(); break;
                    case "3": if (ready()) route(); break;
                    case "4": System.out.println("Goodbye!"); return;
                    default:  System.out.println("Invalid choice. Use 1-4.");
                }
            } catch (RuntimeException e) {     // last line of defense
                System.out.println("Unexpected error: " + e);
            }
        }
    }
}
