package TSE.GT.electorado.core.moduleapi;

/** Catálogos territoriales de RENAP expuestos a otros módulos (§3, §7). */
public interface TerritoryQueryApi {
    /** true si el municipio existe en RENAP y pertenece al departamento indicado. */
    boolean municipalityBelongsToDepartment(String municipalityCode, String departmentCode);
}
