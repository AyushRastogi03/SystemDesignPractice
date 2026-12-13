package LLD_CaseStudies.Splitwise.Service;

/** Rupees <-> paise helpers. */
public final class Money {
    private Money() {}

    public static long ofRupees(double rupees) { return Math.round(rupees * 100); }

    public static String format(long paise) {
        return String.format("Rs %d.%02d", paise / 100, Math.abs(paise % 100));
    }
}
