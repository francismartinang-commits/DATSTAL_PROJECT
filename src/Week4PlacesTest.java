/** Week 4: test the program with different places and both genders. */
public class Week4PlacesTest {
    static int failed;

    /** Print PASS or FAIL for one check and count the failures. */
    static void check(String what, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
        if (!ok) failed++;
    }

    /** BFS result for one user: "N stops, M m", or "no path". */
    static String route(char g, String from, String to) {
        DLSUMapFinder.gender = g;
        int s = DLSUMapFinder.find(from), t = DLSUMapFinder.find(to);
        int[] prev = new int[DLSUMapFinder.n];
        int[] dist = new int[DLSUMapFinder.n];
        if (!DLSUMapFinder.bfs(s, t, prev, dist)) return "no path";
        int stops = 0;
        for (int v = t; v != s; v = prev[v]) stops++;
        return stops + (stops == 1 ? " stop, " : " stops, ") + dist[t] + " m";
    }

    /** One table row: what BFS finds must equal the expected text. */
    static void row(char g, String from, String to, String expected) {
        String got = route(g, from, to);
        check(g + "  " + from + " -> " + to + " : " + got
              + (got.equals(expected) ? "" : "   (expected " + expected + ")"),
              got.equals(expected));
    }

    /** Meters of the pathway between two joined places (-1 if none). */
    static int meters(int a, int b) {
        for (DLSUMapFinder.Edge e = DLSUMapFinder.adj[a]; e != null;
             e = e.next)
            if (e.to == b) return e.w;
        return -1;
    }

    /** All pairs, both genders: BFS must agree with Floyd-Warshall. */
    static void allPairs(String map) {
        int n = DLSUMapFinder.n, none = 1000000, pairs = 0, wrong = 0;
        for (char g : new char[] {'M', 'F'}) {
            DLSUMapFinder.gender = g;
            int[][] d = new int[n][n];             // fewest stops, other way
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++) d[i][j] = (i == j) ? 0 : none;
            for (int i = 0; i < n; i++)
                for (DLSUMapFinder.Edge e = DLSUMapFinder.adj[i]; e != null;
                     e = e.next)
                    if (!DLSUMapFinder.blocked(i)
                            && !DLSUMapFinder.blocked(e.to)) d[i][e.to] = 1;
            for (int k = 0; k < n; k++)
                for (int i = 0; i < n; i++)
                    for (int j = 0; j < n; j++)
                        if (d[i][k] + d[k][j] < d[i][j])
                            d[i][j] = d[i][k] + d[k][j];
            for (int s = 0; s < n; s++)
                for (int t = 0; t < n; t++) {
                    if (s == t || DLSUMapFinder.blocked(s)
                               || DLSUMapFinder.blocked(t)) continue;
                    pairs++;
                    int[] prev = new int[n], dist = new int[n];
                    boolean found = DLSUMapFinder.bfs(s, t, prev, dist);
                    int stops = 0, sum = 0;
                    boolean legal = true;          // no blocked stop on route
                    for (int v = t; found && v != s; v = prev[v]) {
                        stops++;
                        sum += meters(prev[v], v);
                        if (DLSUMapFinder.blocked(v)) legal = false;
                    }
                    boolean same = found
                        ? stops == d[s][t] && sum == dist[t] && legal
                        : d[s][t] >= none;
                    if (!same) wrong++;
                }
        }
        check(map + ": all " + pairs + " routes agree with Floyd-Warshall, "
              + "none uses a blocked place", wrong == 0);
    }

    /** Build a star ('S') or a chain ('C') of count places by hand. */
    static void build(int count, char shape) {
        DLSUMapFinder.n = DLSUMapFinder.paths = 0;
        DLSUMapFinder.adj = new DLSUMapFinder.Edge[DLSUMapFinder.MAX];
        for (int i = 0; i < count; i++) DLSUMapFinder.addPlace("Room " + i, 0);
        for (int i = 1; i < count; i++)
            DLSUMapFinder.addPath(shape == 'S' ? 0 : i - 1, i, 1);
    }

    /** Run every places check and print the result. */
    public static void main(String[] args) {
        System.out.println("--- Map 1: dlsu_map.txt ---");
        DLSUMapFinder.load("dlsu_map.txt");
        row('M', "Taft Gate", "Gokongwei Hall", "3 stops, 255 m");
        row('F', "Taft Gate", "Gokongwei Hall", "3 stops, 255 m");
        row('M', "Andrew Stairs", "Andrew Elevator", "2 stops, 22 m");
        row('F', "Andrew Stairs", "Andrew Elevator", "2 stops, 55 m");
        row('M', "Andrew Stairs", "Andrew CR (Men)", "1 stop, 10 m");
        row('F', "Andrew Stairs", "Andrew CR (Women)", "2 stops, 45 m");
        row('M', "St. La Salle Hall", "Henry Sy Hall", "2 stops, 230 m");
        row('F', "University Chapel", "Agno Food Court", "2 stops, 180 m");
        row('M', "Agno Food Court", "Taft Gate", "2 stops, 160 m");
        row('F', "Andrew CR (Women)", "Henry Sy Elevator", "3 stops, 175 m");
        row('M', "Henry Sy Hall", "Rooftop Garden", "no path");
        row('F', "Henry Sy Elevator", "Rooftop Garden", "no path");
        allPairs("dlsu_map.txt");

        System.out.println("\n--- Map 2: mall_map.txt (other places) ---");
        DLSUMapFinder.load("mall_map.txt");
        row('M', "Food Hall", "Cinema", "2 stops, 35 m");
        row('F', "Food Hall", "Cinema", "3 stops, 180 m");
        row('M', "Main Entrance", "Cinema", "3 stops, 160 m");
        row('F', "Main Entrance", "Cinema", "3 stops, 160 m");
        row('F', "Bookstore", "North Stairs", "2 stops, 22 m");
        row('M', "Bookstore", "North Stairs", "4 stops, 195 m");
        row('M', "Parking Lot", "Rooftop Deck", "4 stops, 150 m");
        row('F', "Main Entrance", "Loading Dock", "no path");
        allPairs("mall_map.txt");

        System.out.println("\n--- Stress: maps of 100 places (the limit) ---");
        build(100, 'S');
        row('M', "Room 0", "Room 99", "1 stop, 1 m");
        row('M', "Room 1", "Room 99", "2 stops, 2 m");
        check("star map really holds 100 places (queue held 99 at once)",
              DLSUMapFinder.n == 100);
        build(100, 'C');
        row('M', "Room 0", "Room 99", "99 stops, 99 m");

        System.out.println(failed == 0 ? "\nAll tests passed."
                : "\n" + failed + " test(s) FAILED.");
        System.exit(failed == 0 ? 0 : 1);
    }
}
