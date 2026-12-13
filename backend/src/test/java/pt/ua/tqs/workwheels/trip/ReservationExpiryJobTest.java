package pt.ua.tqs.workwheels.trip;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReservationExpiryJobTest {

    @Mock
    private ReservationService service;

    @InjectMocks
    private ReservationExpiryJob job;

    @Test
    void oneFailureDoesNotKeepTheOtherScootersHeld() {
        when(service.scootersWithOverdueReservation()).thenReturn(List.of(1L, 2L));
        doThrow(new IllegalStateException("boom")).when(service).expireReservationOf(1L);

        job.expireOverdueReservations();

        verify(service).expireReservationOf(2L);
    }
}
