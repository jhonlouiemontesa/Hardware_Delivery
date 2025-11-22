package main;

import config.dbConnect;
import java.util.Scanner;
import java.util.List;
import java.util.Map;
import main.StaffDashboard;

public class AdminDashboard {
    private final Scanner sc;
    private final dbConnect con;
    private final int adminId;

    public AdminDashboard(Scanner sc, dbConnect con, int adminId) {
        this.sc = sc;
        this.con = con;
        this.adminId = adminId;
    }

    public void start() {
        int choice; 

        adminLoop: do {
            System.out.println("\n==================================");
            System.out.println(">>> ADMIN HARDWARE LOGS DASHBOARD (ID: " + this.adminId + ") <<<");
            System.out.println("==================================");
            System.out.println("1. Manage Staff Accounts (Approval)");
            System.out.println("2. Manage Hardware Delivery Logs"); // Changed from Inventory Items
            System.out.println("3. View System Report (Summary)");
            System.out.println("4. View System Logs (Detailed)"); 
            System.out.println("5. Logout (Return to Main Menu)"); 
            System.out.print("Enter choice: ");

            if (!sc.hasNextInt()) {
                System.out.println("❌ Invalid input. Please enter a number (1-5).");
                sc.nextLine();
                continue;
            }
            choice = sc.nextInt(); 
            sc.nextLine();

            switch (choice) {
                case 1:
                    manageStaffAccounts();
                    break;
                case 2:
                    System.out.println("\n--- HARDWARE DELIVERY LOGS MANAGEMENT (ADMIN VIEW) ---"); // Updated text
                    // Admin uses the StaffDashboard for delivery log management
                    new StaffDashboard(sc, con, this.adminId).start();
                    break;
                case 3:
                    viewSystemReport();
                    break;
                case 4: 
                    viewSystemLogs(); 
                    break;
                case 5: 
                    System.out.println("👋 Logging out Admin. Returning to Main Menu.");
                    break adminLoop;
                default:
                    System.out.println("❌ Invalid choice. Please select 1, 2, 3, 4, or 5.");
            }
        } while (true);
    }

// ----------------------------------------------------------------------
// -------------------- VIEW SYSTEM LOGS --------------------------------
// ----------------------------------------------------------------------

    private void viewSystemLogs() {
        System.out.println("\n--- SYSTEM LOGS (Last 20 Actions) ---");
        
        String sql = "SELECT log_id, user_id, action_type, description, log_timestamp " +
                     "FROM table_logs " +
                     "ORDER BY log_timestamp DESC LIMIT 20";
        
        List<Map<String, Object>> logs = con.fetchRecords(sql);
        
        if (logs.isEmpty()) {
            System.out.println("✅ Walay record sa table_logs.");
            return;
        }
        
        // Header
        System.out.printf("%-5s | %-8s | %-15s | %-20s | %s\n", 
                             "ID", "User ID", "ACTION TYPE", "TIMESTAMP", "DESCRIPTION");
        System.out.println("--------------------------------------------------------------------------------------------------");
        
        // Display logs
        for (Map<String, Object> log : logs) {
            // Using String.valueOf() handles potential nulls more gracefully
            String logId = String.valueOf(log.get("log_id"));
            String userId = String.valueOf(log.get("user_id"));
            String actionType = String.valueOf(log.get("action_type"));
            String description = String.valueOf(log.get("description"));
            
            // Limit description for neatness
            if (description.length() > 60) {
                description = description.substring(0, 57) + "...";
            }
            String timestamp = String.valueOf(log.get("log_timestamp"));
            
            System.out.printf("%-5s | %-8s | %-15s | %-20s | %s\n", 
                              logId, userId, actionType, timestamp, description);
        }
        System.out.println("--------------------------------------------------------------------------------------------------");
    }


// ----------------------------------------------------------------------
// -------------------- MANAGE STAFF ACCOUNTS (With Logging) ------------
// ----------------------------------------------------------------------

    private void manageStaffAccounts() {
        System.out.println("\n--- MANAGE STAFF ACCOUNTS (PENDING APPROVAL) ---");

        // Admin can only manage staff accounts, not other Admins or SuperAdmins
        String sql = "SELECT user_id, user_name, user_email FROM table_user WHERE user_type = 'Staff' AND user_status = 'Pending'";
        List<Map<String, Object>> staffList = con.fetchRecords(sql);

        if (staffList.isEmpty()) {
            System.out.println("✅ No staff accounts are currently Pending for approval.");
            return;
        }

        System.out.println("Staff Users Pending Approval:");
        System.out.printf("%-5s | %-20s | %s\n", "ID", "NAME", "EMAIL");
        System.out.println("----------------------------------------------------------");

        for (Map<String, Object> staff : staffList) {
            int id = ((Number) staff.get("user_id")).intValue();
            String name = staff.get("user_name").toString();
            String email = staff.get("user_email").toString();

            System.out.printf("%-5d | %-20s | %s\n", id, name, email);
        }
        System.out.println("----------------------------------------------------------");

        System.out.print("Enter User ID to APPROVE (or 0 to cancel): ");
        if (!sc.hasNextInt()) {
            System.out.println("❌ Invalid input. Returning to Admin Menu.");
            sc.nextLine();
            return;
        }
        int targetId = sc.nextInt();
        sc.nextLine();

        if (targetId == 0) {
            System.out.println("Action cancelled.");
            return;
        }

        String updateSql = "UPDATE table_user SET user_status = 'Approved' WHERE user_id = ? AND user_type = 'Staff' AND user_status = 'Pending'";
        con.updateRecord(updateSql, targetId);

        String nameSql = "SELECT user_name FROM table_user WHERE user_id = ?";
        List<Map<String, Object>> nameResult = con.fetchRecords(nameSql, targetId);
        String approvedName = nameResult.isEmpty() ? "Unknown User" : nameResult.get(0).get("user_name").toString();

        System.out.println("✅ Successfully Approved Staff Account for: " + approvedName + " (ID: " + targetId + ")");
        System.out.println("     (The staff can now log in.)");

        // ********** LOGGING STAFF APPROVAL **********
        try {
            String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
            String logDescription = "Admin Approved Staff ID: " + targetId + " (" + approvedName + "). Status set to 'Approved'.";
            
            con.addRecord(logSql, this.adminId, "STAFF_APPROVAL", logDescription);
            System.out.println("⚙️ Action logged successfully to table_logs by User ID " + this.adminId + ".");
            
        } catch (Exception e) {
            System.err.println("❌ ERROR during logging to table_logs: " + e.getMessage());
        }
        // ********************************************
    }

// ----------------------------------------------------------------------
// -------------------- VIEW SYSTEM REPORT (With Logging) ---------------
// ----------------------------------------------------------------------

    private void viewSystemReport() {
        System.out.println("\n--- HARDWARE DELIVERY LOGS REPORT SUMMARY ---");

        // Query for Delivery Logs (Assuming table_delivery_logs has delivery_id and unit_count columns)
        String logQry = "SELECT COUNT(delivery_id) AS total_deliveries, SUM(unit_count) AS total_hardware_units FROM table_delivery_logs";
        List<Map<String, Object>> logResult = con.fetchRecords(logQry);
        int totalDeliveries = 0;
        int totalUnits = 0;

        if (!logResult.isEmpty() && logResult.get(0).get("total_deliveries") != null) {
            // Count of unique delivery records
            totalDeliveries = ((Number) logResult.get(0).get("total_deliveries")).intValue();
            
            // Sum of all delivered hardware units (can be null if table is empty)
            Object unitsObject = logResult.get(0).get("total_hardware_units");
            totalUnits = (unitsObject instanceof Number) ? ((Number) unitsObject).intValue() : 0;
        }

        // Query for User Count
        String userQry = "SELECT COUNT(user_id) AS total_users FROM table_user";
        List<Map<String, Object>> userResult = con.fetchRecords(userQry);
        int totalUsers = 0;
        if (!userResult.isEmpty() && userResult.get(0).get("total_users") != null) {
            totalUsers = ((Number) userResult.get(0).get("total_users")).intValue();
        }
        
        System.out.println(" Total Delivery Records (Unique): " + totalDeliveries);
        System.out.println(" Total Hardware Units Delivered: " + totalUnits);
        System.out.println(" Total Registered Users (Admin/Staff): " + totalUsers);
        
        // ********** LOGGING VIEW REPORT **********
        try {
            String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
            String logDescription = "Admin viewed System Report. Total Deliveries: " + totalDeliveries + ", Total Users: " + totalUsers + ".";
            con.addRecord(logSql, this.adminId, "VIEW_REPORT", logDescription);
        } catch (Exception e) {
             System.err.println("❌ ERROR logging view report: " + e.getMessage());
        }
        // *****************************************
    }
}