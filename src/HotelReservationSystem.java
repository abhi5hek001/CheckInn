import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.Scanner;
import java.sql.Statement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import org.mindrot.jbcrypt.BCrypt;

public class HotelReservationSystem {
    // ====== DB CONFIG ======
    private static final String url = "jdbc:mysql://localhost:3306/hotel";
    private static final String username = "root";
    private static final String password = "helloworld";
    private static final String MANAGER_PASSWORD = "Secure@123";

    // ====== UI COLORS ======
    private static final String RESET = "\u001B[0m";
    private static final String GREEN = "\u001B[32m";
    private static final String RED   = "\u001B[31m";
    private static final String CYAN  = "\u001B[36m";
    private static final String YELLOW= "\u001B[33m";

    public static void main(String[] args) {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver"); // optional for newer JDBC
        } catch (ClassNotFoundException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }

        try (Connection connection = DriverManager.getConnection(url, username, password);
             Scanner scanner = new Scanner(System.in)) {

            while (true) {
                System.out.println();
                System.out.println(CYAN + "=============================");
                System.out.println("     HOTEL MANAGEMENT");
                System.out.println("=============================" + RESET);
                System.out.println("1. Reserve a room");
                System.out.println("2. View Reservations");
                System.out.println("3. Get Room Number");
                System.out.println("4. Update Reservations");
                System.out.println("5. Delete Reservations");
                System.out.println("6. Search Available Rooms");
                System.out.println("7. Manager Login");
                System.out.println("8. Generate Bill");
                System.out.println("0. Exit");
                System.out.print(YELLOW + "Choose an option: " + RESET);

                int choice = readInt(scanner);

                switch (choice) {
                    case 1 -> reserveRoom(connection, scanner);
                    case 2 -> viewReservations(connection);
                    case 3 -> getRoomNumber(connection, scanner);
                    case 4 -> updateReservation(connection, scanner);
                    case 5 -> deleteReservation(connection, scanner);
                    case 6 -> searchAvailableRooms(connection, scanner);
                    case 7 -> manageRoomsMenu(connection, scanner);
                    case 8 -> generateBill(connection, scanner);
                    case 0 -> { exit(); return; }
                    default -> System.out.println(RED + "❌ Invalid choice. Try again." + RESET);
                }
            }

        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public class ManagerAuth {

        public static boolean managerLogin(Connection connection, Scanner scanner) {
            try {

                String username;
                if (System.console() != null) {
                    char[] userArray = System.console().readPassword("Enter manager username: ");
                    username = new String(userArray);
                } else {
                    System.out.print("Enter manager username (⚠️ visible in IDE): ");
                    username = scanner.nextLine();
                }

                String password;
                if (System.console() != null) {
                    char[] pwdArray = System.console().readPassword("Enter manager password: ");
                    password = new String(pwdArray);
                } else {
                    // Fallback if running inside IDE (Console may be null in IntelliJ/Eclipse)
                    System.out.print("Enter manager password (⚠️ visible in IDE): ");
                    password = scanner.nextLine();
                }

                String sql = "SELECT password_hash FROM managers WHERE username = ?";
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setString(1, username);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            String hash = rs.getString("password_hash");
                            if (BCrypt.checkpw(password, hash)) {
                                System.out.println("\u001B[32m✅ Manager login successful!\u001B[0m");
                                return true;
                            }
                        }
                    }
                }

                System.out.println("\u001B[31m❌ Incorrect username or password.\u001B[0m");
            } catch (SQLException e) {
                System.out.println("\u001B[31mSQL Error: " + e.getMessage() + "\u001B[0m");
            }
            return false;
        }
    }

    // ========================= CORE FEATURES =========================

    private static void reserveRoom(Connection connection, Scanner scanner) {
        try {
            System.out.print("Enter guest name: ");
            String guestName = readLine(scanner);

            System.out.print("Enter contact number: ");
            String contactNumber = readToken(scanner);

            System.out.print("Enter room number: ");
            int roomNumber = readInt(scanner);

            if (!roomExists(connection, roomNumber)) {
                System.out.println(RED + "❌ Room not found." + RESET);
                return;
            }

            if (!isRoomInService(connection, roomNumber)) {
                System.out.println(RED + "❌ Room is currently out of service by admin." + RESET);
                return;
            }

            System.out.print("Enter check-in date (YYYY-MM-DD): ");
            LocalDate checkIn = readDate(scanner);
            System.out.print("Enter check-out date (YYYY-MM-DD): ");
            LocalDate checkOut = readDate(scanner);

            long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
            if (nights <= 0) {
                System.out.println(RED + "❌ Check-out must be after check-in." + RESET);
                return;
            }

            if (!isRoomAvailableForDates(connection, roomNumber, checkIn, checkOut)) {
                System.out.println(RED + "❌ Room is not available for the selected dates." + RESET);
                return;
            }

            double pricePerNight = getRoomPrice(connection, roomNumber);
            double totalPrice = pricePerNight * nights;

            String sql = """
                INSERT INTO reservations (guest_name, room_number, contact_number, check_in, check_out, total_price)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, guestName);
                ps.setInt(2, roomNumber);
                ps.setString(3, contactNumber);
                ps.setString(4, checkIn.toString());
                ps.setString(5, checkOut.toString());
                ps.setDouble(6, totalPrice);

                int rows = ps.executeUpdate();
                if (rows > 0) {
                    System.out.println(GREEN + "✅ Reservation successful!" + RESET);
                    System.out.println(GREEN + "💵 Estimated Total (before tax): ₹" + totalPrice + RESET);
                } else {
                    System.out.println(RED + "❌ Reservation failed." + RESET);
                }
            }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
    }

    private static void viewReservations(Connection connection) {
        String sql = """
            SELECT reservation_id, guest_name, room_number, contact_number,
                   reservation_date, check_in, check_out, total_price
            FROM reservations ORDER BY reservation_id
            """;
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {

            System.out.println(CYAN + "Current Reservations:" + RESET);
            System.out.println("+----+-----------------+------+------------------+---------------------+------------+------------+-----------+");
            System.out.println("| ID | Guest           | Rm # | Contact          | Reserved At         | Check-In   | Check-Out  | Subtotal  |");
            System.out.println("+----+-----------------+------+------------------+---------------------+------------+------------+-----------+");
            while (rs.next()) {
                int id = rs.getInt("reservation_id");
                String guest = rs.getString("guest_name");
                int roomId = rs.getInt("room_number");
                String contact = rs.getString("contact_number");
                String reservedAt = rs.getString("reservation_date");
                LocalDate checkIn = rs.getDate("check_in").toLocalDate();
                LocalDate checkOut = rs.getDate("check_out").toLocalDate();
                double subtotal = rs.getDouble("total_price");

                LocalDate today = LocalDate.now();

                String color;
                if ((checkIn.isBefore(today) || checkIn.isEqual(today)) &&
                        (checkOut.isAfter(today) || checkOut.isEqual(today))) {
                    color = RED; // room occupied
                } else {
                    color = GREEN; // room vacant
                }

                System.out.printf(color + "| %-2d | %-15s | %-4d | %-16s | %-19s | %-10s | %-10s | %-9.2f |" + RESET + "%n",
                        id, guest, roomId, contact, reservedAt, checkIn, checkOut, subtotal);
            }

            System.out.println("+----+-----------------+------+------------------+---------------------+------------+------------+-----------+");
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
    }

    private static void getRoomNumber(Connection connection, Scanner scanner) {
        try {
            System.out.print("Enter reservation ID: ");
            int reservationId = readInt(scanner);

            System.out.print("Enter guest name: ");
            String guestName = readToken(scanner);

            String sql = "SELECT room_number FROM reservations WHERE reservation_id = ? AND LOWER(guest_name) = LOWER(?)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setInt(1, reservationId);
                ps.setString(2, guestName);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int roomNumber = rs.getInt("room_number");
                        System.out.println(GREEN + "Room number: " + roomNumber + RESET);
                    } else {
                        System.out.println(RED + "Reservation not found for the given ID and guest name." + RESET);
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
    }

    private static void updateReservation(Connection connection, Scanner scanner) {
        try {
            System.out.print("Enter reservation ID to update: ");
            int reservationId = readInt(scanner);

            if (!reservationExists(connection, reservationId)) {
                System.out.println(RED + "Reservation not found for the given ID." + RESET);
                return;
            }

            // Fetch existing details
            int oldRoom;
            LocalDate oldIn, oldOut;
            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT room_number, check_in, check_out FROM reservations WHERE reservation_id = ?")) {
                ps.setInt(1, reservationId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    oldRoom = rs.getInt("room_number");
                    oldIn = rs.getDate("check_in").toLocalDate();
                    oldOut = rs.getDate("check_out").toLocalDate();
                }
            }

            System.out.print("Enter new guest name: ");
            String newGuestName = readLine(scanner);

            System.out.print("Enter new room number: ");
            int newRoomNumber = readInt(scanner);
            if (!roomExists(connection, newRoomNumber)) {
                System.out.println(RED + "❌ Room not found." + RESET);
                return;
            }
            if (!isRoomInService(connection, newRoomNumber)) {
                System.out.println(RED + "❌ Room is out of service." + RESET);
                return;
            }

            System.out.print("Enter new contact number: ");
            String newContactNumber = readToken(scanner);

            System.out.print("Enter new check-in date (YYYY-MM-DD): ");
            LocalDate checkIn = readDate(scanner);
            System.out.print("Enter new check-out date (YYYY-MM-DD): ");
            LocalDate checkOut = readDate(scanner);

            long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
            if (nights <= 0) {
                System.out.println(RED + "❌ Check-out must be after check-in." + RESET);
                return;
            }

            // If room or dates change, ensure availability
            boolean roomChanged = (newRoomNumber != oldRoom) || !checkIn.equals(oldIn) || !checkOut.equals(oldOut);
            if (roomChanged && !isRoomAvailableForDatesExcludingReservation(connection, newRoomNumber, checkIn, checkOut, reservationId)) {
                System.out.println(RED + "❌ Room not available for the new dates." + RESET);
                return;
            }

            double pricePerNight = getRoomPrice(connection, newRoomNumber);
            double totalPrice = pricePerNight * nights;

            String sql = """
                UPDATE reservations
                SET guest_name = ?, room_number = ?, contact_number = ?, check_in = ?, check_out = ?, total_price = ?
                WHERE reservation_id = ?
                """;
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, newGuestName);
                ps.setInt(2, newRoomNumber);
                ps.setString(3, newContactNumber);
                ps.setString(4, checkIn.toString());
                ps.setString(5, checkOut.toString());
                ps.setDouble(6, totalPrice);
                ps.setInt(7, reservationId);
                int rows = ps.executeUpdate();
                if (rows > 0) {
                    System.out.println(GREEN + "✅ Reservation updated. New subtotal: ₹" + totalPrice + RESET);
                } else {
                    System.out.println(RED + "❌ Reservation update failed." + RESET);
                }
            }

        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
    }

    private static void deleteReservation(Connection connection, Scanner scanner) {
        try {
            System.out.print("Enter reservation ID to delete: ");
            int reservationId = readInt(scanner);

            if (!reservationExists(connection, reservationId)) {
                System.out.println(RED + "Reservation not found for the given ID." + RESET);
                return;
            }

            try (PreparedStatement ps = connection.prepareStatement("DELETE FROM reservations WHERE reservation_id = ?")) {
                ps.setInt(1, reservationId);
                int rows = ps.executeUpdate();
                if (rows > 0) {
                    System.out.println(GREEN + "✅ Reservation deleted successfully!" + RESET);
                } else {
                    System.out.println(RED + "❌ Reservation deletion failed." + RESET);
                }
            }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
    }

    // ======================= NEW FEATURE (6) =========================

    private static void searchAvailableRooms(Connection connection, Scanner scanner) {
        System.out.print("Enter desired check-in (YYYY-MM-DD): ");
        LocalDate checkIn = readDate(scanner);
        System.out.print("Enter desired check-out (YYYY-MM-DD): ");
        LocalDate checkOut = readDate(scanner);

        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights <= 0) {
            System.out.println(RED + "❌ Check-out must be after check-in." + RESET);
            return;
        }

        // Rooms that are in service and have no overlapping reservations in the range
        String sql = """
            SELECT r.room_number, r.room_type, r.price
            FROM rooms r
            WHERE r.is_available = TRUE
              AND r.room_number NOT IN (
                  SELECT room_number
                  FROM reservations
                  WHERE NOT (check_out <= ? OR check_in >= ?)
              )
            ORDER BY r.room_number
            """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, checkIn.toString()); // careful: overlap logic uses <= and >= swapped with params; see below fix
            ps.setString(2, checkOut.toString());
            // NOTE: For correct overlap: NOT (existing.check_out <= new.check_in OR existing.check_in >= new.check_out)
            // So params should be new.checkIn and new.checkOut respectively, but order matters:
            // We used check_out <= ?   -> ? should be checkIn
            // and  check_in >= ?       -> ? should be checkOut
            // We set above accordingly.

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println(CYAN + "Available Rooms:" + RESET);
                System.out.println("+----------+--------+-----------+-----------+");
                System.out.println("| Room No. | Type   | Price/Nt  | For " + nights + " nights |");
                System.out.println("+----------+--------+-----------+-----------+");
                boolean any = false;
                while (rs.next()) {
                    any = true;
                    int roomNo = rs.getInt("room_number");
                    String type = rs.getString("room_type");
                    double price = rs.getDouble("price");
                    System.out.printf("| %-8d | %-6s | %-9.2f | %-9.2f |\n", roomNo, type, price, price * nights);
                }
                System.out.println("+----------+--------+-----------+-----------+");
                if (!any) {
                    System.out.println(YELLOW + "No rooms available for the selected dates." + RESET);
                }
            }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
    }

    // ======================= NEW FEATURE (7) =========================

    private static void manageRoomsMenu(Connection connection, Scanner scanner) {

        if (!ManagerAuth.managerLogin(connection, scanner)) {
            System.out.println(RED + "Access Denied." + RESET);
            return;
        }

        while (true) {
            System.out.println();
            System.out.println(CYAN + "--- Manage Rooms (Admin) ---" + RESET);
            System.out.println("1. Add Room");
            System.out.println("2. Update Room");
            System.out.println("3. Delete Room");
            System.out.println("4. List Rooms");
            System.out.println("0. Back");
            System.out.print(YELLOW + "Choose: " + RESET);
            int ch = readInt(scanner);

            switch (ch) {
                case 1 -> addRoom(connection, scanner);
                case 2 -> updateRoom(connection, scanner);
                case 3 -> deleteRoom(connection, scanner);
                case 4 -> listRooms(connection);
                case 0 -> { return; }
                default -> System.out.println(RED + "❌ Invalid option. Try again." + RESET);
            }
        }
    }

    private static void addRoom(Connection connection, Scanner scanner) {
        try {
            System.out.print("Room number: ");
            int roomNo = readInt(scanner);
            if (roomExists(connection, roomNo)) {
                System.out.println(RED + "Room already exists." + RESET);
                return;
            }
            System.out.print("Room type (Single/Double/Suite): ");
            String type = readToken(scanner);
            System.out.print("Price per night: ");
            double price = readDouble(scanner);
            System.out.print("Is in service? (true/false): ");
            boolean inService = readBoolean(scanner);

            String sql = "INSERT INTO rooms (room_number, room_type, price, is_available) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setInt(1, roomNo);
                ps.setString(2, type);
                ps.setDouble(3, price);
                ps.setBoolean(4, inService);
                int rows = ps.executeUpdate();
                System.out.println(rows > 0 ? GREEN + "Room added." + RESET : RED + "Failed to add room." + RESET);
            }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
    }

    private static void updateRoom(Connection connection, Scanner scanner) {
        try {
            System.out.print("Room number to update: ");
            int roomNo = readInt(scanner);
            if (!roomExists(connection, roomNo)) {
                System.out.println(RED + "Room not found." + RESET);
                return;
            }
            System.out.print("New type (Single/Double/Suite): ");
            String type = readToken(scanner);
            System.out.print("New price per night: ");
            double price = readDouble(scanner);
            System.out.print("Is in service? (true/false): ");
            boolean inService = readBoolean(scanner);

            String sql = "UPDATE rooms SET room_type = ?, price = ?, is_available = ? WHERE room_number = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, type);
                ps.setDouble(2, price);
                ps.setBoolean(3, inService);
                ps.setInt(4, roomNo);
                int rows = ps.executeUpdate();
                System.out.println(rows > 0 ? GREEN + "Room updated." + RESET : RED + "Update failed." + RESET);
            }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
    }

    private static void deleteRoom(Connection connection, Scanner scanner) {
        try {
            System.out.print("Room number to delete: ");
            int roomNo = readInt(scanner);
            if (!roomExists(connection, roomNo)) {
                System.out.println(RED + "Room not found." + RESET);
                return;
            }

            // Optional: prevent delete if future reservations exist for this room
            String checkFuture = """
                SELECT 1 FROM reservations
                WHERE room_number = ? AND check_in >= CURDATE()
                LIMIT 1
                """;
            try (PreparedStatement chk = connection.prepareStatement(checkFuture)) {
                chk.setInt(1, roomNo);
                try (ResultSet rs = chk.executeQuery()) {
                    if (rs.next()) {
                        System.out.println(RED + "Cannot delete: future reservations exist for this room." + RESET);
                        return;
                    }
                }
            }

            try (PreparedStatement ps = connection.prepareStatement("DELETE FROM rooms WHERE room_number = ?")) {
                ps.setInt(1, roomNo);
                int rows = ps.executeUpdate();
                System.out.println(rows > 0 ? GREEN + "Room deleted." + RESET : RED + "Delete failed." + RESET);
            }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
    }

    private static void listRooms(Connection connection) {
        String sql = "SELECT room_number, room_type, price, is_available FROM rooms ORDER BY room_number";
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            System.out.println(CYAN + "Rooms:" + RESET);
            System.out.println("+----------+--------+-----------+-------------+");
            System.out.println("| Room No. | Type   | Price/Nt  | In Service  |");
            System.out.println("+----------+--------+-----------+-------------+");
            while (rs.next()) {
                System.out.printf("| %-8d | %-6s | %-9.2f | %-11s |\n",
                        rs.getInt("room_number"),
                        rs.getString("room_type"),
                        rs.getDouble("price"),
                        rs.getBoolean("is_available") ? "YES" : "NO");
            }
            System.out.println("+----------+--------+-----------+-------------+");
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
    }

    // ======================= NEW FEATURE (8) =========================

    private static void generateBill(Connection connection, Scanner scanner) {
        try {
            System.out.print("Enter reservation ID: ");
            int reservationId = readInt(scanner);

            String sql = """
            SELECT r.reservation_id, r.guest_name, r.room_number, r.check_in, r.check_out, r.total_price,
                   rm.price AS price_per_night
            FROM reservations r
            JOIN rooms rm ON rm.room_number = r.room_number
            WHERE r.reservation_id = ?
            """;
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setInt(1, reservationId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println(RED + "Reservation not found." + RESET);
                        return;
                    }
                    String guest = rs.getString("guest_name");
                    int room = rs.getInt("room_number");
                    LocalDate in = rs.getDate("check_in").toLocalDate();
                    LocalDate out = rs.getDate("check_out").toLocalDate();
                    double pricePerNight = rs.getDouble("price_per_night");

                    System.out.println(YELLOW + "Current Checkout Date: " + out + RESET);
                    System.out.print("Did the guest extend their stay? (y/n): ");
                    boolean extended = readBoolean(scanner);

                    if (extended) {
                        System.out.print("Enter new checkout date (YYYY-MM-DD): ");
                        LocalDate newOut = readDate(scanner);

                        if (!newOut.isAfter(out)) {
                            System.out.println(RED + "❌ New checkout must be after previous checkout." + RESET);
                            return;
                        }

                        long newNights = ChronoUnit.DAYS.between(in, newOut);
                        double newSubtotal = newNights * pricePerNight;
                        double newTax = newSubtotal * 0.12;
                        double newService = newSubtotal * 0.05;
                        double newGrand = newSubtotal + newTax + newService;

                        // Update DB with new checkout and price
                        String updateSql = """
                        UPDATE reservations
                        SET check_out = ?, total_price = ?
                        WHERE reservation_id = ?
                        """;
                        try (PreparedStatement ups = connection.prepareStatement(updateSql)) {
                            ups.setString(1, newOut.toString());
                            ups.setDouble(2, newSubtotal);
                            ups.setInt(3, reservationId);
                            ups.executeUpdate();
                        }

                        System.out.println(CYAN + "---------- UPDATED BILL ----------" + RESET);
                        System.out.println("Reservation ID : " + reservationId);
                        System.out.println("Guest          : " + guest);
                        System.out.println("Room Number    : " + room);
                        System.out.println("Stay           : " + in + " to " + newOut + " (" + newNights + " nights)");
                        System.out.printf("Subtotal       : ₹%.2f\n", newSubtotal);
                        System.out.printf("Tax (12%%)      : ₹%.2f\n", newTax);
                        System.out.printf("Service (5%%)   : ₹%.2f\n", newService);
                        System.out.println("----------------------------");
                        System.out.printf(GREEN + "Total Payable  : ₹%.2f\n" + RESET, newGrand);
                        System.out.println(CYAN + "----------------------------" + RESET);

                    } else {
                        // Bill with existing checkout
                        long nights = ChronoUnit.DAYS.between(in, out);
                        double subtotal = rs.getDouble("total_price");
                        double tax = subtotal * 0.12;
                        double service = subtotal * 0.05;
                        double grand = subtotal + tax + service;

                        System.out.println(CYAN + "---------- BILL ----------" + RESET);
                        System.out.println("Reservation ID : " + reservationId);
                        System.out.println("Guest          : " + guest);
                        System.out.println("Room Number    : " + room);
                        System.out.println("Stay           : " + in + " to " + out + " (" + nights + " nights)");
                        System.out.printf("Subtotal       : ₹%.2f\n", subtotal);
                        System.out.printf("Tax (12%%)      : ₹%.2f\n", tax);
                        System.out.printf("Service (5%%)   : ₹%.2f\n", service);
                        System.out.println("----------------------------");
                        System.out.printf(GREEN + "Total Payable  : ₹%.2f\n" + RESET, grand);
                        System.out.println(CYAN + "----------------------------" + RESET);
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
    }


    // ========================= HELPERS ==============================

    private static boolean reservationExists(Connection connection, int reservationId) {
        String sql = "SELECT 1 FROM reservations WHERE reservation_id = ? LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
            return false;
        }
    }

    private static boolean roomExists(Connection connection, int roomNumber) {
        String sql = "SELECT 1 FROM rooms WHERE room_number = ? LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, roomNumber);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
            return false;
        }
    }

    private static boolean isRoomInService(Connection connection, int roomNumber) {
        String sql = "SELECT is_available FROM rooms WHERE room_number = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, roomNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBoolean("is_available");
            }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
        return false;
    }

    private static double getRoomPrice(Connection connection, int roomNumber) {
        String sql = "SELECT price FROM rooms WHERE room_number = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, roomNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble("price");
            }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
        }
        return 0.0;
    }

    private static boolean isRoomAvailableForDates(Connection connection, int roomNumber, LocalDate checkIn, LocalDate checkOut) {
        // Overlap if: NOT (existing.check_out <= new.check_in OR existing.check_in >= new.check_out)
        String sql = """
            SELECT 1 FROM reservations
            WHERE room_number = ?
              AND NOT (check_out <= ? OR check_in >= ?)
            LIMIT 1
            """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, roomNumber);
            ps.setString(2, checkIn.toString());
            ps.setString(3, checkOut.toString());
            try (ResultSet rs = ps.executeQuery()) { return !rs.next(); }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
            return false;
        }
    }

    private static boolean isRoomAvailableForDatesExcludingReservation(Connection connection, int roomNumber, LocalDate checkIn, LocalDate checkOut, int reservationId) {
        String sql = """
            SELECT 1 FROM reservations
            WHERE room_number = ?
              AND reservation_id <> ?
              AND NOT (check_out <= ? OR check_in >= ?)
            LIMIT 1
            """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, roomNumber);
            ps.setInt(2, reservationId);
            ps.setString(3, checkIn.toString());
            ps.setString(4, checkOut.toString());
            try (ResultSet rs = ps.executeQuery()) { return !rs.next(); }
        } catch (SQLException e) {
            System.out.println(RED + e.getMessage() + RESET);
            return false;
        }
    }

    private static String safeStr(String s) {
        return s == null ? "-" : s;
    }

    // robust input helpers
    private static int readInt(Scanner sc) {
        while (true) {
            String t = sc.nextLine().trim();
            try { return Integer.parseInt(t); }
            catch (NumberFormatException e) { System.out.print(RED + "Enter a valid integer: " + RESET); }
        }
    }

    private static double readDouble(Scanner sc) {
        while (true) {
            String t = sc.nextLine().trim();
            try { return Double.parseDouble(t); }
            catch (NumberFormatException e) { System.out.print(RED + "Enter a valid number: " + RESET); }
        }
    }

    private static boolean readBoolean(Scanner sc) {
        while (true) {
            String t = sc.nextLine().trim().toLowerCase();
            if (t.equals("true") || t.equals("t") || t.equals("yes") || t.equals("y")) return true;
            if (t.equals("false") || t.equals("f") || t.equals("no") || t.equals("n")) return false;
            System.out.print(RED + "Enter true/false or y/n: " + RESET);
        }
    }

    private static String readLine(Scanner sc) {
        String s = sc.nextLine();
        if (s.isEmpty()) return readLine(sc);
        return s;
    }

    private static String readToken(Scanner sc) {
        String s = sc.nextLine().trim();
        if (s.isEmpty()) return readToken(sc);
        return s;
    }

    private static LocalDate readDate(Scanner sc) {
        while (true) {
            String t = sc.nextLine().trim();
            try { return LocalDate.parse(t); }
            catch (DateTimeParseException e) { System.out.print(RED + "Enter date as YYYY-MM-DD: " + RESET); }
        }
    }

    public static void exit() throws InterruptedException {
        System.out.print(YELLOW + "Exiting System" + RESET);
        int i = 5;
        while (i != 0) {
            System.out.print(".");
            Thread.sleep(500);
            i--;
        }
        System.out.println();
        System.out.println(GREEN + "Thank you for using Hotel Reservation System! 👋" + RESET);
    }
}
