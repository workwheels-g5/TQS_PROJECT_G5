package pt.ua.tqs.workwheels.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;

@ExtendWith(MockitoExtension.class)
class HubServiceTest {

    @Mock
    private HubRepository repository;


    @Mock
    private DockedScooterCounter dockedScooters;

    @InjectMocks
    private HubService service;

    @Test
    void listHubsMapsEntitiesToDtos() {
        when(repository.findAllByOrderByNameAsc())
                .thenReturn(List.of(new Hub("WH-A", "Armazém A", 8), new Hub("GATE", "Portaria", 10)));

        List<HubDto> hubs = service.listHubs();

        assertThat(hubs).extracting(HubDto::code).containsExactly("WH-A", "GATE");
        assertThat(hubs).extracting(HubDto::capacity).containsExactly(8, 10);
    }

    @Test
    void listHubsReturnsEmptyListWhenNoHubs() {
        when(repository.findAllByOrderByNameAsc()).thenReturn(List.of());

        assertThat(service.listHubs()).isEmpty();
    }


    @Test
    void registersANewHub() {
        when(repository.existsByCode("LAB")).thenReturn(false);
        when(repository.saveAndFlush(any(Hub.class))).thenAnswer(call -> call.getArgument(0));

        HubDto created = service.registerHub(new RegisterHubRequest(" LAB ", "Laboratório", 6));

        assertThat(created.code()).isEqualTo("LAB");
        assertThat(created.capacity()).isEqualTo(6);
    }

    @Test
    void rejectsADuplicateCodeWithoutSaving() {
        when(repository.existsByCode("GATE")).thenReturn(true);

        assertThatThrownBy(() -> service.registerHub(new RegisterHubRequest("GATE", "Segunda portaria", 4)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("GATE");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void getHubThatDoesNotExistIsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getHub(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateChecksTheCapacityAgainstTheDockedScooters() {
        Hub hub = new Hub("WH-A", "Armazém A", 8);
        when(repository.findWithLockById(4L)).thenReturn(Optional.of(hub));
        when(dockedScooters.countDockedAt(hub)).thenReturn(5L);

        HubDto updated = service.updateHub(4L, new UpdateHubRequest("Armazém A", 5));

        assertThat(updated.capacity()).isEqualTo(5);
    }

    @Test
    void updateBelowTheDockedScootersIsRejected() {
        Hub hub = new Hub("WH-A", "Armazém A", 8);
        when(repository.findWithLockById(4L)).thenReturn(Optional.of(hub));
        when(dockedScooters.countDockedAt(hub)).thenReturn(5L);

        assertThatThrownBy(() -> service.updateHub(4L, new UpdateHubRequest("Armazém A", 4)))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(hub.getCapacity()).isEqualTo(8);
    }

    @Test
    void updateOfAHubThatDoesNotExistIsNotFound() {
        when(repository.findWithLockById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateHub(99L, new UpdateHubRequest("X", 5)))
                .isInstanceOf(NotFoundException.class);
    }
}
