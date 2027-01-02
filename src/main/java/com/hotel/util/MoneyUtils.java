package com.hotel.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public class MoneyUtils {

    public static BigDecimal formatAmount(BigDecimal amount) {
        if (amount == null) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static String formatCurrency(BigDecimal amount) {
        if (amount == null) amount = BigDecimal.ZERO;
        NumberFormat formatter = NumberFormat.getCurrencyInstance(Locale.FRANCE);
        return formatter.format(formatAmount(amount));
    }

    public static BigDecimal calculatePercentage(BigDecimal base, double percentage) {
        if (base == null) return BigDecimal.ZERO;
        BigDecimal factor = BigDecimal.valueOf(percentage).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
        return base.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }
}
