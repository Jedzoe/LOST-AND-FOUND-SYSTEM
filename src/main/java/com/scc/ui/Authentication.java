package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.UserDao;
import com.scc.model.User;

public class Authentication {
    private final ActivityLogDao logDao = new ActivityLogDao();
    private final UserDao userDao;
    private final Input in;

    public Authentication(UserDao userDao, Input in) {
        this.userDao = userDao;
        this.in = in;
    }

    public void start() {
        boolean running = true;
        while (running) {
            System.out.println("========================================");
            System.out.println("      LOST AND FOUND ITEM TRACKING      ");
            System.out.println("            AND CLAIM SYSTEM            ");
            System.out.println("========================================");
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("3. Exit");
            int choice = in.integer("Choose an option: ");

            switch (choice) {
                case 1 -> handleLogin();
                case 2 -> handleRegister();
                case 3 -> {
                    System.out.println("Exiting the system. Goodbye!");
                    running = false;
                }
                default -> System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    private void handleLogin() {
        String username = in.line("Enter username: ");
        String password = in.line("Enter password: ");

        User user = userDao.login(username, password);

        if (user == null) {
            // Attach to the account if the username exists, otherwise log without a user ID.
            logDao.logAction(userDao.findIdByUsername(username), "FAILED_LOGIN",
                    "Failed login attempt for username '" + username + "'.");
            return;
        }

        System.out.println("Login successful! Welcome, " + user.username() + " ROLE: " + user.roles());
        logDao.logAction(user.id(), "LOGIN", user.username() + " (ID: " + user.id() + ") logged in.");

        switch (user.roles()) {
            case "ADMIN" -> new AdminMenu(userDao, in).display(user);
            case "STAFF" -> new StaffMenu(userDao, in).display(user);
            case "USER" -> new UserMenu(userDao, in).display(user);
            default -> System.out.println("Unknown role. Access denied.");
        }

        logDao.logAction(user.id(), "LOGOUT", user.username() + " (ID: " + user.id() + ") logged out.");
    }

    // Public sign-up always creates a USER account. An Admin can promote it to STAFF/ADMIN later.
    private void handleRegister() {
        String username = in.required("Enter a new username: ", "Username is required.");
        String password = in.required("Enter a new password: ", "Password is required.");
        String fullName = in.required("Enter full name: ", "Full name is required.");

        String contactNumber;
        while (true) {
            contactNumber = in.line("Enter contact number (11 digits): ");
            if (contactNumber.matches("\\d{11}")) break;
            System.out.println("Invalid contact number. Please enter 11 digits.");
        }

        int newId = userDao.registerUser(username, password, fullName, contactNumber);
        if (newId > 0) {
            System.out.println("Registered successfully. Please wait for admin approval.");
            logDao.logAction(newId, "ACCOUNT_CREATED",
                    "New account '" + username + "' (ID: " + newId + ") registered as USER.");
        }
    }
}