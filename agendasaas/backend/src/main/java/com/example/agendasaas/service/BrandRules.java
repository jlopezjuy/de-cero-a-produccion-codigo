package com.example.agendasaas.service;

import java.util.regex.Pattern;

/**
 * Rules for the brand of a company. The colour is chosen by the company, so it is checked when it is saved:
 * white text on it and it as text on the page background must both reach WCAG AA (4.5), measured, not guessed.
 */
public final class BrandRules {

    public static final String DEFAULT_COLOR = "#3A5BA0";
    public static final int DEFAULT_RADIUS = 8;
    public static final String PAGE_BACKGROUND = "#F7F7F8";
    public static final double MIN_CONTRAST = 4.5;
    public static final int MIN_RADIUS = 4;
    public static final int MAX_RADIUS = 12;

    private static final Pattern HEX = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    private BrandRules() {}

    /** Null means "use the default" and always passes. */
    public static void validate(String color, Integer radius) {
        if (color != null) {
            if (!HEX.matcher(color).matches()) {
                throw new InvalidBrandException("The brand colour must be six hexadecimal digits, like #3A5BA0.");
            }
            double onWhite = contrast(color, "#FFFFFF");
            double onPage = contrast(color, PAGE_BACKGROUND);
            if (onWhite < MIN_CONTRAST || onPage < MIN_CONTRAST) {
                throw new InvalidBrandException(
                    String.format("The brand colour is too light to read: contrast is %.2f with white text and %.2f on the page, and both need at least 4.5.", onWhite, onPage)
                );
            }
        }
        if (radius != null && (radius < MIN_RADIUS || radius > MAX_RADIUS)) {
            throw new InvalidBrandException("The corner radius must be between " + MIN_RADIUS + " and " + MAX_RADIUS + " px.");
        }
    }

    /** WCAG contrast ratio between two #RRGGBB colours, from 1 to 21. */
    public static double contrast(String a, String b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminance(String hex) {
        double r = channel(Integer.parseInt(hex.substring(1, 3), 16));
        double g = channel(Integer.parseInt(hex.substring(3, 5), 16));
        double b = channel(Integer.parseInt(hex.substring(5, 7), 16));
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double channel(int value) {
        double s = value / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }
}
