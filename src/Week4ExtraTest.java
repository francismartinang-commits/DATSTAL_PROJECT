/** Week 4 extra credit checks: hash table, binary search and Dijkstra. */
public class Week4ExtraTest {
    static int failed;

    /** Print PASS or FAIL for one check and count the failures. */
    static void check(String what, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
        if (!ok) failed++;
    }

    /** Dijkstra meters from one place to another, or -1 if unreachable. */
    static int meters(char g, String from, String to) {
        DLSUMapFinder.gender = g;
        int s = DLSUMapFinderPlus.find(from);
        int t = DLSUMapFinderPlus.find(to);
        int[] prev = new int[DLSUMapFinder.n];
        int[] dist = new int[DLSUMapFinder.n];
        DLSUMapFinderPlus.dijkstra(s, prev, dist);
        return dist[t] == DLSUMapFinderPlus.INF ? -1 : dist[t];
    }

    /** All pairs, both genders: Dijkstra must agree with Floyd-Warshall. */
    static void allPairs(String map) {
        int n = DLSUMapFinder.n, none = 1000000000, pairs = 0, wrong = 0;
        for (char g : new char[] {'M', 'F'}) {
            DLSUMapFinder.gender = g;
            int[][] d = new int[n][n];             // fewest meters, other way
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++) d[i][j] = (i == j) ? 0 : none;
            for (int i = 0; i < n; i++)
                for (DLSUMapFinder.Edge e = DLSUMapFinder.adj[i]; e != null;
                     e = e.next)
                    if (!DLSUMapFinder.blocked(i)
                            && !DLSUMapFinder.blocked(e.to)) d[i][e.to] = e.w;
            for (int k = 0; k < n; k++)
                for (int i = 0; i < n; i++)
                    for (int j = 0; j < n; j++)
                        if (d[i][k] + d[k][j] < d[i][j])
                            d[i][j] = d[i][k] + d[k][j];
            for (int s = 0; s < n; s++) {
                if (DLSUMapFinder.blocked(s)) continue;
                int[] prev = new int[n], dist = new int[n];
                DLSUMapFinderPlus.dijkstra(s, prev, dist);
                for (int t = 0; t < n; t++) {
                    if (s == t || DLSUMapFinder.blocked(t)) continue;
                    pairs++;
                    int got = dist[t] == DLSUMapFinderPlus.INF ? none : dist[t];
                    if (got != d[s][t]) wrong++;
                }
            }
        }
        check(map + ": all " + pairs + " shortest distances agree with "
              + "Floyd-Warshall", wrong == 0);
    }

    /** Run every extra credit check and print the result. */
    public static void main(String[] args) {
        DLSUMapFinderPlus.load("dlsu_map.txt");
        int n = DLSUMapFinder.n;

        // ---- hash table ----
        boolean all = true;
        for (int i = 0; i < n; i++)
            all &= DLSUMapFinderPlus.get(DLSUMapFinder.places[i].name) == i;
        check("hash table finds all 15 places by name", all);
        check("hash table gives -1 for an unknown name",
                DLSUMapFinderPlus.get("Library") == -1);
        int used = 0;
        for (DLSUMapFinderPlus.Node b : DLSUMapFinderPlus.table)
            if (b != null) used++;
        check("15 names spread over " + used + " of 67 buckets", used >= 12);

        DLSUMapFinderPlus.load("junk_map.txt");
        check("a failed load keeps the hash table of the old map",
                DLSUMapFinderPlus.get("Taft Gate") == 0);

        // ---- binary search ----
        boolean same = true;
        int worst = 0;
        for (int i = 0; i < n; i++) {
            String name = DLSUMapFinder.places[i].name;
            int id = DLSUMapFinderPlus.find(name);
            worst = Math.max(worst, DLSUMapFinderPlus.compares);
            same &= id == DLSUMapFinder.find(name);
        }
        check("binary search gives the same ids as linear search", same);
        check("binary search needs at most 4 comparisons (worst: " + worst
              + ")", worst <= 4);
        DLSUMapFinderPlus.find("Library");
        int miss = DLSUMapFinderPlus.compares;
        DLSUMapFinder.find("Library");
        check("a miss takes " + miss + " comparisons, not "
              + DLSUMapFinder.compares, miss <= 4
              && DLSUMapFinder.compares == 15);
        check("binary search ignores capitals and spaces",
                DLSUMapFinderPlus.find("  andrew   HALL ") == 2);

        // ---- Dijkstra ----
        check("St. La Salle Hall -> Henry Sy Hall is 145 m (BFS gave 230)",
                meters('M', "St. La Salle Hall", "Henry Sy Hall") == 145);
        check("men: Andrew Stairs -> Andrew Elevator is 22 m",
                meters('M', "Andrew Stairs", "Andrew Elevator") == 22);
        check("women: Andrew Stairs -> Andrew Elevator is 55 m",
                meters('F', "Andrew Stairs", "Andrew Elevator") == 55);
        check("no path to the Rooftop Garden",
                meters('M', "Henry Sy Hall", "Rooftop Garden") == -1);
        allPairs("dlsu_map.txt");
        DLSUMapFinderPlus.load("mall_map.txt");
        allPairs("mall_map.txt");

        System.out.println(failed == 0 ? "\nAll tests passed."
                : "\n" + failed + " test(s) FAILED.");
        System.exit(failed == 0 ? 0 : 1);
    }
}
