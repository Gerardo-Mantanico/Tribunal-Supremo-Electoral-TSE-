package TSE.empadronamiento.domain;

/** Código Único de Identificación: trece dígitos. */
public record Cui(String value) {
    public Cui {
        if (value == null || !value.matches("\\d{13}")) {
            throw new IllegalArgumentException("El CUI debe tener 13 dígitos");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
