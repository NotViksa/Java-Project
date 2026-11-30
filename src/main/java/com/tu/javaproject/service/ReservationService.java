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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final GuestRepository guestRepository;
    private final PricingService pricingService;
    private final ReservationMapper reservationMapper;

    @Transactional(readOnly = true)
    public List<ReservationDto> getAll() {
        return reservationRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(reservationMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> getByGuestId(Long guestId) {
        return reservationRepository.findByGuestId(guestId)
                .stream()
                .map(reservationMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReservationDto getById(Long id) {
        return reservationMapper.toDto(
                reservationRepository.findByIdWithDetails(id)
                        .orElseThrow(() -> new NotFoundException("Reservation " + id + " not found")));
    }

    @Transactional
    public ReservationDto create(CreateReservationRequest request) {
        Room room = roomRepository.findByIdForUpdate(request.roomId())
                .orElseThrow(() -> new NotFoundException("Room " + request.roomId() + " not found"));

        Guest guest = guestRepository.findById(request.guestId())
                .orElseThrow(() -> new NotFoundException("Guest " + request.guestId() + " not found"));

        validateDates(request.checkInDate(), request.checkOutDate());

        if (request.guestCount() > room.getCapacity()) {
            throw new BadRequestException("Room capacity is " + room.getCapacity());
        }

        if (reservationRepository.countOverlapping(room.getId(), request.checkInDate(),
                request.checkOutDate(), ReservationStatus.CANCELLED) > 0) {
            throw new ConflictException("Room is already booked for these dates");
        }

        Reservation reservation = reservationMapper.toEntity(request, room, guest);
        reservation.setTotalPrice(
                pricingService.calculateTotal(room, request.checkInDate(), request.checkOutDate()));

        return reservationMapper.toDto(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationDto cancel(Long id) {
        Reservation reservation = findForUpdate(id);
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new ConflictException("Only confirmed reservations can be cancelled");
        }
        if (!LocalDate.now().isBefore(reservation.getCheckInDate())) {
            throw new ConflictException("Reservation can only be cancelled before check-in");
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        return reservationMapper.toDto(reservation);
    }

    @Transactional
    public ReservationDto checkIn(Long id) {
        Reservation reservation = findForUpdate(id);
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new ConflictException("Only confirmed reservations can be checked in");
        }
        if (LocalDate.now().isBefore(reservation.getCheckInDate())) {
            throw new ConflictException("Check-in is not available before " + reservation.getCheckInDate());
        }

        reservation.setStatus(ReservationStatus.CHECKED_IN);
        return reservationMapper.toDto(reservation);
    }

    @Transactional
    public ReservationDto checkOut(Long id) {
        Reservation reservation = findForUpdate(id);
        if (reservation.getStatus() != ReservationStatus.CHECKED_IN) {
            throw new ConflictException("Only checked-in reservations can be checked out");
        }
        if (!LocalDate.now().isAfter(reservation.getCheckInDate())) {
            throw new ConflictException("Check-out is only available after check-in date");
        }

        reservation.setStatus(ReservationStatus.CHECKED_OUT);
        return reservationMapper.toDto(reservation);
    }

    private void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new BadRequestException("Check-out date must be after check-in date");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new BadRequestException("Check-in date cannot be in the past");
        }
    }

    private Reservation findForUpdate(Long id) {
        return reservationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Reservation " + id + " not found"));
    }
}
