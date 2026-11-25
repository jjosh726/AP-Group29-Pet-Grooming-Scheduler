package my.edu.taylors.ap.scenario.mine;

import my.edu.taylors.ap.config.GroupProfile;

import java.util.List;

public record MyGroomingRules(
        int largeFactorTenths,
        int xlFactorTenths,
        int largeSurchargeSen,
        int firstVisitPercent
) {

    public static final List<String> SIZES = List.of("S", "M", "L", "XL");
    public static final int OPEN_MINUTE = 9 * 60;
    public static final int CLOSE_MINUTE = 18 * 60;

    public static MyGroomingRules from(GroupProfile g) {
        return new MyGroomingRules(g.param("LF"), g.param("XF"), g.param("X"), g.param("D"));
    }

    public int factorTenths(String size) {
        return switch (size) {
            case "S" -> 10;
            case "M" -> 12;
            case "L" -> largeFactorTenths;
            case "XL" -> xlFactorTenths;
            default -> throw new IllegalArgumentException("Unknown size " + size);
        };
    }

    public int surchargeSen(String size) {
        return switch (size) {
            case "L" -> largeSurchargeSen;
            case "XL" -> 2 * largeSurchargeSen;
            default -> 0;
        };
    }
}
