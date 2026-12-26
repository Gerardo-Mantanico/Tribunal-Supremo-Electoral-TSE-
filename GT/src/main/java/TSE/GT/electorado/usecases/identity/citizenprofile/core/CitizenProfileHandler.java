package TSE.GT.electorado.usecases.identity.citizenprofile.core;

import TSE.GT.electorado.core.moduleapi.CitizenRegistry;
import TSE.GT.electorado.core.moduleapi.IdentityQueryApi;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;

/** Datos vigentes de RENAP y correo de la cuenta. El monolito es el único cliente de RENAP. */
@Service
public class CitizenProfileHandler {
    private final CitizenRegistry citizens;
    private final IdentityQueryApi identities;

    public CitizenProfileHandler(CitizenRegistry citizens, IdentityQueryApi identities) {
        this.citizens = citizens;
        this.identities = identities;
    }

    public CitizenProfile execute(String cui) {
        String email = identities.findByCui(cui).map(IdentityQueryApi.CitizenAccount::email)
                .orElseThrow(() -> new NoSuchElementException("Citizen account was not found"));
        CitizenRegistry.Citizen citizen = citizens.findByCui(cui)
                .orElseThrow(() -> new NoSuchElementException("Citizen was not found in RENAP"));
        return new CitizenProfile(cui, citizen.birthDate(), citizen.enabled(), citizen.departmentCode(),
                citizen.municipalityCode(), email);
    }
}
