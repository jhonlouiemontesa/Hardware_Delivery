package main;

import config.dbConnect;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class SuperAdminDashboard {

    private final Scanner sc;
    private final dbConnect con;
    private final int currentUserId; 

    public SuperAdminDashboard(Scanner sc, dbConnect con, int currentUserId) {
        this.sc = sc;
        this.con = con;
        this.currentUserId = currentUserId;
    }

    public void start() {
        int choice;
        boolean isRunning = true;

        while (isRunning) {
            // Updated dashboard title for system consistency
            System.out.println("\n===== SUPER ADMIN HARDWARE LOGS DASHBOARD (ID: " + this.currentUserId + ") ====="); 
            System.out.println("1. Approve Pending Accounts (Admins/Staff/SuperAdmin)");
            System.out.println("2. Manage All Users (Delete User)");
            System.out.println("3. View Logs");
            System.out.println("4. Logout");
            System.out.print("Enter choice: ");

            if (!sc.hasNextInt()) {
                System.out.println("❌ Invalid input. Please enter a number.");
                sc.nextLine();
                continue;
            }
            choice = sc.nextInt();
            sc.nextLine(); 

            switch (choice) {
                case 1:
                    approvePendingAccounts();
                    break;
                case 2:
                    manageAllUsers();
                    break;
                case 3:
                    viewLogs();
                    break;
                case 4:
                    logLogout();
                    isRunning = false;
                    System.out.println("👋 Super Admin logged out.");
                    break;
                default:
                    System.out.println("❌ Invalid choice.");
            }
        }
    }

    // --- 1. Approve Pending Accounts ---
    private void approvePendingAccounts() {
        System.out.println("\n--- PENDING USER ACCOUNTS ---");
        
        String qry = "SELECT user_id, user_name, user_type, user_email FROM table_user WHERE user_status = 'Pending'";
        List<Map<String, Object>> pendingUsers = con.fetchRecords(qry); 
        
        if (pendingUsers.isEmpty()) {
            System.out.println("✅ No pending accounts to approve.");
            return;
        }
        
        System.out.printf("%-5s | %-20s | %-12s | %s\n", "ID", "Name", "Type", "Email");
        System.out.println("---------------------------------------------------------------");
        
        for (Map<String, Object> user : pendingUsers) {
            int id = ((Number) user.get("user_id")).intValue();
            String name = user.get("user_name").toString();
            String type = user.get("user_type").toString();
            String email = user.get("user_email").toString();
            System.out.printf("%-5d | %-20s | %-12s | %s\n", id, name, type, email);
        }

        System.out.println("\nEnter '0' to cancel.");
        System.out.print("Enter the ID of the user to APPROVE: ");
        
        if (!sc.hasNextInt()) {
            System.out.println("❌ Invalid input. Please enter a number.");
            sc.nextLine();
            return;
        }
        
        int approveId = sc.nextInt();
        sc.nextLine();

        if (approveId == 0) {
            System.out.println("Action cancelled.");
            return;
        }
        
        Map<String, Object> userToApprove = pendingUsers.stream()
                               .filter(user -> ((Number) user.get("user_id")).intValue() == approveId)
                               .findFirst()
                               .orElse(null);

        if (userToApprove == null) {
            System.out.println("❌ Invalid User ID or user is not a pending account listed.");
            return;
        }
        
        String approvedType = userToApprove.get("user_type").toString();
        
        try {
            String updateSql = "UPDATE table_user SET user_status = 'Approved' WHERE user_id = ?";
            con.updateRecord(updateSql, approveId); 

            // Logging
            String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
            String logDescription = "Approved " + approvedType + " user ID: " + approveId + ". Status set to 'Approved'.";
            con.addRecord(logSql, this.currentUserId, "USER_APPROVED", logDescription); 

            System.out.println("✅ User ID " + approveId + " (" + approvedType + ") has been successfully approved!");

        } catch (Exception e) {
            System.err.println("❌ Error approving user: " + e.getMessage());
        }
    }

    // --- 2. Manage All Users (DELETE USER) ---
    private void manageAllUsers() {
        System.out.println("\n--- ALL REGISTERED USERS ---");
        
        String qry = "SELECT user_id, user_name, user_type, user_status FROM table_user ORDER BY user_id";
        List<Map<String, Object>> allUsers = con.fetchRecords(qry);

        if (allUsers.isEmpty()) {
            System.out.println("⚠️ No users found in the system.");
            return;
        }

        System.out.printf("%-5s | %-20s | %-12s | %s\n", "ID", "Name", "Type", "Status");
        System.out.println("----------------------------------------------------------");
        
        for (Map<String, Object> user : allUsers) {
            int id = ((Number) user.get("user_id")).intValue();
            String name = user.get("user_name").toString();
            String type = user.get("user_type").toString();
            String status = user.get("user_status").toString();
            System.out.printf("%-5d | %-20s | %-12s | %s\n", id, name, type, status);
        }

        System.out.println("\nActions: 1. DELETE User (Permanent) | 0. Back to Menu");
        System.out.print("Enter action choice: ");

        if (!sc.hasNextInt()) {
            System.out.println("❌ Invalid input. Returning to menu.");
            sc.nextLine();
            return;
        }
        int actionChoice = sc.nextInt();
        sc.nextLine();

        if (actionChoice == 1) {
            System.out.print("Enter User ID to DELETE PERMANENTLY: "); 
            if (!sc.hasNextInt()) {
                System.out.println("❌ Invalid input. Returning to menu.");
                sc.nextLine();
                return;
            }
            int targetId = sc.nextInt();
            sc.nextLine();

            if (targetId == this.currentUserId) {
                 System.out.println("❌ Cannot delete your own Super Admin account.");
                 return;
            }
            
            // Get user details for logging before deletion
            String logInfo = allUsers.stream()
                .filter(user -> ((Number) user.get("user_id")).intValue() == targetId)
                .findFirst()
                .map(user -> user.get("user_name").toString() + " (" + user.get("user_type").toString() + ")")
                .orElse(null);

            if (logInfo == null) {
                System.out.println("❌ User ID " + targetId + " not found in the list.");
                return;
            }

            System.out.print("⚠️ Are you sure you want to DELETE " + logInfo + " (ID: " + targetId + ")? (Y/N): ");
            String confirm = sc.nextLine().trim().toUpperCase();

            if (confirm.equals("Y")) {
                
                try {
                    String deleteSql = "DELETE FROM table_user WHERE user_id = ?";
                    con.updateRecord(deleteSql, targetId); 
                    
                    // Logging
                    String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
                    String logDescription = "PERMANENTLY DELETED user ID: " + targetId + " - " + logInfo;
                    con.addRecord(logSql, this.currentUserId, "USER_DELETED", logDescription); 
                    
                    System.out.println("✅ User " + logInfo + " (ID " + targetId + ") successfully **DELETED**.");
                } catch (Exception e) {
                    System.err.println("❌ An unexpected error occurred during user deletion: " + e.getMessage());
                }

            } else {
                System.out.println("Deletion cancelled.");
            }

        } else {
            System.out.println("Returning to menu.");
        }
    }

    // --- 3. View Logs ---
    private void viewLogs() {
        System.out.println("\n--- SYSTEM LOGS (Last 20 Records) ---");
        
        String qry = "SELECT L.log_id, U.user_name, L.action_type, L.description, L.log_timestamp FROM table_logs L JOIN table_user U ON L.user_id = U.user_id ORDER BY L.log_id DESC LIMIT 20";
        List<Map<String, Object>> logs = con.fetchRecords(qry); 

        if (logs.isEmpty()) {
            System.out.println("⚠️ No log records found.");
            return;
        }

        System.out.printf("%-5s | %-15s | %-15s | %s\n", "ID", "User Name", "Action Type", "Description");
        System.out.println("-------------------------------------------------------------------------");
        
        for (Map<String, Object> log : logs) {
            String logId = String.valueOf(log.get("log_id"));
            String userName = String.valueOf(log.get("user_name"));
            String actionType = String.valueOf(log.get("action_type")); 
            String description = String.valueOf(log.get("description"));
            
            if (description.length() > 50) {
                description = description.substring(0, 47) + "...";
            }
            
            System.out.printf("%-5s | %-15s | %-15s | %s\n", logId, userName, actionType, description);
        }
        System.out.println("\nPress ENTER to continue...");
        sc.nextLine();
    }

    // Helper method for logging out
    private void logLogout() {
        try {
            // Logging: Consistent with your addRecord in other dashboards
            String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
            con.addRecord(logSql, this.currentUserId, "LOGOUT_SUCCESS", "Super Admin logged out."); 
        } catch (Exception e) {
            System.err.println("❌ Error logging logout: " + e.getMessage());
        }
    }
}