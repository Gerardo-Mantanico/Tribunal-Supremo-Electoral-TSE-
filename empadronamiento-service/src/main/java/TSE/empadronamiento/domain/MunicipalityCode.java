package TSE.empadronamiento.domain;

/** Código de municipio según el catálogo de RENAP. */
public record MunicipalityCode(String value) {
    public MunicipalityCode {
        if (value == null || !value.matches("[0-9A-Za-z]{1,6}")) {
            throw new IllegalArgumentException("El código de municipio no es válido");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
