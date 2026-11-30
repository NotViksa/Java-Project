package com.tu.javaproject;

import com.tu.javaproject.model.Guest;
import com.tu.javaproject.model.Hotel;
import com.tu.javaproject.model.Room;
import com.tu.javaproject.model.RoomType;
import com.tu.javaproject.repository.GuestRepository;
import com.tu.javaproject.repository.HotelRepository;
import com.tu.javaproject.repository.ReservationRepository;
import com.tu.javaproject.repository.RoomExtraRepository;
import com.tu.javaproject.repository.RoomRepository;
import com.tu.javaproject.repository.SeasonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

@SpringBootTest
@ActiveProfiles("test")
abstract class IntegrationTestBase {

    @Autowired
    protected ReservationRepository reservationRepository;

    @Autowired
    protected RoomRepository roomRepository;

    @Autowired
    protected GuestRepository guestRepository;

    @Autowired
    protected HotelRepository hotelRepository;

    @Autowired
    protected RoomExtraRepository roomExtraRepository;

    @Autowired
    protected SeasonRepository seasonRepository;

    @BeforeEach
    void clearDatabase() {
        reservationRepository.deleteAll();
        roomRepository.deleteAll();
        guestRepository.deleteAll();
        hotelRepository.deleteAll();
        roomExtraRepository.deleteAll();
        seasonRepository.deleteAll();
    }

    protected Hotel createHotel() {
        return hotelRepository.save(Hotel.builder()
                .name("Sea Garden Hotel")
                .city("Varna")
                .address("Primorski Blvd 15")
                .description("Hotel near the sea garden.")
                .build());
    }

    protected Room createRoom(Hotel hotel, int capacity, String price) {
        return createRoom(hotel, "101", capacity, price);
    }

    protected Room createRoom(Hotel hotel, String roomNumber, int capacity, String price) {
        return roomRepository.save(Room.builder()
                .roomNumber(roomNumber)
                .type(RoomType.DOUBLE)
                .capacity(capacity)
                .pricePerNight(new BigDecimal(price))
                .hotel(hotel)
                .build());
    }

    protected Guest createGuest() {
        return guestRepository.save(Guest.builder()
                .firstName("Ivan")
                .lastName("Petrov")
                .email("ivan.petrov@example.com")
                .phoneNumber("+359888123456")
                .build());
    }
}
