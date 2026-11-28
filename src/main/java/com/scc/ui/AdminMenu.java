package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.ReportDao;
import com.scc.dao.UserDao;
import com.scc.model.ActivityLog;
import com.scc.model.SummaryReport;
import com.scc.model.User;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminMenu {
    private final UserDao userDao;
    private final ActivityLogDao logDao = new ActivityLogDao();
    private final ReportDao reportDao = new ReportDao();
    private final Input in;
    private final ItemUi items;

    public AdminMenu(UserDao userDao, Input in) {
        this.userDao = userDao;
        this.in = in;
        this.items = new ItemUi(in);
    }

    public void display(User admin) {
        boolean running = true;

        while (running) {
            System.out.println();
            System.out.println("========================================");
            System.out.println("               ADMIN MENU               ");
            System.out.println("========================================");
            System.out.println(" [1] Manage Items");
            System.out.println(" [2] Manage Users & Roles");
            System.out.println(" [3] View Lost Item Reports");
            System.out.println(" [4] View Claim Records");
            System.out.println(" [5] View Summary Report");
            System.out.println(" [6] View Activity & Audit Logs");
            System.out.println(" [0] Logout");
            System.out.println("----------------------------------------");
            String choice = in.line("Choose an option: ");

            switch (choice) {
                case "1" -> manageItems(admin);
                case "2" -> manageUsers(admin);
                case "3" -> items.viewLostReports();
                case "4" -> items.viewClaimRecords();
                case "5" -> viewSummaryReport();
                case "6" -> viewAuditLogs();
                case "0" -> {
                    System.out.println("You have been logged out.");
                    running = false;
                }
                default -> System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    // ================================================================ ITEMS

    private void manageItems(User admin) {
        boolean running = true;

        while (running) {
            System.out.println();
            System.out.println("========================================");
            System.out.println("              MANAGE ITEMS              ");
            System.out.println("========================================");
            System.out.println(" [1] Add Found Item");
            System.out.println(" [2] Search Items");
            System.out.println(" [3] Edit Item Details");
            System.out.println(" [4] Update Item Status");
            System.out.println(" [5] Process Claim / Release Item");
            System.out.println(" [6] Delete Item");
            System.out.println(" [0] Back");
            System.out.println("----------------------------------------");
            String choice = in.line("Choose an option: ");

            switch (choice) {
                case "1" -> items.addFoundItem(admin);
                case "2" -> items.searchItems();
                case "3" -> items.editItem(admin);
                case "4" -> items.updateItemStatus(admin);
                case "5" -> items.processClaim(admin);
                case "6" -> items.deleteItem(admin);
                case "0" -> running = false;
                default -> System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    // ================================================================ USERS

    private void manageUsers(User admin) {
        boolean running = true;

        while (running) {
            System.out.println();
            System.out.println("========================================");
            System.out.println("          MANAGE USERS & ROLES          ");
            System.out.println("========================================");
            System.out.println(" [1] View All System Users");
            System.out.println(" [2] View Pending Registrations");
            System.out.println(" [3] Approve User Account");
            System.out.println(" [4] Update User Role and Status");
            System.out.println(" [5] Edit User Details");
            System.out.println(" [6] Deactivate User Account");
            System.out.println(" [0] Back");
            System.out.println("----------------------------------------");
            String choice = in.line("Choose an option: ");

            switch (choice) {
                case "1" -> {
                    System.out.println("\nALL SYSTEM USERS");
                    printUserTable(userDao.getAllUsers());
                }
                case "2" -> {
                    System.out.println("\nPENDING REGISTRATIONS");
                    printUserTable(userDao.getPendingUsers());
                }
                case "3" -> approveUser(admin);
                case "4" -> updateUserRoleAndStatus(admin);
                case "5" -> editUserDetails(admin);
                case "6" -> deactivateUser(admin);
                case "0" -> running = false;
                default -> System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    private void approveUser(User admin) {
        List<User> pending = userDao.getPendingUsers();

        System.out.println("\nAPPROVE USER ACCOUNT");
        printUserTable(pending);
        if (pending.isEmpty()) return;

        User target = pickUser(pending, admin, "Enter User ID to approve (0 to cancel): ");
        if (target == null) {
            System.out.println("Approval cancelled.");
            return;
        }

        if (userDao.approveUser(target.id())) {
            System.out.println("Success! " + target.username() + " (" + target.roles() + ") has been approved.");
            logDao.logAction(admin.id(), "USER_APPROVED",
                    "Admin [" + admin.id() + "] approved User ID " + target.id());
        } else {
            System.out.println("Could not approve the account. Please try again.");
        }
    }

    private void updateUserRoleAndStatus(User admin) {
        List<User> allUsers = userDao.getAllUsers();

        System.out.println("\nUPDATE USER ROLE AND STATUS");
        printUserTable(allUsers);

        User target = pickUser(allUsers, admin, "Enter User ID to update (0 to cancel): ");
        if (target == null) {
            System.out.println("Update cancelled.");
            return;
        }

        String newRole = readChoice("Enter new Role (ADMIN, STAFF, USER) or 0 to cancel: ",
                "ADMIN", "STAFF", "USER");
        if (newRole == null) {
            System.out.println("Update cancelled.");
            return;
        }

        String newStatus = readChoice("Enter new Status (APPROVED, PENDING, REJECTED, INACTIVE) or 0 to cancel: ",
                "APPROVED", "PENDING", "REJECTED", "INACTIVE");
        if (newStatus == null) {
            System.out.println("Update cancelled.");
            return;
        }

        if (userDao.updateUserRoleAndStatus(target.id(), newRole, newStatus)) {
            System.out.println("Success! " + target.username() + " has been updated to Role: "
                    + newRole + ", Status: " + newStatus);
            logDao.logAction(admin.id(), "USER_UPDATED",
                    "Admin [" + admin.id() + "] updated User " + target.id() + ": " + newRole + "/" + newStatus);
        } else {
            System.out.println("Could not update the account. Please try again.");
        }
    }

    private void editUserDetails(User admin) {
        List<User> allUsers = userDao.getAllUsers();

        System.out.println("\nEDIT USER DETAILS");
        printUserTable(allUsers);

        User target = pickUser(allUsers, admin, "Enter User ID to edit (0 to cancel): ");
        if (target == null) {
            System.out.println("Edit cancelled.");
            return;
        }

        System.out.println("Press Enter to keep the current value.");
        String fullName = in.line("Full name [" + target.fullName() + "]: ");
        String contact;
        while (true) {
            contact = in.line("Contact number [" + target.contactNumber() + "]: ");
            if (contact.isEmpty() || contact.matches("\\d{11}")) break;
            System.out.println("Invalid contact number. Please enter 11 digits.");
        }

        if (userDao.updateUserDetails(target.id(),
                fullName.isEmpty() ? target.fullName() : fullName,
                contact.isEmpty() ? target.contactNumber() : contact)) {
            System.out.println("Success! Details of " + target.username() + " have been updated.");
            logDao.logAction(admin.id(), "USER_UPDATED",
                    "Admin [" + admin.id() + "] edited details of User " + target.id());
        } else {
            System.out.println("Could not update the details. Please try again.");
        }
    }

    // Soft delete: status becomes INACTIVE, the record is kept.
    private void deactivateUser(User admin) {
        List<User> allUsers = userDao.getAllUsers();

        System.out.println("\nDEACTIVATE USER ACCOUNT");
        printUserTable(allUsers);

        User target = pickUser(allUsers, admin, "Enter User ID to deactivate (0 to cancel): ");
        if (target == null) {
            System.out.println("Deactivation cancelled.");
            return;
        }
        if (!in.yesNo("Deactivate " + target.username() + "?")) {
            System.out.println("Deactivation cancelled.");
            return;
        }

        if (userDao.deactivateUser(target.id())) {
            System.out.println("Success! " + target.username() + " has been deactivated.");
            logDao.logAction(admin.id(), "USER_DEACTIVATED",
                    "Admin [" + admin.id() + "] deactivated User " + target.id());
        } else {
            System.out.println("Could not deactivate the account. Please try again.");
        }
    }

    // Returns the chosen user, or null if the admin types 0. Admins can't pick themselves.
    private User pickUser(List<User> users, User admin, String prompt) {
        while (true) {
            int id = in.integer(prompt);
            if (id == 0) return null;
            if (id == admin.id()) {
                System.out.println("You cannot change your own account. Please choose another user.");
                continue;
            }
            for (User u : users) {
                if (u.id() == id) return u;
            }
            System.out.println("ID " + id + " is not in the list. Try again.");
        }
    }

    // Returns the upper-cased choice if it is one of the options, or null on 0.
    private String readChoice(String prompt, String... options) {
        while (true) {
            String input = in.line(prompt).toUpperCase();
            if (input.equals("0")) return null;
            for (String o : options) {
                if (o.equals(input)) return o;
            }
            System.out.println("Invalid input. Please try again.");
        }
    }

    private void printUserTable(List<User> users) {
        List<String[]> rows = new ArrayList<>();
        for (User u : users) {
            rows.add(new String[]{String.valueOf(u.id()), u.username(), u.fullName(),
                    u.contactNumber(), u.roles(), u.status()});
        }
        Table.print(new String[]{"ID", "Username", "Full Name", "Contact", "Role", "Status"}, rows);
    }

    // ================================================================ REPORT

    private void viewSummaryReport() {
        System.out.println("\nMONTHLY LOST AND FOUND SUMMARY REPORT");
        String month;
        while (true) {
            month = in.line("Enter month (yyyy-MM), or press Enter for this month: ");
            if (month.isEmpty()) {
                month = YearMonth.now().toString();
                break;
            }
            if (month.matches("\\d{4}-(0[1-9]|1[0-2])")) break;
            System.out.println("Invalid format. Example: 2026-10");
        }

        SummaryReport r = reportDao.getMonthlySummary(month);
        if (r == null) {
            System.out.println("Could not build the report.");
            return;
        }

        System.out.println();
        System.out.println("Report for: " + r.month());
        System.out.println("Total items reported : " + r.total());
        System.out.println("Lost                 : " + r.lost());
        System.out.println("Found                : " + r.found());
        System.out.println("Claimed              : " + r.claimed());
        System.out.println("Unclaimed            : " + r.unclaimed());
        System.out.printf("Recovery rate        : %.1f%%%n", r.recoveryRate());
        System.out.println("Items per category:");
        for (Map.Entry<String, Integer> e : r.perCategory().entrySet()) {
            System.out.printf("  %-18s %d%n", e.getKey(), e.getValue());
        }

        if (in.yesNo("Save this report as .csv?")) {
            exportCsv(r);
        }
    }

    private void exportCsv(SummaryReport r) {
        String fileName = "summary_report_" + r.month() + ".csv";
        try (PrintWriter w = new PrintWriter(new FileWriter(fileName))) {
            w.println("Metric,Value");
            w.println("Month," + r.month());
            w.println("Total," + r.total());
            w.println("Lost," + r.lost());
            w.println("Found," + r.found());
            w.println("Claimed," + r.claimed());
            w.println("Unclaimed," + r.unclaimed());
            w.printf("Recovery Rate (%%),%.1f%n", r.recoveryRate());
            w.println();
            w.println("Category,Count");
            for (Map.Entry<String, Integer> e : r.perCategory().entrySet()) {
                w.println("\"" + e.getKey() + "\"," + e.getValue());
            }
            System.out.println("Saved to " + fileName);
        } catch (IOException e) {
            System.out.println("Could not save the file: " + e.getMessage());
        }
    }

    // ================================================================ LOGS

    private void viewAuditLogs() {
        boolean running = true;

        while (running) {
            System.out.println();
            System.out.println("========================================");
            System.out.println("           SYSTEM AUDIT LOGS            ");
            System.out.println("========================================");
            System.out.println(" [1] User Activity Log");
            System.out.println(" [2] Item and Claim Audit Log");
            System.out.println(" [3] View All System Logs");
            System.out.println(" [4] Filter Logs by User ID");
            System.out.println(" [0] Back");
            System.out.println("----------------------------------------");
            String choice = in.line("Choose an option: ");

            switch (choice) {
                case "1" -> printLogTable(logDao.getLogsByType(false));
                case "2" -> printLogTable(logDao.getLogsByType(true));
                case "3" -> printLogTable(logDao.getAllLogs());
                case "4" -> printLogTable(logDao.getLogsByUserId(in.integer("Enter User ID to filter: ")));
                case "0" -> running = false;
                default -> System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    private void printLogTable(List<ActivityLog> logs) {
        System.out.println();
        List<String[]> rows = new ArrayList<>();
        for (ActivityLog l : logs) {
            rows.add(new String[]{String.valueOf(l.logId()),
                    l.userId() == null ? "-" : String.valueOf(l.userId()),
                    l.actionType(), l.description(), l.timestamp()});
        }
        Table.print(new String[]{"ID", "User ID", "Action Type", "Description", "Timestamp"}, rows);
    }
}