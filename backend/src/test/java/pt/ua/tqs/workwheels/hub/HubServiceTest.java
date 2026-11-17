package pt.ua.tqs.workwheels.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HubServiceTest {

    @Mock
    private HubRepository repository;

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
}
