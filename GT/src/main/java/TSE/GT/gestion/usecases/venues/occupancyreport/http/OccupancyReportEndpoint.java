package TSE.GT.gestion.usecases.venues.occupancyreport.http;

import TSE.GT.gestion.usecases.venues.occupancyreport.core.OccupancyReportHandler;
import TSE.GT.gestion.usecases.venues.occupancyreport.core.OccupancyReportQuery;
import TSE.GT.gestion.usecases.venues.occupancyreport.core.OccupancyRow;
import TSE.GT.platform.shared.web.PageResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/occupancy")
public class OccupancyReportEndpoint {
    private final OccupancyReportHandler handler;

    public OccupancyReportEndpoint(OccupancyReportHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<Row> report(@PathVariable UUID electionId,
                                    @RequestParam(defaultValue = "MESA") String level,
                                    @RequestParam(required = false) String department,
                                    @RequestParam(required = false) String municipality,
                                    @RequestParam(required = false) UUID centerId,
                                    @RequestParam(defaultValue = "false") boolean onlyAvailable,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "50") int size) {
        var rows = handler.execute(new OccupancyReportQuery(electionId, level, department, municipality,
                centerId, onlyAvailable)).stream().map(Row::from).toList();
        return PageResponse.of(rows, page, size);
    }

    public record Row(String departmentCode, String municipalityCode, UUID centerId, String centerCode,
                      UUID tableId, String tableCode, int tables, int capacity, int registered,
                      int available, double occupancyPercentage) {
        static Row from(OccupancyRow r) {
            return new Row(r.departmentCode(), r.municipalityCode(), r.centerId(), r.centerCode(), r.tableId(),
                    r.tableCode(), r.tables(), r.capacity(), r.registered(), r.available(), r.occupancyPercentage());
        }
    }
}
