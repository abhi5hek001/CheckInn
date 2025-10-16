package com.example.hotel.controller;

import com.example.hotel.entity.*;
import com.example.hotel.service.HotelService;
import com.example.hotel.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class HotelController {

    @Autowired
    private HotelService hotelService;

    @Autowired
    private JwtUtil jwtUtil;

    // Room Endpoints (Protected: POST, PUT, DELETE)
    @PostMapping("/rooms")
    public ResponseEntity<?> addRoom(@RequestBody Room room, HttpServletRequest request) {
        // Authentication is handled by JwtAuthenticationFilter
        String username = (String) request.getAttribute("username");
        System.out.println("Room added by manager: " + username);
        return ResponseEntity.ok(hotelService.addRoom(room));
    }

    @GetMapping("/rooms/{roomNumber}")
    public ResponseEntity<Room> getRoom(@PathVariable Integer roomNumber) {
        Optional<Room> room = hotelService.getRoom(roomNumber);
        return room.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/rooms")
    public ResponseEntity<List<Room>> getAllRooms() {
        return ResponseEntity.ok(hotelService.getAllRooms());
    }

    @GetMapping("/rooms/available")
    public ResponseEntity<List<Room>> getAvailableRooms(
            @RequestParam LocalDate checkIn,
            @RequestParam LocalDate checkOut) {
        return ResponseEntity.ok(hotelService.getAvailableRooms(checkIn, checkOut));
    }

    @PutMapping("/rooms/{roomNumber}")
    public ResponseEntity<?> updateRoom(
            @PathVariable Integer roomNumber,
            @RequestBody Room room,
            HttpServletRequest request) {
        // Authentication is handled by JwtAuthenticationFilter
        String username = (String) request.getAttribute("username");
        System.out.println("Room updated by manager: " + username);
        room.setRoomNumber(roomNumber);
        return ResponseEntity.ok(hotelService.updateRoom(room));
    }

    @DeleteMapping("/rooms/{roomNumber}")
    public ResponseEntity<?> deleteRoom(@PathVariable Integer roomNumber, HttpServletRequest request) {
        // Authentication is handled by JwtAuthenticationFilter
        String username = (String) request.getAttribute("username");
        System.out.println("Room deleted by manager: " + username);
        hotelService.deleteRoom(roomNumber);
        return ResponseEntity.ok().body(Map.of("message", "Room deleted successfully"));
    }

    // Reservation Endpoints (Public)
    @PostMapping("/reservations")
    public ResponseEntity<?> createReservation(@RequestBody Reservation reservation) {
        try {
            return ResponseEntity.ok(hotelService.createReservation(reservation));
        } catch (IllegalArgumentException e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    @GetMapping("/reservations/{id}")
    public ResponseEntity<Reservation> getReservation(@PathVariable Integer id) {
        Optional<Reservation> res = hotelService.getReservation(id);
        return res.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/reservations")
    public ResponseEntity<List<Reservation>> getAllReservations() {
        return ResponseEntity.ok(hotelService.getAllReservations());
    }

    @PutMapping("/reservations/{id}")
    public ResponseEntity<Reservation> updateReservation(
            @PathVariable Integer id,
            @RequestBody Reservation reservation) {
        reservation.setReservationId(id);
        return ResponseEntity.ok(hotelService.updateReservation(reservation));
    }

    @DeleteMapping("/reservations/{id}")
    public ResponseEntity<Void> deleteReservation(@PathVariable Integer id) {
        hotelService.deleteReservation(id);
        return ResponseEntity.ok().build();
    }

    // Bill Endpoint
    @PostMapping("/reservations/{id}/bill")
    public ResponseEntity<?> generateBill(
            @PathVariable Integer id,
            @RequestParam(required = false) boolean extended,
            @RequestParam(required = false) LocalDate newCheckOut) {
        try {
            double bill = hotelService.calculateBill(id, extended, newCheckOut);
            Map<String, Object> response = new HashMap<>();
            response.put("reservationId", id);
            response.put("totalPayable", String.format("%.2f", bill));
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    // Manager Endpoints
    @PostMapping("/create/manager")
    public ResponseEntity<?> createManager(@RequestBody Manager manager, HttpServletRequest request) {
        try {
            // Authentication is handled by JwtAuthenticationFilter
            String username = (String) request.getAttribute("username");
            System.out.println("New manager created by: " + username);
            return ResponseEntity.ok(hotelService.createManager(manager));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/managers/all")
    public ResponseEntity<List<Manager>> getAllManagers() {
        return ResponseEntity.ok(hotelService.getAllManagers());
    }

    @GetMapping("/managers/id/{id}")
    public ResponseEntity<Manager> getManagerById(@PathVariable String id) {
        Optional<Manager> manager = hotelService.getManagerById(id);
        return manager.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/managers/{username}")
    public ResponseEntity<Manager> getManager(@PathVariable String username) {
        Optional<Manager> manager = hotelService.getManagerByUsername(username);
        return manager.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/managers/login")
    public ResponseEntity<?> managerLogin(@RequestBody Map<String, String> loginData) {
        String username = loginData.get("username");
        String password = loginData.get("password");

        boolean isValid = hotelService.verifyLogin(username, password);
        if (isValid) {
            Optional<Manager> manager = hotelService.getManagerByUsername(username);
            if (manager.isPresent()) {
                // Generate JWT token
                String token = jwtUtil.generateToken(username, manager.get().getId());

                Map<String, Object> response = new HashMap<>();
                response.put("token", token);
                response.put("manager", manager.get());
                response.put("message", "Login successful");

                return ResponseEntity.ok(response);
            }
        }
        return ResponseEntity.status(401).body(Map.of("error", "Invalid username or password"));
    }

    @PutMapping("/managers/{id}")
    public ResponseEntity<Manager> updateManager(@PathVariable String id, @RequestBody Manager manager) {
        manager.setId(id);
        return ResponseEntity.ok(hotelService.updateManager(manager));
    }

    @DeleteMapping("/managers/{id}")
    public ResponseEntity<Void> deleteManager(@PathVariable String id) {
        hotelService.deleteManager(id);
        return ResponseEntity.ok().build();
    }
}