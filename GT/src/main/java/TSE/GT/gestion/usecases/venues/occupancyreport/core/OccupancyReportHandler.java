package TSE.GT.gestion.usecases.venues.occupancyreport.core;

import TSE.GT.electorado.core.moduleapi.RegistrationQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.domain.CenterRepository;
import TSE.GT.gestion.domain.VotingTable;
import TSE.GT.gestion.domain.VotingTableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * §3 y §11: mesas disponibles, empadronados y ocupación por departamento, municipio, centro y mesa,
 * con capacidad disponible. Antes de programar la elección la ocupación es cero.
 */
@Service
public class OccupancyReportHandler {
    private final CenterRepository centers;
    private final VotingTableRepository tables;
    private final ElectionQueryApi elections;
    private final RegistrationQueryApi registrations;

    public OccupancyReportHandler(CenterRepository centers, VotingTableRepository tables,
                                  ElectionQueryApi elections, RegistrationQueryApi registrations) {
        this.centers = centers;
        this.tables = tables;
        this.elections = elections;
        this.registrations = registrations;
    }

    @Transactional(readOnly = true)
    public List<OccupancyRow> execute(OccupancyReportQuery query) {
        elections.requireById(query.electionId());
        Level level = Level.parse(query.level());
        Map<UUID, Integer> occupied = registrations.occupiedByTable(query.electionId());

        List<OccupancyRow> perTable = new ArrayList<>();
        centers.findByElectionId(query.electionId()).stream()
                .filter(c -> query.departmentCode() == null || c.departmentCode().equals(query.departmentCode()))
                .filter(c -> query.municipalityCode() == null || c.municipalityCode().equals(query.municipalityCode()))
                .filter(c -> query.centerId() == null || c.id().equals(query.centerId()))
                .sorted(Comparator.comparing(Center::departmentCode).thenComparing(Center::municipalityCode)
                        .thenComparing(Center::code))
                .forEach(center -> tables.findByCenterId(center.id()).stream()
                        .sorted(Comparator.comparing(VotingTable::code))
                        .forEach(table -> perTable.add(new OccupancyRow(center.departmentCode(),
                                center.municipalityCode(), center.id(), center.code(), table.id(), table.code(),
                                1, table.capacity(), occupied.getOrDefault(table.id(), 0)))));

        Map<String, OccupancyRow> grouped = new LinkedHashMap<>();
        for (OccupancyRow row : perTable) {
            OccupancyRow projected = level.project(row);
            grouped.merge(level.key(row), projected, OccupancyRow::plus);
        }
        return grouped.values().stream()
                .filter(row -> !query.onlyAvailable() || row.available() > 0)
                .toList();
    }

    public enum Level {
        DEPARTAMENTO, MUNICIPIO, CENTRO, MESA;

        static Level parse(String value) {
            if (value == null || value.isBlank()) {
                return MESA;
            }
            try {
                return Level.valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("level must be DEPARTAMENTO, MUNICIPIO, CENTRO or MESA");
            }
        }

        String key(OccupancyRow r) {
            return switch (this) {
                case DEPARTAMENTO -> r.departmentCode();
                case MUNICIPIO -> r.municipalityCode();
                case CENTRO -> r.centerId().toString();
                case MESA -> r.tableId().toString();
            };
        }

        OccupancyRow project(OccupancyRow r) {
            boolean municipal = this != DEPARTAMENTO;
            boolean center = this == CENTRO || this == MESA;
            boolean table = this == MESA;
            return new OccupancyRow(r.departmentCode(), municipal ? r.municipalityCode() : null,
                    center ? r.centerId() : null, center ? r.centerCode() : null,
                    table ? r.tableId() : null, table ? r.tableCode() : null,
                    r.tables(), r.capacity(), r.registered());
        }
    }
}
