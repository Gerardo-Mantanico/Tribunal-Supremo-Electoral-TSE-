package TSE.GT.platform.notifications.features.listnotifications;

import TSE.GT.platform.notifications.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/notifications")
public class ListNotificationsEndpoint {
    private final NotificationRepository repository;
    public ListNotificationsEndpoint(NotificationRepository repository) { this.repository=repository; }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<ListNotificationsResponse> list(@RequestParam(required=false) NotificationStatus status,@RequestParam(required=false) String process) {
        return repository.findAll(status,process).stream().map(ListNotificationsResponse::from).toList();
    }
}
