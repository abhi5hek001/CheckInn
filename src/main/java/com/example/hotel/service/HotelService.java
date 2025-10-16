package com.example.hotel.service;

import com.example.hotel.entity.*;
import com.example.hotel.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
public class HotelService {

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ManagerRepository managerRepository;

    // Room Operations
    public Room addRoom(Room room) {
        return roomRepository.save(room);
    }

    public Optional<Room> getRoom(Integer roomNumber) {
        return roomRepository.findById(roomNumber);
    }

    public List<Room> getAllRooms() {
        return roomRepository.findAll();
    }

    public Room updateRoom(Room room) {
        return roomRepository.save(room);
    }

    public void deleteRoom(Integer roomNumber) {
        roomRepository.deleteById(roomNumber);
    }

    public List<Room> getAvailableRooms(LocalDate checkIn, LocalDate checkOut) {
        List<Room> allRooms = roomRepository.findAll();
        allRooms.removeIf(room ->
                !room.getIsAvailable() ||
                        !reservationRepository.findOverlappingReservations(
                                room.getRoomNumber(), checkIn, checkOut).isEmpty()
        );
        return allRooms;
    }

    // Reservation Operations
    public Reservation createReservation(Reservation reservation) {
        Integer roomNumber = reservation.getRoomNumber();
        LocalDate checkIn = reservation.getCheckIn();
        LocalDate checkOut = reservation.getCheckOut();

        Optional<Room> room = roomRepository.findById(roomNumber);
        if (room.isEmpty() || !room.get().getIsAvailable()) {
            throw new IllegalArgumentException("Room is not available");
        }

        if (!reservationRepository.findOverlappingReservations(roomNumber, checkIn, checkOut).isEmpty()) {
            throw new IllegalArgumentException("Room has conflicting reservations");
        }

        return reservationRepository.save(reservation);
    }

    public Optional<Reservation> getReservation(Integer reservationId) {
        return reservationRepository.findById(reservationId);
    }

    public List<Reservation> getAllReservations() {
        return reservationRepository.findAll();
    }

    public Reservation updateReservation(Reservation reservation) {
        return reservationRepository.save(reservation);
    }

    public void deleteReservation(Integer reservationId) {
        reservationRepository.deleteById(reservationId);
    }

    public double calculateBill(Integer reservationId, boolean extended, LocalDate newCheckOut) {
        Optional<Reservation> res = reservationRepository.findById(reservationId);
        if (res.isEmpty()) throw new IllegalArgumentException("Reservation not found");

        Reservation r = res.get();
        LocalDate checkOut = extended ? newCheckOut : r.getCheckOut();
        long nights = ChronoUnit.DAYS.between(r.getCheckIn(), checkOut);

        Optional<Room> room = roomRepository.findById(r.getRoomNumber());
        if (room.isEmpty()) throw new IllegalArgumentException("Room not found");

        double pricePerNight = room.get().getPrice();
        double subtotal = nights * pricePerNight;
        double tax = subtotal * 0.12;
        double service = subtotal * 0.05;

        return subtotal + tax + service;
    }

    // Manager Operations
    public Manager createManager(Manager manager) {
        // Generate ID if not provided
        if (manager.getId() == null || manager.getId().isEmpty()) {
            manager.setId("MGR_" + System.currentTimeMillis());
        }

        // Hash password if it's plain text (doesn't start with $2a$)
        String passwordHash = manager.getPasswordHash();
        if (passwordHash != null && !passwordHash.startsWith("$2a$")) {
            // Hash the plain password using BCrypt
            passwordHash = org.mindrot.jbcrypt.BCrypt.hashpw(passwordHash, org.mindrot.jbcrypt.BCrypt.gensalt(12));
            manager.setPasswordHash(passwordHash);
        }

        return managerRepository.save(manager);
    }

    public List<Manager> getAllManagers() {
        return managerRepository.findAll();
    }

    public Optional<Manager> getManagerByUsername(String username) {
        return managerRepository.findByUsername(username);
    }

    public Optional<Manager> getManagerById(String id) {
        return managerRepository.findById(id);
    }

    public Manager updateManager(Manager manager) {
        return managerRepository.save(manager);
    }

    public void deleteManager(String id) {
        managerRepository.deleteById(id);
    }

    public boolean verifyLogin(String username, String plainPassword) {
        Optional<Manager> manager = managerRepository.findByUsername(username);
        if (manager.isEmpty()) {
            return false;
        }
        // Compare plain password with hashed password using BCrypt
        return org.mindrot.jbcrypt.BCrypt.checkpw(plainPassword, manager.get().getPasswordHash());
    }

    public Manager saveManager(Manager manager) {
        return managerRepository.save(manager);
    }
}