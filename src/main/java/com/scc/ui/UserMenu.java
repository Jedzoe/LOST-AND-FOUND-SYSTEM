package com.scc.ui;

import com.scc.dao.UserDao;
import com.scc.model.User;

public class UserMenu {
    private final UserDao userDao;
    private final Input in;
    private final ItemUi items;

    public UserMenu(UserDao userDao, Input in) {
        this.userDao = userDao;
        this.in = in;
        this.items = new ItemUi(in);
    }

    public void display(User user) {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("========================================");
            System.out.println("               USER MENU                ");
            System.out.println("========================================");
            System.out.println(" [1] Report a Lost Item");
            System.out.println(" [2] Search Items");
            System.out.println(" [3] View Report Status");
            System.out.println(" [4] Cancel Report");
            System.out.println(" [0] Logout");
            System.out.println("----------------------------------------");
            String choice = in.line("Choose an option: ");

            switch (choice) {
                case "1" -> items.reportLostItem(user);
                case "2" -> items.searchItems();
                case "3" -> items.viewMyReports(user);
                case "4" -> items.cancelMyReport(user);
                case "0" -> {
                    System.out.println("You have been logged out.");
                    running = false;
                }
                default -> System.out.println("Invalid choice. Please try again.");
            }
        }
    }
}