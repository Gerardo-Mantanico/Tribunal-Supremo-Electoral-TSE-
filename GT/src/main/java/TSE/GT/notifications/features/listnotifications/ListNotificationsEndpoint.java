package TSE.GT.notifications.features.listnotifications;

import TSE.GT.notifications.domain.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/notifications")
public class ListNotificationsEndpoint {
    private final NotificationRepository repository;
    public ListNotificationsEndpoint(NotificationRepository repository) { this.repository=repository; }
    @GetMapping public List<Notification> list(@RequestParam(required=false) NotificationStatus status,@RequestParam(required=false) String process) { return repository.findAll(status,process); }
}
