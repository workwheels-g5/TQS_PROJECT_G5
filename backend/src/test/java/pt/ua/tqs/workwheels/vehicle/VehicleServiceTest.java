package pt.ua.tqs.workwheels.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.hub.HubRepository;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicles;

    @Mock
    private HubRepository hubs;

    @InjectMocks
    private VehicleService service;

    private final Hub warehouseA = new Hub("WH-A", "Armazém A", 8);

    @Test
    void registeredScooterIsAvailableAtTheHubWithFullBattery() {
        when(hubs.findWithLockById(1L)).thenReturn(Optional.of(warehouseA));
        when(vehicles.countByHub(warehouseA)).thenReturn(7L);
        when(vehicles.save(any(Vehicle.class))).thenAnswer(call -> call.getArgument(0));

        VehicleDto scooter = service.register(new RegisterVehicleRequest("SC-020", 1L));

        assertThat(scooter.code()).isEqualTo("SC-020");
        assertThat(scooter.hubCode()).isEqualTo("WH-A");
        assertThat(scooter.status()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(scooter.batteryLevel()).isEqualTo(100);
    }

    @Test
    void registrationAtAFullHubIsRejectedWithReasonHubFull() {
        when(hubs.findWithLockById(1L)).thenReturn(Optional.of(warehouseA));
        when(vehicles.countByHub(warehouseA)).thenReturn(8L);

        assertThatThrownBy(() -> service.register(new RegisterVehicleRequest("SC-021", 1L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("hub full");
        verify(vehicles, never()).save(any());
    }

    @Test
    void duplicateScooterCodeIsRejected() {
        when(vehicles.existsByCode("SC-020")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterVehicleRequest("SC-020", 1L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("scooter code already registered");
        verify(vehicles, never()).save(any());
    }

    @Test
    void registrationAtAnUnknownHubIsRejected() {
        when(hubs.findWithLockById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.register(new RegisterVehicleRequest("SC-020", 99L)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("hub not found");
    }

    @Test
    void availableScooterIsListedWithItsCodeAndBattery() {
        when(hubs.findById(1L)).thenReturn(Optional.of(warehouseA));
        when(vehicles.findByHubOrderByCode(warehouseA)).thenReturn(List.of(scooterWithBattery("SC-001", 80)));

        List<VehicleDto> available = service.listAvailableAt(1L);

        assertThat(available)
                .extracting(VehicleDto::code, VehicleDto::batteryLevel)
                .containsExactly(tuple("SC-001", 80));
    }

    @Test
    void scooterWithExactlyTwentyPercentIsListed() {
        when(hubs.findById(1L)).thenReturn(Optional.of(warehouseA));
        when(vehicles.findByHubOrderByCode(warehouseA)).thenReturn(List.of(scooterWithBattery("SC-001", 20)));

        assertThat(service.listAvailableAt(1L)).extracting(VehicleDto::code).containsExactly("SC-001");
    }

    @Test
    void scooterBelowTwentyPercentIsNotListed() {
        when(hubs.findById(1L)).thenReturn(Optional.of(warehouseA));
        when(vehicles.findByHubOrderByCode(warehouseA)).thenReturn(List.of(scooterWithBattery("SC-001", 19)));

        assertThat(service.listAvailableAt(1L)).isEmpty();
    }

    @Test
    void scooterInUseIsNotListed() {
        Vehicle inUse = scooterWithBattery("SC-001", 80);
        inUse.startRide();
        when(hubs.findById(1L)).thenReturn(Optional.of(warehouseA));
        when(vehicles.findByHubOrderByCode(warehouseA)).thenReturn(List.of(inUse));

        assertThat(service.listAvailableAt(1L)).isEmpty();
    }

    @Test
    void listingAtAnUnknownHubIsRejected() {
        when(hubs.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listAvailableAt(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("hub not found");
    }

    /** An AVAILABLE scooter at Armazém A whose last telemetry reading reported this battery level. */
    private Vehicle scooterWithBattery(String code, int battery) {
        Vehicle scooter = Vehicle.registerAt(code, warehouseA);
        scooter.recordTelemetry(Instant.parse("2026-12-10T09:00:00Z"), battery, true, null, null, 0);
        return scooter;
    }
}
