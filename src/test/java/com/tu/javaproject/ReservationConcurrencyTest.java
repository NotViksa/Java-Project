package com.tu.javaproject;

import com.tu.javaproject.dto.CreateReservationRequest;
import com.tu.javaproject.dto.ReservationDto;
import com.tu.javaproject.exception.ConflictException;
import com.tu.javaproject.model.Guest;
import com.tu.javaproject.model.Hotel;
import com.tu.javaproject.model.Room;
import com.tu.javaproject.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationConcurrencyTest extends IntegrationTestBase {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void secondBookingForSameDatesIsRejected() throws Exception {
        Hotel hotel = createHotel();
        Room room = createRoom(hotel, 2, "120.00");
        Guest guest = createGuest();

        LocalDate checkIn = LocalDate.now().plusDays(10);
        CreateReservationRequest request = new CreateReservationRequest(
                room.getId(), guest.getId(), checkIn, checkIn.plusDays(3), 2);

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        CountDownLatch lockAcquired = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(3);

        Callable<Object> booking = () -> {
            try {
                return reservationService.create(request);
            } catch (RuntimeException ex) {
                return ex;
            }
        };

        try {
            // hold the room row from another transaction, so both bookings have to wait for it
            Future<?> locker = executor.submit(() -> transactionTemplate.executeWithoutResult(status -> {
                roomRepository.findByIdForUpdate(room.getId());
                lockAcquired.countDown();
                await(release);
            }));

            assertTrue(lockAcquired.await(10, TimeUnit.SECONDS));

            Future<Object> first = executor.submit(booking);
            Future<Object> second = executor.submit(booking);

            Thread.sleep(200);
            release.countDown();
            locker.get(30, TimeUnit.SECONDS);

            Object firstResult = first.get(30, TimeUnit.SECONDS);
            Object secondResult = second.get(30, TimeUnit.SECONDS);

            long created = Stream.of(firstResult, secondResult)
                    .filter(ReservationDto.class::isInstance)
                    .count();
            long rejected = Stream.of(firstResult, secondResult)
                    .filter(ConflictException.class::isInstance)
                    .count();

            assertEquals(1, created);
            assertEquals(1, rejected);
            assertEquals(1, reservationRepository.count());
        } finally {
            executor.shutdownNow();
        }
    }

    private void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
