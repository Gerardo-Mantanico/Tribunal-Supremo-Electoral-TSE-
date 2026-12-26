package TSE.notificaciones.usecases.listnotifications.http;

import TSE.notificaciones.domain.NotificationProcess;
import TSE.notificaciones.domain.NotificationStatus;
import TSE.notificaciones.platform.shared.web.PageResponse;
import TSE.notificaciones.usecases.listnotifications.core.ListNotificationsHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notifications")
public class ListNotificationsEndpoint {
    private final ListNotificationsHandler handler;

    public ListNotificationsEndpoint(ListNotificationsHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<ListNotificationsResponse> list(@RequestParam(required = false) NotificationStatus status,
                                                        @RequestParam(required = false) NotificationProcess process,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "50") int size) {
        ListNotificationsHandler.Page result = handler.execute(status, process, page, size);
        return new PageResponse<>(result.notifications().stream().map(ListNotificationsResponse::from).toList(),
                page, size, result.total(), (int) ((result.total() + size - 1) / size));
    }
}
