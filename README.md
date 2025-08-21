# 🏨 CheckInn - Hotel Reservation System

**Java + MySQL** based hotel management application designed to simplify the process of managing reservations, guests, and rooms.  
Whether you run a **small inn, boutique hotel, or a chain**, this system provides all the tools you need to streamline operations.

---

## ✨ Features

### 🛏️ Room Reservation Management
- Add new reservations by providing guest details, room number, and contact info
- View all current reservations in a clear tabular format
- Edit reservation details like guest name, room number, and contact info
- Delete reservations no longer needed

### 🖥️ Manager Dashboard
- CRUD operations on rooms
- View total reservations, available rooms, and guest details
- Maintain full control over hotel booking operations

### 🔒 Secure Manager Authentication
- Passwords are stored using **BCrypt hashing** (not plain text)
- Login credentials are verified against the **hashed value** stored in the database
- Password input is **masked** (hidden or shown as `****` in supported terminals) to prevent shoulder surfing
- Strong security compared to naive/plain-text approaches

---

## 🛠️ Setup & Installation

### 1. Clone the Repository

### 2. Database Setup (MySQL)
- Create a database named `hotel_db` (or update the config in the code)
- Run the SQL scripts to create the required tables:
    - `reservations`
    - `rooms`
    - `managers` (stores usernames and BCrypt password hashes)

**Tip:** Ensure your JDBC URL, DB username, and password in the code match your local setup.

### 3. Add Dependencies (jBCrypt)
This project uses **jBCrypt** for password hashing.

1. Download the jBCrypt JAR from [jBCrypt Releases](https://mvnrepository.com/artifact/org.mindrot/jbcrypt)
2. Create a `lib/` folder in your project root
3. Place the downloaded JAR file into the `lib/` directory
4. Add it to your project's classpath

---

## 🚀 Running the Project

1. Open the project in **IntelliJ IDEA** / **Eclipse** / any IDE
2. Make sure your **MySQL server** is running
3. Run the `HotelReservationSystem.java` file
4. Use the **Manager Login** to access admin features

---

## 🔑 Authentication: Your Approach vs Others

### 🔴 Common (Insecure) Approach
- Store **plain text passwords** in the database
- Validate login by **direct string comparison**
- **Issues:** Vulnerable to SQL injection, data breaches, and password leaks

### 🟢 Our Secure Approach (Implemented Here)
- Use **BCrypt hashing** to store passwords (with salt and work factor)
- Validate with `BCrypt.checkpw(inputPassword, storedHash)`
- Even if the database leaks, attackers cannot easily recover original passwords
- Password entry is **masked** (hidden while typing) in supported terminals
- ✅ Provides **real-world security** for a console-based system

---

## 📚 Tech Stack

- **Java** (Core Application Logic)
- **MySQL** (Database)
- **jBCrypt** (Secure Authentication)

---

## 📁 Project Structure

```
CheckInn/
├── src/
│   ├── HotelReservationSystem.java
│   └── CreateManagerHash.java
├── lib/
│   └── jbcrypt.jar
├── README.md
```

---

## 🎯 Usage

### Manager Login
1. Run the application
2. Select "Manager Login" from the main menu
3. Enter your credentials (password will be masked)
4. Access the management dashboard to do CRUD operations on rooms

### Reservation Management
- **Add Reservation:** Enter guest details and room preferences
- **View Reservations:** Browse all current bookings in a table format
- **Edit Reservation:** Modify existing booking details
- **Cancel Reservation:** Remove unwanted bookings

### Room Management - Role Based Access [Only for Manager]
- Add new rooms to the system
- Update room details and availability
- Remove rooms from inventory
- View room occupancy status

---

## 🔧 Configuration

Update the database connection settings in your code:

```java
private static final String URL = "jdbc:mysql://localhost:3306/hotel_db";
private static final String USERNAME = "your_db_username";
private static final String PASSWORD = "your_db_password";
```

---

## 📊 Database Schema

| Reservations Table | Rooms Table | Managers Table |
|--------------------|-------------|----------------|
| ![Reservations](imgs/reservationsTable.png) | ![Rooms](imgs/roomsTable.png) | ![Managers](imgs/managersTable.png) |

---

## 🐛 Troubleshooting

### Common Issues

**Database Connection Failed**
- Verify MySQL server is running
- Check database credentials in code
- Ensure `hotel_db` database exists

**jBCrypt ClassNotFoundException**
- Confirm jBCrypt JAR is in the `lib/` folder
- Verify classpath includes the JAR file
- Check JAR file is not corrupted

**Password Not Working**
- Passwords are case-sensitive
- Ensure BCrypt hashing was used during manager account creation
- Check database for proper hash storage

---

## 📜 License

This project is licensed under the **MIT License** – feel free to use and modify.

---

*Built with ❤️ for hospitality management*