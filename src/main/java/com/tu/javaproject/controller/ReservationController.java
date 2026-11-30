package com.tu.javaproject.controller;

import com.tu.javaproject.dto.CreateReservationRequest;
import com.tu.javaproject.dto.ReservationDto;
import com.tu.javaproject.service.ReservationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @GetMapping
    @Operation(summary = "Get all reservations")
    @ApiResponse(responseCode = "200", description = "Success")
    public List<ReservationDto> findAll(
            @Parameter(description = "Filter by guest ID")
            @RequestParam(required = false) Long guestId) {
        return guestId == null
                ? reservationService.getAll()
                : reservationService.getByGuestId(guestId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get reservation by ID")
    @ApiResponse(responseCode = "200", description = "Reservation found")
    @ApiResponse(responseCode = "404", description = "Reservation not found")
    public ReservationDto findById(
            @Parameter(description = "Reservation ID")
            @PathVariable Long id) {
        return reservationService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create reservation")
    @ApiResponse(responseCode = "201", description = "Reservation created")
    @ApiResponse(responseCode = "400", description = "Invalid dates, guest count or room capacity")
    @ApiResponse(responseCode = "404", description = "Room or guest not found")
    @ApiResponse(responseCode = "409", description = "Room is already booked for these dates")
    public ReservationDto create(
            @Valid @RequestBody CreateReservationRequest request) {
        return reservationService.create(request);
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel reservation")
    @ApiResponse(responseCode = "200", description = "Reservation cancelled")
    @ApiResponse(responseCode = "404", description = "Reservation not found")
    @ApiResponse(responseCode = "409", description = "Reservation cannot be cancelled")
    public ReservationDto cancel(
            @Parameter(description = "Reservation ID")
            @PathVariable Long id) {
        return reservationService.cancel(id);
    }

    @PatchMapping("/{id}/check-in")
    @Operation(summary = "Check in reservation")
    @ApiResponse(responseCode = "200", description = "Guest checked in")
    @ApiResponse(responseCode = "404", description = "Reservation not found")
    @ApiResponse(responseCode = "409", description = "Reservation cannot be checked in")
    public ReservationDto checkIn(
            @Parameter(description = "Reservation ID")
            @PathVariable Long id) {
        return reservationService.checkIn(id);
    }

    @PatchMapping("/{id}/check-out")
    @Operation(summary = "Check out reservation")
    @ApiResponse(responseCode = "200", description = "Guest checked out")
    @ApiResponse(responseCode = "404", description = "Reservation not found")
    @ApiResponse(responseCode = "409", description = "Reservation cannot be checked out")
    public ReservationDto checkOut(
            @Parameter(description = "Reservation ID")
            @PathVariable Long id) {
        return reservationService.checkOut(id);
    }
}
