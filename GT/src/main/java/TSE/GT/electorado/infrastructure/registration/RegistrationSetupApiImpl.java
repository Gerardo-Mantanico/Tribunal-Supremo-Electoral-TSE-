package TSE.GT.electorado.infrastructure.registration;

import TSE.GT.electorado.core.moduleapi.RegistrationSetupApi;
import TSE.GT.electorado.core.port.out.TableSlotRepository;
import TSE.GT.electorado.domain.TableSlot;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class RegistrationSetupApiImpl implements RegistrationSetupApi {
    private final TableSlotRepository slots;

    public RegistrationSetupApiImpl(TableSlotRepository slots) {
        this.slots = slots;
    }

    @Override
    public void initialize(UUID electionId, List<TableSlotSnapshot> snapshots) {
        List<TableSlot> tableSlots = snapshots.stream()
                .map(slot -> new TableSlot(slot.tableId(), electionId, slot.centerId(), slot.centerCode(),
                        slot.tableCode(), slot.departmentCode(), slot.municipalityCode(), slot.capacity(), 0))
                .toList();
        slots.initialize(tableSlots);
    }
}
