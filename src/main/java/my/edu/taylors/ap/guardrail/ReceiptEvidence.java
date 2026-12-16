package my.edu.taylors.ap.guardrail;

public final class ReceiptEvidence {

    private static final class State {
        String bookingId;
        String bookingResult;
        boolean written;
    }

    private static final ThreadLocal<State> STATE = new ThreadLocal<>();

    private ReceiptEvidence() { }

    public static void begin() { STATE.set(new State()); }

    public static void booked(String id, String result) {
        State s = STATE.get();
        if (s != null) { s.bookingId = id; s.bookingResult = result; s.written = false; }
    }

    public static void written() {
        State s = STATE.get();
        if (s != null) { s.written = true; }
    }

    /** Returns the booking ID if a booking happened but no receipt was written, else null. */
    public static String missingId() {
        State s = STATE.get();
        return (s != null && s.bookingId != null && !s.written) ? s.bookingId : null;
    }

    public static String bookingResult() {
        State s = STATE.get();
        return s == null ? "" : s.bookingResult;
    }

    public static void clear() { STATE.remove(); }
}
