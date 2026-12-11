package com.example.tinyurl;

public final class Base62 {
    private static final String ALPHABET =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private Base62() {
    }

    public static String encode(long number) {
        if (number == 0) {
            return "0";
        }

        StringBuilder result = new StringBuilder();
        while (number > 0) {
            int remainder = (int) (number % 62);
            result.append(ALPHABET.charAt(remainder));
            number = number / 62;
        }
        return result.reverse().toString();
    }
}