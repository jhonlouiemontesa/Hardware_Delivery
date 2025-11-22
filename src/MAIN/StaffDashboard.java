package main;

import config.dbConnect;
import java.util.Scanner;
import java.util.List;
import java.util.Map;

public class StaffDashboard {
    private final Scanner sc;
    private final dbConnect con;
    private final int userId;

    public StaffDashboard(Scanner sc, dbConnect con, int userId) {
        this.sc = sc;
        this.con = con;
        this.userId = userId;
    }

    public void start() {
        int choice;
        
        staffLoop: do {
            System.out.println("\n==================================");
            System.out.println(">>> HARDWARE DELIVERY LOGS (USER ID: " + userId + ") <<<"); // Updated title
            System.out.println("==================================");
            System.out.println("1. Add New Delivery Log Record"); // Updated menu item
            System.out.println("2. View All Delivery Logs");      // Updated menu item
            System.out.println("3. Update Existing Delivery Log"); // Updated menu item
            System.out.println("4. Delete Delivery Log");         // Updated menu item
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
                    addNewItem(); // Functionality renamed internally to focus on Logs
                    break;
                case 2:
                    viewAllItems(); // Functionality renamed internally to focus on Logs
                    break;
                case 3: 
                    updateItem(); // Functionality renamed internally to focus on Logs
                    break;
                case 4: 
                    deleteItem(); // Functionality renamed internally to focus on Logs
                    break;
                case 5: 
                    System.out.println("👋 Logging out user ID " + userId + ". Returning to Main Menu.");
                    break staffLoop; 
                default:
                    System.out.println("❌ Invalid choice. Please select 1, 2, 3, 4, or 5.");
            }
        } while (true);
    }
    
// ----------------------------------------------------------------------
// -------------------- UTILITY METHOD ----------------------------------
// ----------------------------------------------------------------------

    // Utility to safely convert DB object to integer
    private int getNumericValue(Object obj) {
        if (obj == null) {
            return 0;
        }
        if (obj instanceof Number) {
            return ((Number) obj).intValue();
        }
        try {
            String str = String.valueOf(obj).trim();
            if (str.isEmpty()) return 0;
            if (str.contains(".")) {
                 return (int) Double.parseDouble(str);
            }
            return Integer.parseInt(str);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

// ----------------------------------------------------------------------
// -------------------- ADD NEW LOG RECORD (With Logging) ---------------
// ----------------------------------------------------------------------
    
    private void addNewItem() { // Renamed internally for consistency, handles ADD LOG
        System.out.println("\n--- ADD NEW DELIVERY LOG RECORD ---");
        String hardwareModel, deliveryDetails;
        int unitCount;
        double unitCost; // Changed to unitCost

        // 1. Get Hardware Model
        do {
            System.out.print("Enter Hardware Model/Record Name: "); // Updated prompt
            hardwareModel = sc.nextLine().trim();
            if (hardwareModel.isEmpty()) {
                System.out.println("❌ Hardware Model/Record Name cannot be empty.");
            }
        } while (hardwareModel.isEmpty());

        // 2. Get Delivery Details
        System.out.print("Enter Delivery Details (Recipient, Location, etc. - Optional): "); // Updated prompt
        deliveryDetails = sc.nextLine().trim();
        
        // 3. Get Unit Count 
        while (true) {
            System.out.print("Enter Unit Count (integer): "); // Updated prompt
            if (sc.hasNextInt()) {
                unitCount = sc.nextInt();
                sc.nextLine(); 
                if (unitCount >= 0) {
                    break;
                } else {
                    System.out.println("❌ Unit Count must be zero or positive.");
                }
            } else {
                System.out.println("❌ Invalid input. Unit Count must be a whole number.");
                sc.nextLine(); 
            }
        }
        
        // 4. Get Unit Cost 
        while (true) {
            System.out.print("Enter Unit Cost (decimal): "); // Updated prompt
            if (sc.hasNextDouble()) {
                unitCost = sc.nextDouble();
                sc.nextLine(); 
                if (unitCost >= 0) {
                    break;
                } else {
                    System.out.println("❌ Unit Cost must be zero or positive.");
                }
            } else {
                System.out.println("❌ Invalid input. Unit Cost must be a number.");
                sc.nextLine(); 
            }
        }
        
        // Database Insertion (Using new table/column names)
        String sql = "INSERT INTO table_delivery_logs (hardware_model, delivery_details, unit_count, unit_cost, added_by_user) VALUES (?, ?, ?, ?, ?)";
        con.addRecord(sql, hardwareModel, deliveryDetails, unitCount, unitCost, userId);
        
        System.out.println("✅ Delivery Log for '" + hardwareModel + "' added successfully.");

        // ********** LOGGING LOG ADDITION **********
        try {
            String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
            String logDescription = "Added Delivery Log: " + hardwareModel + ", UNITS: " + unitCount + ", Cost: " + String.format("%.2f", unitCost);
            
            con.addRecord(logSql, this.userId, "LOG_ADD", logDescription); // Updated action_type
            
        } catch (Exception e) {
            System.err.println("❌ ERROR logging log addition: " + e.getMessage());
        }
        // *******************************************
    }

// ----------------------------------------------------------------------
// -------------------- VIEW ALL LOGS -----------------------------------
// ----------------------------------------------------------------------
    
    private void viewAllItems() { // Renamed internally for consistency, handles VIEW ALL LOGS
        System.out.println("\n--- ALL HARDWARE DELIVERY LOGS ---"); // Updated title
        
        // Using new table/column names
        String sql = "SELECT delivery_id, hardware_model, unit_count, unit_cost FROM table_delivery_logs ORDER BY delivery_id DESC";
        List<Map<String, Object>> logs = con.fetchRecords(sql);
        
        if (logs.isEmpty()) {
            System.out.println("⚠️ The delivery logs table is currently empty.");
        } else {
            // Updated header
            System.out.printf("%-5s | %-30s | %-10s | %s\n", "ID", "HARDWARE MODEL", "UNITS", "UNIT COST");
            System.out.println("------------------------------------------------------------------");
            
            for (Map<String, Object> log : logs) {
                // Using new column names
                int id = getNumericValue(log.get("delivery_id"));
                String model = log.get("hardware_model").toString();
                int units = getNumericValue(log.get("unit_count")); 
                
                double cost;
                try {
                    cost = Double.parseDouble(String.valueOf(log.get("unit_cost"))); 
                } catch (NumberFormatException e) {
                     cost = 0.00;
                }
                
                System.out.printf("%-5d | %-30s | %-10d | %.2f\n", id, model, units, cost);
            }
            System.out.println("------------------------------------------------------------------");
        }
    }

// ----------------------------------------------------------------------
// -------------------- UPDATE LOG (With Logging) -----------------------
// ----------------------------------------------------------------------

    private void updateItem() { // Renamed internally for consistency, handles UPDATE LOG
        System.out.println("\n--- UPDATE EXISTING DELIVERY LOG ---"); // Updated title
        
        viewAllItems(); // Show all logs first
        
        int targetId;
        while (true) {
            System.out.print("Enter Log ID to Update (or 0 to cancel): "); // Updated prompt
            if (sc.hasNextInt()) {
                targetId = sc.nextInt();
                sc.nextLine();
                if (targetId == 0) {
                    System.out.println("Action cancelled.");
                    return;
                }
                break;
            } else {
                System.out.println("❌ Invalid input. Please enter a valid ID number.");
                sc.nextLine();
            }
        }

        // Using new table/column names
        String fetchSql = "SELECT hardware_model, unit_count, unit_cost, delivery_details FROM table_delivery_logs WHERE delivery_id = ?";
        List<Map<String, Object>> result = con.fetchRecords(fetchSql, targetId);

        if (result.isEmpty()) {
            System.out.println("❌ Log ID " + targetId + " not found in delivery logs.");
            return;
        }
        
        Map<String, Object> log = result.get(0);
        // Using new column names
        String oldModel = log.get("hardware_model").toString();
        int oldUnits = getNumericValue(log.get("unit_count")); 
        
        System.out.println("\nEditing Log: " + oldModel + " (ID: " + targetId + ")");
        System.out.println("----------------------------------------");
        
        // 1. New Hardware Model
        System.out.print("Enter NEW Hardware Model (Current: " + oldModel + " / Leave empty to keep): "); // Updated prompt
        String newModel = sc.nextLine().trim();
        if (newModel.isEmpty()) newModel = oldModel;

        // 2. New Delivery Details
        String oldDetails = log.get("delivery_details") != null ? log.get("delivery_details").toString() : "";
        System.out.print("Enter NEW Delivery Details (Current: " + oldDetails + " / Leave empty to keep): "); // Updated prompt
        String newDetails = sc.nextLine().trim();
        if (newDetails.isEmpty()) newDetails = oldDetails;
        
        // 3. New Unit Count
        int newUnits = oldUnits;
        System.out.print("Enter NEW Unit Count (Current: " + oldUnits + " / Leave empty to keep): "); // Updated prompt
        String unitsInput = sc.nextLine().trim();
        if (!unitsInput.isEmpty()) {
            try {
                newUnits = Integer.parseInt(unitsInput);
                if (newUnits < 0) {
                   System.out.println("❌ Unit Count cannot be negative. Keeping old count.");
                   newUnits = oldUnits;
                }
            } catch (NumberFormatException e) {
                System.out.println("❌ Invalid unit count input. Keeping old count.");
                newUnits = oldUnits;
            }
        }
        
        // 4. New Unit Cost
        double oldCost;
        try {
            oldCost = Double.parseDouble(String.valueOf(log.get("unit_cost")));
        } catch (NumberFormatException e) {
            oldCost = 0.00; 
        }
        double newCost = oldCost;

        System.out.print("Enter NEW Unit Cost (Current: " + String.format("%.2f", oldCost) + " / Leave empty to keep): "); // Updated prompt
        String costInput = sc.nextLine().trim();
        if (!costInput.isEmpty()) {
            try {
                newCost = Double.parseDouble(costInput);
                if (newCost < 0) {
                   System.out.println("❌ Unit Cost cannot be negative. Keeping old cost.");
                   newCost = oldCost;
                }
            } catch (NumberFormatException e) {
                System.out.println("❌ Invalid cost input. Keeping old cost.");
                newCost = oldCost;
            }
        }

        // Perform Update (Using new table/column names)
        String updateSql = "UPDATE table_delivery_logs SET hardware_model = ?, delivery_details = ?, unit_count = ?, unit_cost = ? WHERE delivery_id = ?";
        con.updateRecord(updateSql, newModel, newDetails, newUnits, newCost, targetId);
        
        System.out.println("✅ Log ID " + targetId + " (" + newModel + ") successfully updated!");
        
        // ********** LOGGING LOG UPDATE **********
        try {
            String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
            String logDescription = "Updated Delivery Log ID " + targetId + ": " + newModel + " (Units changed from " + oldUnits + " to " + newUnits + ").";
            con.addRecord(logSql, this.userId, "LOG_UPDATE", logDescription); // Updated action_type
        } catch (Exception e) {
            System.err.println("❌ ERROR logging log update: " + e.getMessage());
        }
        // *****************************************
    }

// ----------------------------------------------------------------------
// -------------------- DELETE LOG (With Logging) -----------------------
// ----------------------------------------------------------------------

    private void deleteItem() { // Renamed internally for consistency, handles DELETE LOG
        System.out.println("\n--- DELETE DELIVERY LOG ---"); // Updated title
        
        viewAllItems(); // Show all logs first
        
        int targetId;
        while (true) {
            System.out.print("Enter Log ID to DELETE (or 0 to cancel): "); // Updated prompt
            if (sc.hasNextInt()) {
                targetId = sc.nextInt();
                sc.nextLine();
                if (targetId == 0) {
                    System.out.println("Action cancelled.");
                    return;
                }
                break;
            } else {
                System.out.println("❌ Invalid input. Please enter a valid ID number.");
                sc.nextLine();
            }
        }
        
        // Fetch hardware model for confirmation and logging (Using new table/column names)
        String nameSql = "SELECT hardware_model FROM table_delivery_logs WHERE delivery_id = ?";
        List<Map<String, Object>> nameResult = con.fetchRecords(nameSql, targetId);
        
        if (nameResult.isEmpty()) {
            System.out.println("❌ Log ID " + targetId + " not found.");
            return;
        }
        
        String logModelName = nameResult.get(0).get("hardware_model").toString();

        // Confirmation
        System.out.print("⚠️ Are you sure you want to DELETE log for '" + logModelName + "' (ID: " + targetId + ")? (Y/N): ");
        String confirm = sc.nextLine().trim().toUpperCase();
        
        if (!confirm.equals("Y")) {
            System.out.println("Action cancelled.");
            return;
        }
        
        // Perform Delete (Using new table/column names)
        String deleteSql = "DELETE FROM table_delivery_logs WHERE delivery_id = ?";
        con.updateRecord(deleteSql, targetId);
        
        System.out.println("✅ Delivery Log for '" + logModelName + "' (ID: " + targetId + ") successfully DELETED.");

        // ********** LOGGING LOG DELETION **********
        try {
            String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
            String logDescription = "Deleted Delivery Log ID " + targetId + ": " + logModelName;
            con.addRecord(logSql, this.userId, "LOG_DELETE", logDescription); // Updated action_type
        } catch (Exception e) {
            System.err.println("❌ ERROR logging log deletion: " + e.getMessage());
        }
        // *******************************************
    }
}