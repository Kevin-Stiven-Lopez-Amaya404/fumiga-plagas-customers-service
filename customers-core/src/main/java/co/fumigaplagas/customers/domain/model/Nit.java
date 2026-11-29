package co.fumigaplagas.customers.domain.model;

import co.fumigaplagas.customers.domain.CustomersException;
import java.util.regex.Pattern;

/** RN-CUS-01: NIT con formato NNN.NNN.NNN-D. Acepta digitos sin puntos y lo normaliza. */
public record Nit(String value) {
    private static final Pattern FORMATTED = Pattern.compile("\\d{3}\\.\\d{3}\\.\\d{3}-\\d");

    public Nit {
        if (value == null || !FORMATTED.matcher(value).matches()) {
            throw CustomersException.invalid("CUS_NIT_INVALID", "El NIT debe tener el formato NNN.NNN.NNN-D");
        }
    }

    public static Nit parse(String raw) {
        if (raw == null) return new Nit(null);
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.length() == 10) {
            return new Nit(digits.substring(0, 3) + "." + digits.substring(3, 6) + "."
                    + digits.substring(6, 9) + "-" + digits.charAt(9));
        }
        return new Nit(raw.trim());
    }
}
