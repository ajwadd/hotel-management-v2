package com.hotel.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

public class DateUtils {

    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static LocalDate parseDate(String dateStr) throws DateTimeParseException {
        return LocalDate.parse(dateStr.trim(), DATE_FORMATTER);
    }

    public static String formatDate(LocalDate date) {
        if (date == null) return "";
        return date.format(DATE_FORMATTER);
    }

    public static long calculateNights(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) return 0;
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public static boolean isHighSeason(LocalDate date) {
        if (date == null) return false;
        Month month = date.getMonth();
        return month == Month.JULY || month == Month.AUGUST;
    }

    public static boolean isLowSeason(LocalDate date) {
        if (date == null) return false;
        Month month = date.getMonth();
        return month == Month.NOVEMBER || month == Month.DECEMBER || month == Month.JANUARY || month == Month.FEBRUARY;
    }

    public static boolean isWeekendNight(LocalDate nightDate) {
        if (nightDate == null) return false;
        DayOfWeek day = nightDate.getDayOfWeek();
        return day == DayOfWeek.FRIDAY || day == DayOfWeek.SATURDAY;
    }

    public static long getAdvanceNoticeDays(LocalDate bookingDate, LocalDate checkInDate) {
        if (bookingDate == null || checkInDate == null) return 0;
        return ChronoUnit.DAYS.between(bookingDate, checkInDate);
    }
}
