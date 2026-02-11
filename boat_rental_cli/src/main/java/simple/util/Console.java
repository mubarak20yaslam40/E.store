package simple.util;

import java.util.Scanner;

public class Console {
    private static final Scanner sc = new Scanner(System.in);

    public static void title(String s) { System.out.println("== " + s + " =="); }
    public static void info(String s) { System.out.println(s); }
    public static void err(String s) { System.err.println("ERROR: " + s); }
    public static String ask(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }
}
