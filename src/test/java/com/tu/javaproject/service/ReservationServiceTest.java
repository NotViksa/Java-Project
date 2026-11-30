package com.tu.javaproject.service;

import com.tu.javaproject.dto.CreateReservationRequest;
import com.tu.javaproject.dto.ReservationDto;
import com.tu.javaproject.exception.BadRequestException;
import com.tu.javaproject.exception.ConflictException;
import com.tu.javaproject.exception.NotFoundException;
import com.tu.javaproject.mapper.ReservationMapper;
import com.tu.javaproject.model.Guest;
import com.tu.javaproject.model.Reservation;
import com.tu.javaproject.model.ReservationStatus;
import com.tu.javaproject.model.Room;
import com.tu.javaproject.repository.GuestRepository;
import com.tu.javaproject.repository.ReservationRepository;
import com.tu.javaproject.repository.RoomRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private GuestRepository guestRepository;

    @Mock
    private PricingService pricingService;

    @Mock
    private ReservationMapper reservationMapper;

    @InjectMocks
    private ReservationService reservationService;

    private final LocalDate checkIn = LocalDate.now().plusDays(5);
    private final LocalDate checkOut = checkIn.plusDays(2);

    @Test
    void createSavesReservationWithTotalPrice() {
        CreateReservationRequest request = request(1L, 2L, checkIn, checkOut, 2);
        Room room = room(2);
        Guest guest = guest();
        Reservation reservation = Reservation.builder().id(10L).build();
        ReservationDto dto = dto(checkIn, checkOut, new BigDecimal("240.00"));

        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(guestRepository.findById(2L)).thenReturn(Optional.of(guest));
        when(reservationRepository.countOverlapping(1L, checkIn, checkOut, ReservationStatus.CANCELLED))
                .thenReturn(0L);
        when(reservationMapper.toEntity(request, room, guest)).thenReturn(reservation);
        when(pricingService.calculateTotal(room, checkIn, checkOut)).thenReturn(new BigDecimal("240.00"));
        when(reservationRepository.save(reservation)).thenReturn(reservation);
        when(reservationMapper.toDto(reservation)).thenReturn(dto);

        ReservationDto result = reservationService.create(request);

        assertSame(dto, result);
        assertEquals(new BigDecimal("240.00"), reservation.getTotalPrice());
        verify(reservationRepository).save(reservation);
    }

    @Test
    void createRejectsUnknownRoom() {
        CreateReservationRequest request = request(1L, 2L, checkIn, checkOut, 2);
        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> reservationService.create(request));
    }

    @Test
    void createRejectsUnknownGuest() {
        CreateReservationRequest request = request(1L, 2L, checkIn, checkOut, 2);
        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room(2)));
        when(guestRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> reservationService.create(request));
    }

    @Test
    void createRejectsCheckOutNotAfterCheckIn() {
        CreateReservationRequest request = request(1L, 2L, checkIn, checkIn, 2);
        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room(2)));
        when(guestRepository.findById(2L)).thenReturn(Optional.of(guest()));

        assertThrows(BadRequestException.class, () -> reservationService.create(request));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void createRejectsPastCheckIn() {
        CreateReservationRequest request = request(1L, 2L, LocalDate.now().minusDays(1), checkOut, 2);
        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room(2)));
        when(guestRepository.findById(2L)).thenReturn(Optional.of(guest()));

        assertThrows(BadRequestException.class, () -> reservationService.create(request));
    }

    @Test
    void createRejectsGuestCountAboveCapacity() {
        CreateReservationRequest request = request(1L, 2L, checkIn, checkOut, 3);
        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room(2)));
        when(guestRepository.findById(2L)).thenReturn(Optional.of(guest()));

        assertThrows(BadRequestException.class, () -> reservationService.create(request));
    }

    @Test
    void createRejectsOverlappingReservation() {
        CreateReservationRequest request = request(1L, 2L, checkIn, checkOut, 2);
        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room(2)));
        when(guestRepository.findById(2L)).thenReturn(Optional.of(guest()));
        when(reservationRepository.countOverlapping(1L, checkIn, checkOut, ReservationStatus.CANCELLED))
                .thenReturn(1L);

        assertThrows(ConflictException.class, () -> reservationService.create(request));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void cancelChangesStatusBeforeCheckIn() {
        Reservation reservation = reservation(ReservationStatus.CONFIRMED, LocalDate.now().plusDays(1));
        ReservationDto dto = dto(checkIn, checkOut, new BigDecimal("240.00"));
        when(reservationRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(reservation));
        when(reservationMapper.toDto(reservation)).thenReturn(dto);

        assertSame(dto, reservationService.cancel(5L));
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
    }

    @Test
    void cancelRejectsOnCheckInDay() {
        Reservation reservation = reservation(ReservationStatus.CONFIRMED, LocalDate.now());
        when(reservationRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(reservation));

        assertThrows(ConflictException.class, () -> reservationService.cancel(5L));
    }

    @Test
    void cancelRejectsReservationThatIsNotConfirmed() {
        Reservation reservation = reservation(ReservationStatus.CHECKED_IN, LocalDate.now().plusDays(1));
        when(reservationRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(reservation));

        assertThrows(ConflictException.class, () -> reservationService.cancel(5L));
    }

    @Test
    void checkInChangesStatusOnCheckInDate() {
        Reservation reservation = reservation(ReservationStatus.CONFIRMED, LocalDate.now());
        ReservationDto dto = dto(checkIn, checkOut, new BigDecimal("240.00"));
        when(reservationRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(reservation));
        when(reservationMapper.toDto(reservation)).thenReturn(dto);

        assertSame(dto, reservationService.checkIn(5L));
        assertEquals(ReservationStatus.CHECKED_IN, reservation.getStatus());
    }

    @Test
    void checkInRejectsBeforeCheckInDate() {
        Reservation reservation = reservation(ReservationStatus.CONFIRMED, LocalDate.now().plusDays(1));
        when(reservationRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(reservation));

        assertThrows(ConflictException.class, () -> reservationService.checkIn(5L));
    }

    @Test
    void checkOutChangesStatusAfterCheckInDate() {
        Reservation reservation = reservation(ReservationStatus.CHECKED_IN, LocalDate.now().minusDays(1));
        ReservationDto dto = dto(checkIn, checkOut, new BigDecimal("240.00"));
        when(reservationRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(reservation));
        when(reservationMapper.toDto(reservation)).thenReturn(dto);

        assertSame(dto, reservationService.checkOut(5L));
        assertEquals(ReservationStatus.CHECKED_OUT, reservation.getStatus());
    }

    @Test
    void checkOutRejectsReservationThatIsNotCheckedIn() {
        Reservation reservation = reservation(ReservationStatus.CONFIRMED, LocalDate.now().minusDays(1));
        when(reservationRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(reservation));

        assertThrows(ConflictException.class, () -> reservationService.checkOut(5L));
    }

    private CreateReservationRequest request(Long roomId, Long guestId, LocalDate from, LocalDate to, int guests) {
        return new CreateReservationRequest(roomId, guestId, from, to, guests);
    }

    private Room room(int capacity) {
        return Room.builder()
                .id(1L)
                .roomNumber("101")
                .capacity(capacity)
                .pricePerNight(new BigDecimal("120.00"))
                .build();
    }

    private Guest guest() {
        return Guest.builder()
                .id(2L)
                .firstName("Ivan")
                .lastName("Petrov")
                .build();
    }

    private Reservation reservation(ReservationStatus status, LocalDate checkInDate) {
        return Reservation.builder()
                .id(5L)
                .status(status)
                .checkInDate(checkInDate)
                .checkOutDate(checkInDate.plusDays(2))
                .build();
    }

    private ReservationDto dto(LocalDate from, LocalDate to, BigDecimal totalPrice) {
        return new ReservationDto(10L, 2L, "Ivan Petrov", 1L, "101", 1L, "Sea Garden Hotel",
                from, to, 2, totalPrice, ReservationStatus.CONFIRMED, LocalDateTime.now());
    }
}
