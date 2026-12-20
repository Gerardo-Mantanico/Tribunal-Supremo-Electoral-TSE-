package TSE.GT.electorado.domain;

import java.util.List;

public interface SeatAllocationPolicy {
    TableSlot choose(List<TableSlot> availableSlots);
}
