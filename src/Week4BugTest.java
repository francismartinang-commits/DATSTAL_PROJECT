import java.io.*;

/** Week 4 regression tests: one check for every bug that was fixed. */
public class Week4BugTest {
    static int failed;

    /** Print PASS or FAIL for one check and count the failures. */
    static void check(String what, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
        if (!ok) failed++;
    }

    /** Write a small text file for the loader tests. */
    static void write(String file, String... lines) throws IOException {
        try (PrintWriter w = new PrintWriter(new FileWriter(file))) {
            for (String s : lines) w.println(s);
        }
    }

    /** Run one action with System.out captured, and return what it printed. */
    static String capture(Runnable action) {
        PrintStream real = System.out;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buf));
        try { action.run(); } finally { System.setOut(real); }
        return buf.toString();
    }

    /** Run menu 3 with the typed answers and return what it printed. */
    static String route(String... typed) {
        StringBuilder text = new StringBuilder();
        for (String s : typed) text.append(s).append('\n');
        DLSUMapFinder.in = new BufferedReader(new StringReader(text + ""));
        return capture(DLSUMapFinder::route);
    }

    /** Run every bug check and print the result. */
    public static void main(String[] args) throws IOException {
        DLSUMapFinder.gender = 'M';

        // BUG 1: menu 2 listed "Taft Gate" 15 times (load never sorted)
        capture(() -> DLSUMapFinder.load("dlsu_map.txt"));
        String list = capture(DLSUMapFinder::list);
        check("BUG 1  menu 2 starts with Agno Food Court",
                list.contains(" 1. Agno Food Court"));
        check("BUG 1  menu 2 ends with University Chapel",
                list.contains("15. University Chapel"));
        check("BUG 1  menu 2 no longer repeats Taft Gate",
                list.indexOf("Taft Gate") == list.lastIndexOf("Taft Gate"));

        // BUG 3: the "graph" switch printed nothing
        DLSUMapFinder.showGraph = true;
        String g = capture(() -> DLSUMapFinder.load("dlsu_map.txt"));
        DLSUMapFinder.showGraph = false;
        check("BUG 3  graph switch prints the graph after loading",
                g.contains("Graph (15 places, 21 pathways)"));

        // BUG 4: the "* = avoided" line showed when nothing was avoided
        java.io.File one = new java.io.File("one_place_test.txt");
        write(one.getName(), "PLACE,Only Room,PLACE");
        capture(() -> DLSUMapFinder.load(one.getName()));
        check("BUG 4  no legend when no place is avoided",
                !capture(DLSUMapFinder::list).contains("avoided"));
        capture(() -> DLSUMapFinder.load("dlsu_map.txt"));
        check("BUG 4  legend shown when places are avoided",
                capture(DLSUMapFinder::list).contains("avoided"));
        one.delete();

        // BUG 2: an unusable file must not destroy the loaded map
        write("junk_map_test.txt", "hello world", "PLACE,Only a name");
        capture(() -> DLSUMapFinder.load("junk_map_test.txt"));
        check("BUG 2  junk file keeps the old places (15)",
                DLSUMapFinder.n == 15);
        check("BUG 2  junk file keeps the old graph (21 pathways)",
                DLSUMapFinder.paths == 21);
        check("BUG 2  old places can still be searched",
                DLSUMapFinder.find("Taft Gate") == 0);
        new File("junk_map_test.txt").delete();

        // BUG 6: a file name typed with quotes (Windows "Copy as path")
        write("tiny_map_test.txt", "PLACE,Only,PLACE");
        capture(() -> DLSUMapFinder.load("tiny_map_test.txt"));
        capture(() -> DLSUMapFinder.load("\"dlsu_map.txt\""));
        check("BUG 6  quoted file name loads the 15 places",
                DLSUMapFinder.n == 15);
        new File("tiny_map_test.txt").delete();

        // BUG 7: blank start and destination
        String out = route("", "");
        check("BUG 7  blank names no longer print unknown place ''",
                !out.contains("''"));
        check("BUG 7  blank names ask for a start and a destination",
                out.contains("please type"));

        // BUG 8: Week2Test deleted any file named bad_map.txt
        File demo = new File("bad_map.txt");
        boolean had = demo.exists();
        check("BUG 8  the demo file bad_map.txt is still there", had);

        System.out.println(failed == 0 ? "\nAll tests passed."
                : "\n" + failed + " test(s) FAILED.");
        System.exit(failed == 0 ? 0 : 1);
    }
}
