package TSE.GT.gestion.core.event;

import TSE.GT.platform.messaging.EventType;

import java.util.UUID;

/** RevisionResuelta: un partido o una candidatura cambió de estado y debe avisarse a su representante. */
public record ReviewResolved(Process process, UUID requestId, UUID electionId, String requestName,
                             String previousStatus, String newStatus, String reason, String recipient) {
    public static final EventType TYPE = new EventType("RevisionResuelta", 1, "tramite.revision-resuelta");

    public enum Process { PARTIDO, CANDIDATURA }
}
