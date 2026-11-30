package com.tu.javaproject;

import com.tu.javaproject.dto.CreateReservationRequest;
import com.tu.javaproject.dto.ReservationDto;
import com.tu.javaproject.dto.RoomDto;
import com.tu.javaproject.exception.ConflictException;
import com.tu.javaproject.model.Guest;
import com.tu.javaproject.model.Hotel;
import com.tu.javaproject.model.ReservationStatus;
import com.tu.javaproject.model.Room;
import com.tu.javaproject.service.ReservationService;
import com.tu.javaproject.service.RoomService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationIntegrationTest extends IntegrationTestBase {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private RoomService roomService;

    @Test
    void bookingScenario() {
        Hotel hotel = createHotel();
        Room room = createRoom(hotel, 2, "120.00");
        Guest guest = createGuest();

        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = checkIn.plusDays(2);
        CreateReservationRequest request = new CreateReservationRequest(
                room.getId(), guest.getId(), checkIn, checkOut, 2);

        ReservationDto created = reservationService.create(request);

        assertNotNull(created.id());
        assertEquals(ReservationStatus.CONFIRMED, created.status());
        assertEquals(new BigDecimal("240.00"), created.totalPrice());
        assertEquals("Ivan Petrov", created.guestName());
        assertEquals("Sea Garden Hotel", created.hotelName());

        assertThrows(ConflictException.class, () -> reservationService.create(request));
        assertEquals(1, reservationService.getAll().size());
        assertTrue(roomService.findAvailable(hotel.getId(), checkIn, checkOut, 1).isEmpty());

        reservationService.cancel(created.id());

        List<RoomDto> afterCancel = roomService.findAvailable(hotel.getId(), checkIn, checkOut, 1);
        assertEquals(1, afterCancel.size());

        ReservationDto rebooked = reservationService.create(request);
        assertEquals(ReservationStatus.CONFIRMED, rebooked.status());
        assertEquals(2, reservationService.getAll().size());
    }

    @Test
    void availableRoomsFilterByCapacity() {
        Hotel hotel = createHotel();
        createRoom(hotel, "101", 2, "120.00");
        Room suite = createRoom(hotel, "201", 4, "220.00");

        LocalDate checkIn = LocalDate.now().plusDays(3);
        LocalDate checkOut = checkIn.plusDays(2);

        List<RoomDto> available = roomService.findAvailable(hotel.getId(), checkIn, checkOut, 3);

        assertEquals(1, available.size());
        assertEquals(suite.getId(), available.get(0).id());
    }
}
