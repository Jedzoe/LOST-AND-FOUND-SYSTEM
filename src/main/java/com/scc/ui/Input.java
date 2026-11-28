package com.scc.ui;

import java.util.Scanner;

// One place for all keyboard input. Always reads whole lines, so there are no leftover-newline bugs.
public class Input {
    private final Scanner sc;

    public Input(Scanner sc) {
        this.sc = sc;
    }

    public String line(String prompt) {
        System.out.print(prompt);
        return sc.hasNextLine() ? sc.nextLine().trim() : "";
    }

    // Keeps asking until the person types something.
    public String required(String prompt, String errorMessage) {
        while (true) {
            String value = line(prompt);
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println(errorMessage);
        }
    }

    public int integer(String prompt) {
        while (true) {
            String input = line(prompt);
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid number.");
            }
        }
    }

    public boolean yesNo(String prompt) {
        while (true) {
            String input = line(prompt + " (y/n): ").toLowerCase();
            if (input.equals("y") || input.equals("yes")) return true;
            if (input.equals("n") || input.equals("no")) return false;
            System.out.println("Please type y or n.");
        }
    }
}