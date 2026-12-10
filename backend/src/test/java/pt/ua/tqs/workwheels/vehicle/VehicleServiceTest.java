package pt.ua.tqs.workwheels.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
}
