package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.CategoryDao;
import com.scc.dao.ClaimDao;
import com.scc.dao.ItemDao;
import com.scc.model.Category;
import com.scc.model.ClaimRecord;
import com.scc.model.Item;
import com.scc.model.User;

import java.util.ArrayList;
import java.util.List;

// All item / report / claim screens live here so Admin, Staff and User menus can share them.
public class ItemUi {
    private final ItemDao itemDao = new ItemDao();
    private final CategoryDao categoryDao = new CategoryDao();
    private final ClaimDao claimDao = new ClaimDao();
    private final ActivityLogDao logDao = new ActivityLogDao();
    private final Input in;

    public ItemUi(Input in) {
        this.in = in;
    }

    // ---------------------------------------------------------------- CREATE

    // Staff/Admin: record an item that was turned in.
    public void addFoundItem(User staff) {
        System.out.println();
        System.out.println("ADD FOUND ITEM");
        String name = in.required("Enter item name: ", "Item name cannot be empty.");
        String description = in.line("Enter description: ");
        String location = in.line("Enter location found: ");
        int categoryId = chooseCategory("Category ID: ", false);

        int itemId = itemDao.addItem(staff.id(), name, description, categoryId, location, "FOUND");
        if (itemId > 0) {
            System.out.println("Success! Item #" + itemId + " (" + name + ") has been added.");
            logDao.logAction(staff.id(), "ITEM_ADDED",
                    staff.roles() + " [" + staff.id() + "] added found item #" + itemId + ": " + name);
        } else {
            System.out.println("Could not add the item. Please try again.");
        }
    }

    // User: report something they lost.
    public void reportLostItem(User user) {
        System.out.println();
        System.out.println("REPORT A LOST ITEM");
        String name = in.required("Enter item name: ", "Item name cannot be empty.");
        String description = in.line("Enter description (color, brand, marks): ");
        String location = in.line("Enter where you last saw it: ");
        int categoryId = chooseCategory("Category ID: ", false);

        int itemId = itemDao.addItem(user.id(), name, description, categoryId, location, "LOST");
        if (itemId > 0) {
            System.out.println("Report submitted! Your report number is #" + itemId + ".");
            logDao.logAction(user.id(), "REPORT_CREATED",
                    "User [" + user.id() + "] reported lost item #" + itemId + ": " + name);
        } else {
            System.out.println("Could not submit the report. Please try again.");
        }
    }

    // Staff/Admin: release a found item to the owner who reported it lost, after checking their ID.
    public void processClaim(User staff) {
        System.out.println();
        System.out.println("PROCESS CLAIM / RELEASE ITEM");

        System.out.println("Found items waiting for an owner:");
        printItems(itemDao.getByStatus("FOUND"), false);
        System.out.println("Open lost reports:");
        printItems(itemDao.getByStatus("LOST"), true);

        Item found = null;
        while (found == null) {
            int id = in.integer("Enter FOUND Item ID (0 to cancel): ");
            if (id == 0) {
                System.out.println("Claim cancelled.");
                return;
            }
            Item item = itemDao.getItemById(id);
            if (item == null || !item.status().equals("FOUND")) {
                System.out.println("Item #" + id + " is not a FOUND item. Try again.");
            } else {
                found = item;
            }
        }

        Item lost = null;
        while (lost == null) {
            int id = in.integer("Enter the owner's LOST report ID (0 to cancel): ");
            if (id == 0) {
                System.out.println("Claim cancelled.");
                return;
            }
            Item item = itemDao.getItemById(id);
            if (item == null || !item.status().equals("LOST")) {
                System.out.println("Report #" + id + " is not an open lost report. Try again.");
            } else {
                lost = item;
            }
        }

        System.out.println();
        System.out.println("Releasing item #" + found.id() + " (" + found.name() + ")");
        System.out.println("To owner: " + lost.reporterName() + " (contact: " + lost.reporterContact() + ")");
        System.out.println("Based on lost report #" + lost.id() + " (" + lost.name() + ")");

        String idPresented = in.required("Enter ID presented (type and number): ", "ID details are required.");
        if (!in.yesNo("Does the ID show the name '" + lost.reporterName() + "'?")) {
            System.out.println("Release refused. Item stays with the office.");
            return;
        }

        int claimId = claimDao.releaseItem(found.id(), lost.id(), lost.reportedBy(), idPresented, staff.id());
        if (claimId > 0) {
            System.out.println("Success! Claim #" + claimId + " recorded. Both records are now CLAIMED.");
            logDao.logAction(staff.id(), "ITEM_RELEASED",
                    "Claim #" + claimId + ": item #" + found.id() + " released by " + staff.username()
                            + " [" + staff.id() + "] to " + lost.reporterName() + " [" + lost.reportedBy() + "]");
        } else {
            System.out.println("Could not record the release. Nothing was changed.");
        }
    }

    // ---------------------------------------------------------------- READ

    public void searchItems() {
        System.out.println();
        System.out.println("SEARCH ITEMS");
        String keyword = in.line("Keyword (press Enter to skip): ");
        int categoryId = chooseCategory("Category ID (0 = any): ", true);

        System.out.println(" [1] Any   [2] Lost   [3] Found   [4] Claimed");
        String status = null;
        while (true) {
            int s = in.integer("Status: ");
            if (s == 1) break;
            if (s == 2) { status = "LOST"; break; }
            if (s == 3) { status = "FOUND"; break; }
            if (s == 4) { status = "CLAIMED"; break; }
            System.out.println("Please choose 1 to 4.");
        }

        printItems(itemDao.search(keyword, categoryId, status), false);
    }

    // User: status of their own reports.
    public void viewMyReports(User user) {
        System.out.println();
        System.out.println("MY REPORTS");
        printItems(itemDao.getByReporter(user.id()), false);
    }

    // Staff/Admin: lost reports together with the owner's contact number.
    public void viewLostReports() {
        System.out.println();
        System.out.println("LOST ITEM REPORTS");
        printItems(itemDao.getByStatus("LOST"), true);
    }

    public void viewClaimRecords() {
        System.out.println();
        System.out.println("CLAIM RECORDS");
        List<String[]> rows = new ArrayList<>();
        for (ClaimRecord c : claimDao.getAllClaims()) {
            rows.add(new String[]{String.valueOf(c.claimId()), c.itemId() + " " + c.itemName(),
                    c.claimantName(), c.idPresented(), c.staffName(), c.dateReleased()});
        }
        Table.print(new String[]{"Claim", "Item", "Claimant", "ID Presented", "Released By", "Date"}, rows);
    }

    // ---------------------------------------------------------------- UPDATE

    public void editItem(User actor) {
        System.out.println();
        System.out.println("EDIT ITEM DETAILS");
        Item item = askForItem("Enter Item ID to edit (0 to cancel): ");
        if (item == null) return;

        if (item.status().equals("CLAIMED")) {
            System.out.println("This item was already released and cannot be edited.");
            return;
        }

        System.out.println("Press Enter to keep the current value.");
        String name = in.line("Name [" + item.name() + "]: ");
        String description = in.line("Description [" + nz(item.description()) + "]: ");
        String location = in.line("Location [" + nz(item.location()) + "]: ");
        int categoryId = chooseCategory("Category ID (0 = keep " + item.categoryName() + "): ", true);

        boolean ok = itemDao.updateItem(item.id(),
                name.isEmpty() ? item.name() : name,
                description.isEmpty() ? item.description() : description,
                categoryId == 0 ? item.categoryId() : categoryId,
                location.isEmpty() ? item.location() : location);

        if (ok) {
            System.out.println("Success! Item #" + item.id() + " has been updated.");
            logDao.logAction(actor.id(), "ITEM_EDITED",
                    actor.roles() + " [" + actor.id() + "] edited item #" + item.id());
        } else {
            System.out.println("Could not update the item. Please try again.");
        }
    }

    // CLAIMED is not allowed here: an item only becomes CLAIMED through Process Claim.
    public void updateItemStatus(User actor) {
        System.out.println();
        System.out.println("UPDATE ITEM STATUS");
        Item item = askForItem("Enter Item ID to update (0 to cancel): ");
        if (item == null) return;

        if (item.status().equals("CLAIMED")) {
            System.out.println("This item was already released and its status cannot be changed.");
            return;
        }

        String newStatus;
        while (true) {
            newStatus = in.line("Enter new status (LOST, FOUND) or 0 to cancel: ").toUpperCase();
            if (newStatus.equals("0")) {
                System.out.println("Update cancelled.");
                return;
            }
            if (newStatus.equals("LOST") || newStatus.equals("FOUND")) break;
            System.out.println("Invalid status. Use Process Claim to mark an item as CLAIMED.");
        }

        if (itemDao.updateItemStatus(item.id(), newStatus)) {
            System.out.println("Success! Item #" + item.id() + " is now " + newStatus + ".");
            logDao.logAction(actor.id(), "ITEM_STATUS_UPDATED",
                    "Updated Item #" + item.id() + " status from " + item.status() + " to " + newStatus);
        } else {
            System.out.println("Could not update the item. Please try again.");
        }
    }

    // ---------------------------------------------------------------- DELETE

    // User: cancel their own report (only while it is still LOST).
    public void cancelMyReport(User user) {
        System.out.println();
        System.out.println("CANCEL A REPORT");

        List<Item> mine = new ArrayList<>();
        for (Item i : itemDao.getByReporter(user.id())) {
            if (i.status().equals("LOST")) mine.add(i);
        }
        if (mine.isEmpty()) {
            System.out.println("You have no open lost reports to cancel.");
            return;
        }
        printItems(mine, false);

        Item target = null;
        while (target == null) {
            int id = in.integer("Enter Report ID to cancel (0 to go back): ");
            if (id == 0) return;
            for (Item i : mine) {
                if (i.id() == id) target = i;
            }
            if (target == null) System.out.println("Report #" + id + " is not one of your open reports.");
        }

        if (!in.yesNo("Cancel report #" + target.id() + " (" + target.name() + ")?")) {
            System.out.println("Nothing was cancelled.");
            return;
        }

        if (itemDao.deleteOwnLostReport(target.id(), user.id())) {
            System.out.println("Your report has been cancelled.");
            logDao.logAction(user.id(), "REPORT_CANCELLED",
                    "User [" + user.id() + "] cancelled report #" + target.id() + ": " + target.name());
        } else {
            System.out.println("Could not cancel the report. Please try again.");
        }
    }

    // Admin: delete duplicate or wrong items.
    public void deleteItem(User admin) {
        System.out.println();
        System.out.println("DELETE ITEM");
        Item item = askForItem("Enter Item ID to delete (0 to cancel): ");
        if (item == null) return;

        if (!in.yesNo("Permanently delete item #" + item.id() + " (" + item.name() + ")?")) {
            System.out.println("Nothing was deleted.");
            return;
        }

        if (itemDao.deleteItem(item.id())) {
            System.out.println("Item #" + item.id() + " has been deleted.");
            logDao.logAction(admin.id(), "ITEM_DELETED",
                    "Admin [" + admin.id() + "] deleted item #" + item.id() + ": " + item.name());
        } else {
            System.out.println("Could not delete the item (items with a claim record cannot be deleted).");
        }
    }

    // ---------------------------------------------------------------- helpers

    // Asks for an item ID until it exists. Returns null if the person types 0.
    private Item askForItem(String prompt) {
        while (true) {
            int id = in.integer(prompt);
            if (id == 0) {
                System.out.println("Cancelled.");
                return null;
            }
            Item item = itemDao.getItemById(id);
            if (item != null) return item;
            System.out.println("Item #" + id + " does not exist. Try again.");
        }
    }

    // allowAny = true lets the person type 0 to mean "no category" / "keep current".
    private int chooseCategory(String prompt, boolean allowAny) {
        List<Category> cats = categoryDao.getAll();
        for (Category c : cats) {
            System.out.println(" [" + c.id() + "] " + c.name());
        }
        while (true) {
            int id = in.integer(prompt);
            if (id == 0 && allowAny) return 0;
            for (Category c : cats) {
                if (c.id() == id) return id;
            }
            System.out.println("Invalid category. Try again.");
        }
    }

    // showOwner adds the reporter's name and contact number (Staff/Admin only).
    private void printItems(List<Item> items, boolean showOwner) {
        List<String[]> rows = new ArrayList<>();
        for (Item i : items) {
            if (showOwner) {
                rows.add(new String[]{String.valueOf(i.id()), i.name(), i.categoryName(), i.location(),
                        i.status(), i.dateReported(), i.reporterName(), i.reporterContact()});
            } else {
                rows.add(new String[]{String.valueOf(i.id()), i.name(), i.categoryName(), i.location(),
                        i.status(), i.dateReported()});
            }
        }
        String[] headers = showOwner
                ? new String[]{"ID", "Item", "Category", "Location", "Status", "Reported", "Owner", "Contact"}
                : new String[]{"ID", "Item", "Category", "Location", "Status", "Reported"};
        Table.print(headers, rows);
    }

    private String nz(String s) {
        return s == null ? "" : s;
    }
}