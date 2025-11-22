    package main; // Changed package from Main to main

    import config.dbConnect;
    import java.util.Scanner;
    import java.util.regex.Pattern;
    import java.util.List;
    import java.util.Map;
    // The dashboard classes are now in the same package (main)
    import main.AdminDashboard;
    import main.StaffDashboard;
    import main.SuperAdminDashboard; 
    import java.security.MessageDigest;
    import java.security.NoSuchAlgorithmException;

    public class main {

        // Basic regex for email validation
        private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,6}$", Pattern.CASE_INSENSITIVE);

        /**
         * Converts a plain text password into a SHA-256 hash.
         */
        private static String hashPassword(String password) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] hash = md.digest(password.getBytes());

                // Convert byte array into a hex string
                StringBuilder hexString = new StringBuilder();
                for (byte b : hash) {
                    String hex = Integer.toHexString(0xff & b);
                    if (hex.length() == 1) hexString.append('0');
                    hexString.append(hex);
                }
                return hexString.toString();
            } catch (NoSuchAlgorithmException e) {
                System.err.println("❌ ERROR: SHA-256 algorithm not found! " + e.getMessage());
                return null;
            }
        }

        public static void main(String[] args) {
            // Initialize DB Connection and Scanner
            dbConnect con = new dbConnect();
            int choice;
            char cont = 'Y';
            Scanner sc = new Scanner(System.in);

            mainLoop: do {
                System.out.println("\n===== HARDWARE DELIVERY LOGS SYSTEM =====");
                System.out.println("Welcome to the Hardware Delivery Logs System!");
                System.out.println("1. Login | 2. Register | 3. Exit");
                System.out.print("Enter choice: ");

                // --- Menu Choice Input Validation ---
                if (!sc.hasNextInt()) {
                    System.out.println("❌ Invalid input. Please enter a number (1, 2, or 3).");
                    sc.nextLine();
                    continue;
                }
                choice = sc.nextInt();
                sc.nextLine();

                switch (choice) {
                    case 1: // LOGIN
                        String em, pas;

                        // 1. Validate Email input for LOGIN
                        do {
                            System.out.print("Enter email: ");
                            em = sc.nextLine().trim();
                            if (em.isEmpty()) {
                                System.out.println("❌ Email cannot be empty.");
                            } else if (!EMAIL_PATTERN.matcher(em).matches()) {
                                System.out.println("❌ Invalid email format.");
                            } else {
                                break;
                            }
                        } while (true);

                        // 2. Validate Password input for LOGIN
                        do {
                            System.out.print("Enter Password: ");
                            pas = sc.nextLine().trim();
                            if (pas.isEmpty()) {
                                System.out.println("❌ Password cannot be empty.");
                            } else {
                                break;
                            }
                        } while (true);

                        // Hash the input password for comparison
                        String hashedInputPassword = hashPassword(pas);
                        if (hashedInputPassword == null) {
                            System.out.println("❌ Login failed due to system error (hashing).");
                            break;
                        }

                        // --- LOGIN LOGIC ---
                        String qry = "SELECT user_id,user_name, user_type, user_status, user_pass FROM table_user WHERE user_email = ?";
                        List<Map<String, Object>> result = con.fetchRecords(qry, em);

                        if (result.isEmpty()) {
                            System.out.println("❌ INVALID CREDENTIALS (Email not found)");
                        } else {
                            Map<String, Object> user = result.get(0);
                            String storedHashedPassword = user.get("user_pass").toString();

                            // HASHED comparison
                            if (hashedInputPassword.equals(storedHashedPassword)) {
                                // Password is correct!
                                String stat = user.get("user_status").toString();
                                String type = user.get("user_type").toString();
                                int userId = ((Number) user.get("user_id")).intValue();

                                // Check for Pending or Inactive status
                                if (stat.equals("Pending")) {
                                    System.out.println("⚠️ Account is Pending for approval. Please contact the Super Admin.");
                                } else if (stat.equals("Inactive")) {
                                    System.out.println("⚠️ Account is Inactive. Please contact the Super Admin.");
                                } else {
                                    System.out.println("✅ LOGIN SUCCESS! Welcome, " + type + "!");

                                    // ********** LOGGING LOGIN ACTION **********
                                    try {    
                                        String logSql = "INSERT INTO table_logs (user_id, action_type, description) VALUES (?, ?, ?)";
                                        String logDescription = "Successful login as " + type + " (Email: " + em + ")";
                                        con.addRecord(logSql, userId, "LOGIN_SUCCESS", logDescription);
                                    } catch (Exception e) {
                                        System.err.println("❌ Error logging login: " + e.getMessage());
                                    }
                                    // ******************************************

                                    // DELEGATION TO DASHBOARD CLASSES
                                    if (type.equals("SuperAdmin")) {
                                        new SuperAdminDashboard(sc, con, userId).start(); 
                                    } else if (type.equals("Admin")) {
                                        new AdminDashboard(sc, con, userId).start();
                                    } else if (type.equals("Staff")) {
                                        new StaffDashboard(sc, con, userId).start();
                                    } else {
                                        System.out.println("❌ Unknown user type. Contact support.");
                                    }
                                }
                            } else {
                                // Password verification failed
                                System.out.println("❌ INVALID CREDENTIALS (Incorrect password)");
                            }
                        }
                        break;

                    case 2: // REGISTRATION (Admin/Staff only)
                        System.out.println("\n--- DELIVERY LOGS USER REGISTRATION ---");

                        String name, contact, email, plainPass;
                        String userType;
                        String userStatus; 

                        // 1. Validate Name
                        do {
                            System.out.print("Enter user name: ");
                            name = sc.nextLine().trim();
                            if (name.isEmpty()) {
                                System.out.println("❌ User name cannot be empty.");
                            }
                        } while (name.isEmpty());

                        // 2. Validate Contact
                        do {
                            System.out.print("Enter user contact: ");
                            contact = sc.nextLine().trim();
                            if (contact.isEmpty()) {
                                System.out.println("❌ Contact number cannot be empty.");
                            } else if (!contact.matches("\\d+")) {
                                System.out.println("❌ Contact number must contain only digits.");
                            } else {
                                break;
                            }
                        } while (true);

                        // 3. Validate and Hash Password
                        do {
                            System.out.print("Enter Password: ");
                            plainPass = sc.nextLine().trim();

                            if (plainPass.isEmpty()) {
                                System.out.println("❌ Password cannot be empty.");
                            } else {
                                break;
                            }
                        } while (true);

                        String hashedPasswordToStore = hashPassword(plainPass);

                        if (hashedPasswordToStore == null) {
                            System.out.println("❌ Registration failed due to system error (hashing).");
                            break;
                        }

                        // 4. Validate Email (Format & Uniqueness)
                        do {
                            System.out.print("Enter user email: ");
                            email = sc.nextLine().trim();

                            if (email.isEmpty() || !EMAIL_PATTERN.matcher(email).matches()) {
                                System.out.println("❌ Invalid email format or empty.");
                                continue;
                            }

                            String checkQry = "SELECT * FROM table_user WHERE user_email = ?";
                            if (!con.fetchRecords(checkQry, email).isEmpty()) {
                                System.out.println("❌ Email already exists. Enter another email.");
                            } else {
                                break;
                            }
                        } while (true);

                        // 5. USER TYPE SELECTION
                        int typeChoice = 0;
                        do {
                            System.out.println("\nSelect User Type:");
                            System.out.println("1. Admin"); 
                            System.out.println("2. Staff");
                            System.out.print("Enter choice (1 or 2): ");

                            if (sc.hasNextInt()) {
                                typeChoice = sc.nextInt();
                                sc.nextLine(); // Consume newline

                                if (typeChoice == 1) {
                                    userType = "Admin";
                                    userStatus = "Pending"; // Admin needs to be approved
                                    break;
                                } else if (typeChoice == 2) {
                                    userType = "Staff";
                                    userStatus = "Pending"; // Staff needs to be approved
                                    break;
                                } else {
                                    System.out.println("❌ Invalid choice. Please enter 1 or 2.");
                                }
                            } else {
                                System.out.println("❌ Invalid input. Please enter a number.");
                                sc.nextLine(); // Consume invalid input
                            }
                        } while (true);

                        // Insert record into table_user
                        String regSql = "INSERT INTO table_user (user_name, user_contact, user_email, user_type, user_status, user_pass) VALUES (?, ?, ?, ?, ?, ?)";
                        con.addRecord(regSql, name, contact, email, userType, userStatus, hashedPasswordToStore);

                        System.out.println("✅ " + userType + " registration successful! (Status: " + userStatus + " - Await system admin approval)");
                        break;

                    case 3:
                        System.out.println("👋 Thank you for using the Hardware Delivery Logs System. Program ended.");
                        cont = 'N';
                        break mainLoop; 

                    default:
                        System.out.println("❌ Invalid choice.");
                }

                // --- Continue Prompt ---
                System.out.print("Do you want to continue? (Y/N): ");
                String contInput = sc.nextLine();
                cont = contInput.isEmpty() ? 'N' : contInput.toUpperCase().charAt(0);

            } while (cont == 'Y');

            // Final cleanup
            sc.close(); 
            System.out.println("👋 Program ended.");
        }
    }