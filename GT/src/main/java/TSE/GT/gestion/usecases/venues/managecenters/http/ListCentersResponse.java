package TSE.GT.gestion.usecases.venues.managecenters.http;

import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.domain.VotingTable;
import TSE.GT.gestion.usecases.venues.managecenters.core.ListCentersHandler.CenterView;

import java.util.List;
import java.util.UUID;

/** La capacidad del centro es la suma de sus mesas (§3). */
public record ListCentersResponse(CenterData center, int capacity, List<TableData> tables) {
    public static ListCentersResponse from(CenterView view) {
        return new ListCentersResponse(CenterData.from(view.center()), view.capacity(),
                view.tables().stream().map(TableData::from).toList());
    }

    public record CenterData(
            UUID id, UUID electionId, String code, String name, String address, String departmentCode,
            String municipalityCode
    ) {
        static CenterData from(Center center) {
            return new CenterData(
                    center.id(), center.electionId(), center.code(), center.name(), center.address(),
                    center.departmentCode(), center.municipalityCode());
        }
    }

    public record TableData(
            UUID id, UUID centerId, String code, int capacity
    ) {
        static TableData from(VotingTable table) {
            return new TableData(
                    table.id(), table.centerId(), table.code(), table.capacity());
        }
    }
}
