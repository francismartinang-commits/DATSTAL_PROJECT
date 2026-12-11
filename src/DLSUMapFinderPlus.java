/*
 * DLSUMapFinderPlus.java - Campus Map Finder (Group 2)       EXTRA CREDIT
 *   1. Dijkstra: roads have meters, so every route also shows the
 *      shortest distance next to the BFS route with the fewest stops.
 *   2. Binary search: names typed in menu 3 are found with binary search
 *      on the A-Z order instead of linear search.
 *   3. Hash table: while a map loads, every place name is found with a
 *      hash table (separate chaining) instead of linear search.
 * Everything else (Place array, Queue, graph, insertion sort, BFS, the
 * menu helpers and the error messages) is reused from DLSUMapFinder.java.
 * Build: javac DLSUMapFinder.java DLSUMapFinderPlus.java
 * Run:   java DLSUMapFinderPlus [graph] [trace]
 */
import java.io.*;

/** Extra credit version of the Campus Map Finder. */
public class DLSUMapFinderPlus {
    static final int INF = Integer.MAX_VALUE;  // "not reached yet" distance
    static final int BUCKETS = 67;             // hash table size (a prime)

    /** Hash table entry (separate chaining): normalized name -> place id. */
    static class Node {
        String key; int val; Node next;

        /** Make an entry that sits in front of 'next' in its bucket. */
        Node(String key, int val, Node next) {
            this.key = key; this.val = val; this.next = next;
        }
    }

    static Node[] table = new Node[BUCKETS];   // hash buckets: name -> id
    static int compares;                       // steps of the latest search

    /* --------------------------- 3. hash table ------------------------- */

    /** Polynomial string hash, kept inside the table. */
    static int hash(String k) {
        int h = 0;
        for (int i = 0; i < k.length(); i++)
            h = (h * 31 + k.charAt(i)) % BUCKETS;
        return h;
    }

    /** Hash insert: O(1), the new entry goes at the head of its bucket. */
    static void put(String k, int v) {
        int i = hash(k);
        table[i] = new Node(k, v, table[i]);
    }

    /** Hash lookup by name (ignores case and spaces): id, or -1. O(1). */
    static int get(String name) {
        String k = DLSUMapFinder.norm(name);
        for (Node p = table[hash(k)]; p != null; p = p.next)
            if (p.key.equals(k)) return p.val;
        return -1;
    }

    /** Same checks as DLSUMapFinder.parse, but names use the hash table. */
    static String parse(String[] f) {
        if (f[0].equalsIgnoreCase("PLACE")) {      // PLACE,name,TYPE
            if (f.length != 3 || f[1].isEmpty()) return "use PLACE,name,TYPE";
            int t = 0;
            String[] types = DLSUMapFinder.TYPES;
            while (t < types.length && !types[t].equalsIgnoreCase(f[2])) t++;
            if (t == types.length) return "unknown type '" + f[2] + "'";
            if (DLSUMapFinder.n == DLSUMapFinder.MAX)
                return "too many places (limit " + DLSUMapFinder.MAX + ")";
            if (get(f[1]) >= 0) return "duplicate place '" + f[1] + "'";
            int id = DLSUMapFinder.addPlace(f[1], t);
            put(DLSUMapFinder.places[id].key, id);         // name -> id
            return null;
        }
        if (f[0].equalsIgnoreCase("PATH")) {       // PATH,placeA,placeB,meters
            if (f.length != 4) return "use PATH,placeA,placeB,meters";
            int a = get(f[1]), b = get(f[2]), w = 0;
            if (a < 0 || b < 0) return "unknown place in pathway";
            if (a == b) return "a pathway must join two different places";
            if (DLSUMapFinder.hasPath(a, b))
                return "this pathway is already in the map";
            try { w = Integer.parseInt(f[3]); }
            catch (NumberFormatException e) { /* w stays 0 -> rejected */ }
            if (w < 1 || w > 100000)
                return "meters must be a whole number, 1 to 100000";
            DLSUMapFinder.addPath(a, b, w);
            return null;
        }
        return "unknown record '" + f[0] + "'";
    }

    /** Menu 1: like DLSUMapFinder.load, but it fills the hash table too. */
    static void load(String file) {
        Node[] oldTable = table;               // kept if the file fails
        int oldN = DLSUMapFinder.n;
        DLSUMapFinder.Place[] oldPlaces = DLSUMapFinder.places;
        table = new Node[BUCKETS];
        DLSUMapFinder.parser = DLSUMapFinderPlus::parse;   // use the hash
        try {
            DLSUMapFinder.load(file);
        } finally {
            DLSUMapFinder.parser = DLSUMapFinder::parse;
        }
        if (DLSUMapFinder.places == oldPlaces && DLSUMapFinder.n == oldN)
            table = oldTable;                  // load failed: old map stays
    }

    /* -------------------------- 2. binary search ----------------------- */

    /** Binary search on the A-Z order: place id, or -1. O(log n). */
    static int find(String name) {
        if (DLSUMapFinder.sortedN != DLSUMapFinder.n)
            DLSUMapFinder.sortPlaces();
        String k = DLSUMapFinder.norm(name);
        int lo = 0, hi = DLSUMapFinder.n - 1;
        compares = 0;
        while (lo <= hi) {
            int mid = (lo + hi) / 2;
            int id = DLSUMapFinder.order[mid];
            int c = k.compareTo(DLSUMapFinder.places[id].key);
            compares++;
            if (c == 0) return id;
            if (c < 0) hi = mid - 1; else lo = mid + 1;
        }
        return -1;
    }

    /** find() plus a trace line comparing binary and linear search. */
    static int lookup(String name) {
        int id = find(name);
        if (DLSUMapFinder.trace) {
            int binary = compares;
            DLSUMapFinder.find(name);
            System.out.println("  [search] '" + name + "' -> "
                + (id < 0 ? "not found" : "id " + id) + ": binary "
                + binary + ", linear " + DLSUMapFinder.compares
                + " comparisons");
        }
        return id;
    }

    /* ----------------------------- 1. Dijkstra ------------------------- */

    /** Dijkstra (array version, O(n^2 + e)): fewest meters from s. */
    static void dijkstra(int s, int[] prev, int[] dist) {
        int n = DLSUMapFinder.n;
        boolean[] done = new boolean[n];
        for (int i = 0; i < n; i++) { dist[i] = INF; prev[i] = -1; }
        dist[s] = 0; prev[s] = s;
        for (int k = 0; k < n; k++) {
            int u = -1;                        // closest unfinished place
            for (int i = 0; i < n; i++)
                if (!done[i] && dist[i] < INF && (u < 0 || dist[i] < dist[u]))
                    u = i;
            if (u < 0) break;                  // the rest is unreachable
            done[u] = true;
            for (DLSUMapFinder.Edge e = DLSUMapFinder.adj[u]; e != null;
                 e = e.next)
                if (!DLSUMapFinder.blocked(e.to)
                        && dist[u] + e.w < dist[e.to]) {
                    dist[e.to] = dist[u] + e.w;
                    prev[e.to] = u;
                }
        }
    }

    /** Menu 3: check both places, then print the BFS and Dijkstra routes. */
    static void route() {
        String a = DLSUMapFinder.ask("Start place : ");
        String b = DLSUMapFinder.ask("Destination : ");
        if (a.isEmpty() || b.isEmpty()) {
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
        String[] names = {DLSUMapFinder.places[s].name,
                          DLSUMapFinder.places[t].name};
        int bad = DLSUMapFinder.blocked(s) ? s
                : DLSUMapFinder.blocked(t) ? t : -1;
        if (bad >= 0) {
            System.out.println("Error: '" + DLSUMapFinder.places[bad].name
                + "' is off-limits for you (restricted area or "
                + "the other gender's CR).");
            return;
        }
        if (s == t) {
            System.out.println("You are already at '" + names[0] + "'.");
            return;
        }
        int[] prev = new int[DLSUMapFinder.n];
        int[] dist = new int[DLSUMapFinder.n];
        if (!DLSUMapFinder.bfs(s, t, prev, dist)) {
            System.out.println("No valid path exists from '" + names[0]
                + "' to '" + names[1] + "' that avoids restricted "
                + "areas and the other gender's CRs.");
            return;
        }
        DLSUMapFinder.show("Fewest stops (BFS)", prev, s, t, dist[t]);
        dijkstra(s, prev, dist);
        DLSUMapFinder.show("Shortest distance (Dijkstra)", prev, s, t,
                           dist[t]);
    }

    /* -------------------------------- menu ----------------------------- */

    /** Same menu as DLSUMapFinder, with the extra credit parts plugged in. */
    public static void main(String[] args) {
        for (String arg : args) {
            if (arg.equalsIgnoreCase("graph")) DLSUMapFinder.showGraph = true;
            if (arg.equalsIgnoreCase("trace")) DLSUMapFinder.trace = true;
        }
        System.out.println("=== DLSU Campus Map Finder (extra credit) ===");
        while (DLSUMapFinder.gender == 0) {    // asked once, at start-up
            String g = DLSUMapFinder.ask("Enter your gender (M/F): ")
                                    .toUpperCase();
            if (g.equals("M") || g.equals("MALE")) DLSUMapFinder.gender = 'M';
            else if (g.equals("F") || g.equals("FEMALE"))
                DLSUMapFinder.gender = 'F';
            else System.out.println("Invalid input. Please type M or F.");
        }
        while (true) {
            System.out.println("\n1) Load map file\n2) Show places (A-Z)\n"
                + "3) Find path\n4) Quit");
            try {
                switch (DLSUMapFinder.ask("Choose 1-4: ")) {
                    case "1":
                        load(DLSUMapFinder.ask("Map file [dlsu_map.txt]: "));
                        break;
                    case "2": if (DLSUMapFinder.ready()) DLSUMapFinder.list();
                              break;
                    case "3": if (DLSUMapFinder.ready()) route(); break;
                    case "4": System.out.println("Goodbye!"); return;
                    default:  System.out.println("Invalid choice. Use 1-4.");
                }
            } catch (RuntimeException e) {     // last line of defense
                System.out.println("Unexpected error: " + e);
            }
        }
    }
}
