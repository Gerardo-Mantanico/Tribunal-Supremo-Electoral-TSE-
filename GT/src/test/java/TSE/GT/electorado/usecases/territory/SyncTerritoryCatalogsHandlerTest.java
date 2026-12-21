package TSE.GT.electorado.usecases.territory;

import TSE.GT.electorado.core.moduleapi.RenapException;
import TSE.GT.electorado.core.port.out.TerritoryCatalog;
import TSE.GT.electorado.core.port.out.TerritoryCatalogSource;
import TSE.GT.electorado.domain.Department;
import TSE.GT.electorado.domain.Municipality;
import TSE.GT.electorado.usecases.territory.listcatalogs.core.ListTerritoriesHandler;
import TSE.GT.electorado.usecases.territory.synccatalogs.core.SyncTerritoryCatalogsHandler;
import TSE.GT.support.Fixtures;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SyncTerritoryCatalogsHandlerTest {
    private final TerritoryCatalogSource renap = mock(TerritoryCatalogSource.class);
    private final TerritoryCatalog catalog = mock(TerritoryCatalog.class);
    private final SyncTerritoryCatalogsHandler handler =
            new SyncTerritoryCatalogsHandler(renap, catalog, Fixtures.clock("2026-12-20T12:00:00Z"));

    private final List<Department> departments = List.of(new Department("01", "Guatemala"),
            new Department("09", "Quetzaltenango"));
    private final List<Municipality> municipalities = List.of(new Municipality("0101", "Guatemala", "01"),
            new Municipality("0901", "Quetzaltenango", "09"), new Municipality("0902", "Salcajá", "09"));

    @Test
    void importsBothCatalogsFromRenapIntoTheLocalTables() {
        when(renap.departments()).thenReturn(departments);
        when(renap.municipalities()).thenReturn(municipalities);

        var result = handler.execute();

        assertThat(result.departments()).isEqualTo(2);
        assertThat(result.municipalities()).isEqualTo(3);
        assertThat(result.syncedAt()).isEqualTo(Instant.parse("2026-12-20T12:00:00Z"));
        verify(catalog).upsertAll(departments, municipalities, Instant.parse("2026-12-20T12:00:00Z"));
    }

    @Test
    void writesNothingWhenRenapFails() {
        when(renap.departments()).thenReturn(departments);
        when(renap.municipalities()).thenThrow(new RenapException(503, "RENAP no disponible"));

        assertThatThrownBy(handler::execute).isInstanceOf(RenapException.class);
        verify(catalog, never()).upsertAll(any(), any(), any());
    }

    @Test
    void rejectsMunicipalitiesWhoseDepartmentIsNotInTheCatalog() {
        when(renap.departments()).thenReturn(List.of(new Department("01", "Guatemala")));
        when(renap.municipalities()).thenReturn(municipalities);

        assertThatThrownBy(handler::execute)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("0901");
        verify(catalog, never()).upsertAll(any(), any(), any());
    }

    @Test
    void listsTheLocalCopyFilteredByDepartment() {
        when(catalog.municipalities("09")).thenReturn(municipalities.subList(1, 3));
        when(catalog.departments()).thenReturn(departments);
        var list = new ListTerritoriesHandler(catalog);

        assertThat(list.municipalities(" 09 ")).extracting(Municipality::code).containsExactly("0901", "0902");
        assertThat(list.departments()).hasSize(2);
        verify(catalog).municipalities("09");
    }
}
