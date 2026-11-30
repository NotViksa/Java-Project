package com.tu.javaproject;

import com.tu.javaproject.dto.CreateReservationRequest;
import com.tu.javaproject.dto.RoomDto;
import com.tu.javaproject.dto.SeasonDto;
import com.tu.javaproject.exception.ConflictException;
import com.tu.javaproject.model.Guest;
import com.tu.javaproject.model.Hotel;
import com.tu.javaproject.model.Room;
import com.tu.javaproject.model.RoomExtra;
import com.tu.javaproject.model.RoomType;
import com.tu.javaproject.service.GuestService;
import com.tu.javaproject.service.HotelService;
import com.tu.javaproject.service.ReservationService;
import com.tu.javaproject.service.RoomExtraService;
import com.tu.javaproject.service.RoomService;
import com.tu.javaproject.service.SeasonService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BusinessRulesIntegrationTest extends IntegrationTestBase {

    @Autowired
    private HotelService hotelService;

    @Autowired
    private RoomService roomService;

    @Autowired
    private GuestService guestService;

    @Autowired
    private RoomExtraService roomExtraService;

    @Autowired
    private SeasonService seasonService;

    @Autowired
    private ReservationService reservationService;

    @Test
    void hotelWithRoomsCannotBeDeleted() {
        Hotel hotel = createHotel();
        createRoom(hotel, 2, "100.00");

        assertThrows(ConflictException.class, () -> hotelService.delete(hotel.getId()));
    }

    @Test
    void roomAndGuestWithReservationsCannotBeDeleted() {
        Hotel hotel = createHotel();
        Room room = createRoom(hotel, 2, "100.00");
        Guest guest = createGuest();

        reservationService.create(new CreateReservationRequest(room.getId(), guest.getId(),
                LocalDate.now().plusDays(5), LocalDate.now().plusDays(7), 2));

        assertThrows(ConflictException.class, () -> roomService.delete(room.getId()));
        assertThrows(ConflictException.class, () -> guestService.delete(guest.getId()));
    }

    @Test
    void extraUsedByRoomCannotBeDeleted() {
        Hotel hotel = createHotel();
        RoomExtra extra = roomExtraRepository.save(RoomExtra.builder().name("WiFi").build());

        roomService.create(new RoomDto(null, "101", RoomType.DOUBLE, 2,
                new BigDecimal("100.00"), hotel.getId(), Set.of(extra.getId())));

        assertThrows(ConflictException.class, () -> roomExtraService.delete(extra.getId()));
    }

    @Test
    void overlappingSeasonIsRejected() {
        seasonService.create(new SeasonDto(null, "Winter 2026",
                LocalDate.of(2026, 12, 1), LocalDate.of(2027, 2, 28),
                new BigDecimal("1.30")));

        assertThrows(ConflictException.class, () -> seasonService.create(
                new SeasonDto(null, "New Year",
                        LocalDate.of(2026, 12, 20), LocalDate.of(2027, 1, 10),
                        new BigDecimal("1.50"))));

        SeasonDto adjacent = seasonService.create(new SeasonDto(null, "Spring 2027",
                LocalDate.of(2027, 3, 1), LocalDate.of(2027, 5, 31),
                new BigDecimal("1.20")));

        assertNotNull(adjacent.id());
    }
}
