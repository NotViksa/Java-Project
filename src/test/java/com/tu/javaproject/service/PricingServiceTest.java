package com.tu.javaproject.service;

import com.tu.javaproject.exception.BadRequestException;
import com.tu.javaproject.model.Room;
import com.tu.javaproject.model.Season;
import com.tu.javaproject.repository.SeasonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingServiceTest {

    @Mock
    private SeasonRepository seasonRepository;

    @InjectMocks
    private PricingService pricingService;

    @Test
    void withoutSeasonChargesBasePrice() {
        when(seasonRepository.findAll()).thenReturn(List.of());

        BigDecimal total = pricingService.calculateTotal(
                room("100.00"),
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 4));

        assertEquals(new BigDecimal("300.00"), total);
    }

    @Test
    void seasonMultiplierAppliesOnlyToNightsInsideSeason() {
        when(seasonRepository.findAll()).thenReturn(List.of(
                season(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), "1.30")));

        BigDecimal total = pricingService.calculateTotal(
                room("100.00"),
                LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 12, 2));

        assertEquals(new BigDecimal("230.00"), total);
    }

    @Test
    void seasonDatesAreInclusive() {
        when(seasonRepository.findAll()).thenReturn(List.of(
                season(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), "1.30")));

        BigDecimal total = pricingService.calculateTotal(
                room("100.00"),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 3));

        assertEquals(new BigDecimal("260.00"), total);
    }

    @Test
    void fiveNightsInSeasonCosts650() {
        when(seasonRepository.findAll()).thenReturn(List.of(
                season(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), "1.30")));

        BigDecimal total = pricingService.calculateTotal(
                room("100.00"),
                LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 15));

        assertEquals(new BigDecimal("650.00"), total);
    }

    @Test
    void sixNightsHaveNoDiscount() {
        when(seasonRepository.findAll()).thenReturn(List.of());

        BigDecimal total = pricingService.calculateTotal(
                room("100.00"),
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 7));

        assertEquals(new BigDecimal("600.00"), total);
    }

    @Test
    void sevenNightsGetTenPercentDiscount() {
        when(seasonRepository.findAll()).thenReturn(List.of());

        BigDecimal total = pricingService.calculateTotal(
                room("100.00"),
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 8));

        assertEquals(new BigDecimal("630.00"), total);
    }

    @Test
    void totalIsRoundedHalfUp() {
        when(seasonRepository.findAll()).thenReturn(List.of(
                season(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), "1.50")));

        BigDecimal total = pricingService.calculateTotal(
                room("33.33"),
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 6));

        assertEquals(new BigDecimal("50.00"), total);
    }

    @Test
    void rejectsCheckOutNotAfterCheckIn() {
        assertThrows(BadRequestException.class, () -> pricingService.calculateTotal(
                room("100.00"),
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 1)));
    }

    @Test
    void rejectsMissingDates() {
        assertThrows(BadRequestException.class, () -> pricingService.calculateTotal(
                room("100.00"),
                null,
                LocalDate.of(2026, 11, 2)));
    }

    private Room room(String price) {
        return Room.builder()
                .pricePerNight(new BigDecimal(price))
                .build();
    }

    private Season season(LocalDate start, LocalDate end, String multiplier) {
        return Season.builder()
                .startDate(start)
                .endDate(end)
                .priceMultiplier(new BigDecimal(multiplier))
                .build();
    }
}
