package com.scc.ui;

import java.util.List;

// Prints any rows as an aligned table, so each menu doesn't need its own printf formats.
public class Table {
    private static final int MAX_WIDTH = 30;

    public static void print(String[] headers, List<String[]> rows) {
        if (rows.isEmpty()) {
            System.out.println("Nothing to show.");
            return;
        }

        int[] w = new int[headers.length];
        for (int i = 0; i < headers.length; i++) {
            w[i] = headers[i].length();
        }
        for (String[] r : rows) {
            for (int i = 0; i < w.length; i++) {
                w[i] = Math.max(w[i], Math.min(MAX_WIDTH, cell(r[i]).length()));
            }
        }

        StringBuilder b = new StringBuilder("+");
        for (int x : w) {
            b.append("-".repeat(x + 2)).append("+");
        }
        String border = b.toString();

        System.out.println(border);
        printRow(headers, w);
        System.out.println(border);
        for (String[] r : rows) {
            printRow(r, w);
        }
        System.out.println(border);
    }

    private static void printRow(String[] cells, int[] w) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < w.length; i++) {
            sb.append(" ").append(String.format("%-" + w[i] + "s", shorten(cell(cells[i]), w[i]))).append(" |");
        }
        System.out.println(sb);
    }

    private static String cell(String s) {
        return s == null ? "" : s;
    }

    private static String shorten(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}