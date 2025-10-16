package com.example.hotel.repository;

import com.example.hotel.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {
    @Query("SELECT r FROM Reservation r WHERE r.roomNumber = :roomNumber " +
            "AND NOT (r.checkOut <= :checkIn OR r.checkIn >= :checkOut)")
    List<Reservation> findOverlappingReservations(@Param("roomNumber") Integer roomNumber,
                                                  @Param("checkIn") LocalDate checkIn,
                                                  @Param("checkOut") LocalDate checkOut);
}