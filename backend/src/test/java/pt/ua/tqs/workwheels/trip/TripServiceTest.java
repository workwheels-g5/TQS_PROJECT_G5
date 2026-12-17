package pt.ua.tqs.workwheels.trip;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import pt.ua.tqs.workwheels.MutableClock;
import pt.ua.tqs.workwheels.auth.EmployeeDirectory;
import pt.ua.tqs.workwheels.auth.Role;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.ForbiddenException;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.hub.HubRepository;
import pt.ua.tqs.workwheels.hub.HubService;
import pt.ua.tqs.workwheels.hub.NearbyHubDto;
import pt.ua.tqs.workwheels.maintenance.MaintenanceService;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;
import pt.ua.tqs.workwheels.vehicle.VehicleStatus;

@ExtendWith(MockitoExtension.class)
class TripServiceTest {

    private static final String ANA = "ana@altamar.example";
    private static final String RUI = "rui@altamar.example";

    @Mock
    private TripRepository trips;

    @Mock
    private VehicleRepository vehicles;

    @Mock
    private HubRepository hubs;

    @Mock
    private HubService hubService;

    @Mock
    private MaintenanceService maintenanceService;

    @Mock
    private ReservationService reservations;

    @Mock
    private EmployeeDirectory employees;

    private final MutableClock clock = new MutableClock();

    private TripService service;

    private final Hub warehouseA = new Hub("WH-A", "Armazém A", 8);
    private final Hub production = new Hub("PROD", "Produção", 15);
    private final Vehicle scooter = Vehicle.registerAt("SC-001", warehouseA);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(scooter, "id", 1L);

        service = new TripService(
                trips, vehicles, hubs, hubService, clock, maintenanceService, reservations, employees);
    }


    @Test
    void startingATripPutsTheScooterInUseAndSavesAnActiveTrip() {
        when(vehicles.findWithLockById(1L)).thenReturn(Optional.of(scooter));
        when(trips.existsByEmployeeEmailAndStatus(ANA, TripStatus.ACTIVE)).thenReturn(false);
        when(trips.save(any(Trip.class))).thenAnswer(call -> call.getArgument(0));

        TripDto trip = service.start(ANA, new StartTripRequest(1L, true));

        assertThat(trip.status()).isEqualTo(TripStatus.ACTIVE);
        assertThat(trip.vehicleCode()).isEqualTo("SC-001");
        assertThat(trip.startHubCode()).isEqualTo("WH-A");
        assertThat(trip.startedAt()).isEqualTo(MutableClock.DEFAULT_NOW);
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.IN_USE);
    }

    @Test
    void theEmployeeEmailIsComparedWithoutCaseOrSpaces() {
        when(vehicles.findWithLockById(1L)).thenReturn(Optional.of(scooter));
        when(trips.existsByEmployeeEmailAndStatus(ANA, TripStatus.ACTIVE)).thenReturn(true);

        assertThatThrownBy(() -> service.start("  Ana@Altamar.example ", new StartTripRequest(1L, true)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("employee already has an active trip");
    }

    @Test
    void withoutTheSafetyChecklistTheTripDoesNotStart() {
        assertThatThrownBy(() -> service.start(ANA, new StartTripRequest(1L, false)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("safety checklist not confirmed");

        verifyNoInteractions(vehicles, trips);
    }

    @Test
    void outsideOperatingHoursTheTripDoesNotStart() {
        clock.setInstant(Instant.parse("2026-12-01T20:30:00Z"));

        assertThatThrownBy(() -> service.start(ANA, new StartTripRequest(1L, true)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("outside operating hours (07:00-20:00)");

        verifyNoInteractions(vehicles, trips);
    }

    @Test
    void anEmployeeWithAnActiveTripCannotStartAnother() {
        when(vehicles.findWithLockById(1L)).thenReturn(Optional.of(scooter));
        when(trips.existsByEmployeeEmailAndStatus(ANA, TripStatus.ACTIVE)).thenReturn(true);

        assertThatThrownBy(() -> service.start(ANA, new StartTripRequest(1L, true)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("employee already has an active trip");

        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(trips, never()).save(any());
    }

    @Test
    void aTripRefusedByTheReservationRulesIsNotSaved() {
        when(employees.lockAndGetDepartment(ANA)).thenReturn(Optional.of("Logística"));
        when(vehicles.findWithLockById(1L)).thenReturn(Optional.of(scooter));
        doThrow(new BusinessRuleException("department quota")).when(reservations)
                .claimForTrip(scooter, ANA, Optional.of("Logística"), MutableClock.DEFAULT_NOW);

        assertThatThrownBy(() -> service.start(ANA, new StartTripRequest(1L, true)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("department quota");

        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(trips, never()).save(any());
    }

    @Test
    void aScooterBelowTwentyPercentCannotBeRidden() {
        scooter.recordTelemetry(MutableClock.DEFAULT_NOW, 19, true, null, null, 0);
        when(vehicles.findWithLockById(1L)).thenReturn(Optional.of(scooter));

        assertThatThrownBy(() -> service.start(ANA, new StartTripRequest(1L, true)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("battery below 20 %");

        verify(trips, never()).save(any());
    }

    @Test
    void anUnknownScooterIsNotFound() {
        when(vehicles.findWithLockById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.start(ANA, new StartTripRequest(99L, true)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void endingATripAtAHubWithFreeSpaceDocksTheScooterThere() {
        Trip trip = activeTrip();

        when(trips.findWithLockById(7L)).thenReturn(Optional.of(trip));
        when(hubs.findWithLockById(3L)).thenReturn(Optional.of(production));
        when(vehicles.countByHub(production)).thenReturn(14L);
        when(vehicles.findWithLockById(1L)).thenReturn(Optional.of(scooter));
        clock.setInstant(MutableClock.DEFAULT_NOW.plusSeconds(420));
        TripDto ended = service.end(7L, ANA, new EndTripRequest(3L));

        assertThat(ended.status()).isEqualTo(TripStatus.COMPLETED);
        assertThat(ended.endHubCode()).isEqualTo("PROD");
        assertThat(ended.endedAt()).isEqualTo(MutableClock.DEFAULT_NOW.plusSeconds(420));
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(scooter.getHub()).isSameAs(production);
    }

    @Test
    void endingAtAFullHubIsRejectedWithTheNearestHubsWithFreeSpace() {
        Trip trip = activeTrip();

        List<NearbyHubDto> nearest = List.of(
                new NearbyHubDto(2L, "ADMIN", "Edifício Administrativo", 12, 129L));

        when(trips.findWithLockById(7L)).thenReturn(Optional.of(trip));
        when(hubs.findWithLockById(3L)).thenReturn(Optional.of(production));
        when(vehicles.countByHub(production)).thenReturn(15L);
        when(hubService.nearestWithFreeSpace(production, TripService.NEAREST_HUBS))
                .thenReturn(nearest);

        assertThatThrownBy(() -> service.end(7L, ANA, new EndTripRequest(3L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("hub full")
                .extracting(e -> ((BusinessRuleException) e).getProperties())
                .isEqualTo(Map.of("nearestHubs", nearest));

        assertThat(trip.getStatus()).isEqualTo(TripStatus.ACTIVE);
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.IN_USE);
    }

    @Test
    void aTripThatAlreadyEndedCannotEndAgain() {
        Trip trip = activeTrip();
        trip.end(warehouseA, MutableClock.DEFAULT_NOW);

        when(trips.findWithLockById(7L)).thenReturn(Optional.of(trip));

        assertThatThrownBy(() -> service.end(7L, ANA, new EndTripRequest(3L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("trip already ended");

        verifyNoInteractions(hubs);
    }

    @Test
    void endingAnUnknownTripIsNotFound() {
        when(trips.findWithLockById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.end(99L, ANA, new EndTripRequest(3L)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void endingAtAnUnknownHubIsNotFound() {
        when(trips.findWithLockById(7L)).thenReturn(Optional.of(activeTrip()));
        when(hubs.findWithLockById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.end(7L, ANA, new EndTripRequest(99L)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void readingAnUnknownTripIsNotFound() {
        when(trips.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L, ANA, Role.EMPLOYEE))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void readingATripReturnsIt() {
        when(trips.findById(7L)).thenReturn(Optional.of(activeTrip()));

        assertThat(service.get(7L, ANA, Role.EMPLOYEE).employeeEmail()).isEqualTo(ANA);
    }

    @Test
    void endingATripWithOpenTicketPutsScooterInMaintenance() {
        Trip trip = activeTrip();
        when(trips.findWithLockById(7L)).thenReturn(Optional.of(trip));
        when(hubs.findWithLockById(3L)).thenReturn(Optional.of(production));
        when(vehicles.countByHub(production)).thenReturn(14L);
        when(vehicles.findWithLockById(1L)).thenReturn(Optional.of(scooter));
        when(maintenanceService.hasOpenTicket(scooter.getId())).thenReturn(true);
        TripDto ended = service.end(7L, ANA, new EndTripRequest(3L));

        verify(maintenanceService).hasOpenTicket(scooter.getId());

        assertThat(ended.status()).isEqualTo(TripStatus.COMPLETED);
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
        assertThat(scooter.getHub()).isSameAs(production);
    }

    @Test
    void endingATripOfAnotherEmployeeIsForbiddenAndChangesNothing() {
        Trip trip = activeTrip();
        when(trips.findWithLockById(7L)).thenReturn(Optional.of(trip));

        assertThatThrownBy(() -> service.end(7L, RUI, new EndTripRequest(3L)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("not your trip");

        assertThat(trip.getStatus()).isEqualTo(TripStatus.ACTIVE);
        assertThat(scooter.getStatus()).isEqualTo(VehicleStatus.IN_USE);
        verifyNoInteractions(hubs);
    }

    @Test
    void theOwnerIsComparedWithoutCaseOrSpacesWhenEnding() {
        when(trips.findWithLockById(7L)).thenReturn(Optional.of(activeTrip()));
        when(hubs.findWithLockById(3L)).thenReturn(Optional.of(production));
        when(vehicles.countByHub(production)).thenReturn(14L);
        when(vehicles.findWithLockById(1L)).thenReturn(Optional.of(scooter));

        TripDto ended = service.end(7L, " ANA@altamar.example ", new EndTripRequest(3L));

        assertThat(ended.status()).isEqualTo(TripStatus.COMPLETED);
    }

    @Test
    void anEmployeeCannotReadATripOfAnotherEmployee() {
        when(trips.findById(7L)).thenReturn(Optional.of(activeTrip()));

        assertThatThrownBy(() -> service.get(7L, RUI, Role.EMPLOYEE))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("not your trip");
    }

    @Test
    void aClientManagerCannotReadATripOfAnotherEmployee() {
        when(trips.findById(7L)).thenReturn(Optional.of(activeTrip()));

        assertThatThrownBy(() -> service.get(7L, RUI, Role.CLIENT_MANAGER))
                .isInstanceOf(ForbiddenException.class);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"OPERATOR", "ADMIN"})
    void operatorsAndAdminsCanReadATripOfAnotherEmployee(Role role) {
        when(trips.findById(7L)).thenReturn(Optional.of(activeTrip()));

        assertThat(service.get(7L, RUI, role).employeeEmail()).isEqualTo(ANA);
    }

    @Test
    void theActiveTripOfTheCallerIsReturned() {
        when(trips.findByEmployeeEmailAndStatus(ANA, TripStatus.ACTIVE)).thenReturn(Optional.of(activeTrip()));

        assertThat(service.active("  Ana@Altamar.example ")).hasValueSatisfying(trip -> {
            assertThat(trip.status()).isEqualTo(TripStatus.ACTIVE);
            assertThat(trip.employeeEmail()).isEqualTo(ANA);
        });
    }

    @Test
    void withoutAnActiveTripNothingIsReturned() {
        when(trips.findByEmployeeEmailAndStatus(ANA, TripStatus.ACTIVE)).thenReturn(Optional.empty());

        assertThat(service.active(ANA)).isEmpty();
    }

    private Trip activeTrip() {
        Trip trip = Trip.start(scooter, ANA, warehouseA, MutableClock.DEFAULT_NOW);
        scooter.startRide();
        return trip;
    }
}
