package co.fumigaplagas.customers.domain;

/** Violacion de una regla del dominio customers. El adaptador REST traduce kind a HTTP (404, 409, 422). */
public final class CustomersException extends RuntimeException {
    public enum Kind { NOT_FOUND, CONFLICT, INVALID }

    private final Kind kind;
    private final String code;

    private CustomersException(Kind kind, String code, String message) {
        super(message);
        this.kind = kind;
        this.code = code;
    }

    public static CustomersException notFound(String code, String message) {
        return new CustomersException(Kind.NOT_FOUND, code, message);
    }

    public static CustomersException conflict(String code, String message) {
        return new CustomersException(Kind.CONFLICT, code, message);
    }

    public static CustomersException invalid(String code, String message) {
        return new CustomersException(Kind.INVALID, code, message);
    }

    public Kind kind() { return kind; }
    public String code() { return code; }
}
