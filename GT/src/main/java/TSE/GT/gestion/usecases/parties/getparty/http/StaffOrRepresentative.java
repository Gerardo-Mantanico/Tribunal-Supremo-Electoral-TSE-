package TSE.GT.gestion.usecases.parties.getparty.http;

import TSE.GT.platform.shared.security.CurrentUser;

/**
 * Visibilidad §1: revisores y administrador ven todas las solicitudes; el ciudadano solo las propias.
 * Devuelve null para el personal electoral y el CUI del ciudadano en otro caso.
 */
public final class StaffOrRepresentative {
    private StaffOrRepresentative() {
    }

    public static String representativeCui() {
        if (CurrentUser.hasRole("ADMIN") || CurrentUser.hasRole("REVIEWER")) {
            return null;
        }
        return CurrentUser.requireCitizenCui();
    }
}
