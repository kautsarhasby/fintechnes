package com.fintechnes.payment_engine.util;

public class MaskingUtil {
    private MaskingUtil() {
    }

    public static String maskIdentityNumber(String identityNumber) {
        if (identityNumber == null || identityNumber.length() < 8) {
            return "****";
        }
        return identityNumber.substring(0, 4) + "*".repeat(identityNumber.length() - 8)
                + identityNumber.substring(identityNumber.length() - 4);
    }
}
