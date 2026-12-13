package co.fumigaplagas.customers.domain.model;

import co.fumigaplagas.customers.domain.CustomersException;
import java.util.regex.Pattern;

/** Documento del cliente: NIT con formato NNN.NNN.NNN-D (RN-CUS-01) o cedula de 5 a 12 digitos (cliente persona). */
public record Nit(String value) {
    private static final Pattern FORMATTED = Pattern.compile("\\d{3}\\.\\d{3}\\.\\d{3}-\\d");
    private static final Pattern CEDULA = Pattern.compile("\\d{5,12}");

    public Nit {
        if (value == null || !(FORMATTED.matcher(value).matches() || CEDULA.matcher(value).matches())) {
            throw CustomersException.invalid("CUS_NIT_INVALID", "El NIT debe tener el formato NNN.NNN.NNN-D");
        }
    }

    /** true = NIT de empresa; false = cedula. */
    public boolean company() {
        return FORMATTED.matcher(value).matches();
    }

    /** Empresa: acepta digitos sin puntos y los normaliza. Persona: solo los digitos de la cedula. */
    public static Nit parse(String raw, Customer.Kind kind) {
        if (raw == null) return new Nit(null);
        String digits = raw.replaceAll("[^0-9]", "");
        if (kind == Customer.Kind.PERSON) {
            if (!CEDULA.matcher(digits).matches()) throw CustomersException.invalid("CUS_CC_INVALID", "La cedula debe tener de 5 a 12 digitos");
            return new Nit(digits);
        }
        if (digits.length() == 10) {
            return new Nit(digits.substring(0, 3) + "." + digits.substring(3, 6) + "."
                    + digits.substring(6, 9) + "-" + digits.charAt(9));
        }
        if (!FORMATTED.matcher(raw.trim()).matches()) throw CustomersException.invalid("CUS_NIT_INVALID", "El NIT debe tener el formato NNN.NNN.NNN-D");
        return new Nit(raw.trim());
    }

    public static Nit parse(String raw) {
        return parse(raw, Customer.Kind.COMPANY);
    }
}
