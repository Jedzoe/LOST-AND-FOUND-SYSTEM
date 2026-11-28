package com.scc.ui;

import com.scc.dao.UserDao;
import com.scc.model.User;

public class StaffMenu {
    private final UserDao userDao;
    private final Input in;
    private final ItemUi items;

    public StaffMenu(UserDao userDao, Input in) {
        this.userDao = userDao;
        this.in = in;
        this.items = new ItemUi(in);
    }

    public void display(User user) {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("========================================");
            System.out.println("               STAFF MENU               ");
            System.out.println("========================================");
            System.out.println(" [1] Add Found Item");
            System.out.println(" [2] Search Items");
            System.out.println(" [3] Edit Item Details");
            System.out.println(" [4] Update Item Status");
            System.out.println(" [5] Process Claim / Release Item");
            System.out.println(" [6] View Lost Item Reports");
            System.out.println(" [7] View Claim Records");
            System.out.println(" [0] Logout");
            System.out.println("----------------------------------------");
            String choice = in.line("Choose an option: ");

            switch (choice) {
                case "1" -> items.addFoundItem(user);
                case "2" -> items.searchItems();
                case "3" -> items.editItem(user);
                case "4" -> items.updateItemStatus(user);
                case "5" -> items.processClaim(user);
                case "6" -> items.viewLostReports();
                case "7" -> items.viewClaimRecords();
                case "0" -> {
                    System.out.println("You have been logged out.");
                    running = false;
                }
                default -> System.out.println("Invalid choice. Please try again.");
            }
        }
    }
}