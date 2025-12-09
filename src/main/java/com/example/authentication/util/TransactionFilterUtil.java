package com.example.authentication.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;
import java.math.BigDecimal;

import com.example.authentication.model.TransactionLedger;

public class TransactionFilterUtil {

    private static final DateTimeFormatter ISO_DATE_TIME = DateTimeFormatter.ISO_DATE_TIME;
    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_DATE;

    public static List<TransactionLedger> filterTransactionsByDate(List<TransactionLedger> transactions, String dateFrom, String dateTo) {
        if ((dateFrom == null || dateFrom.isBlank()) && (dateTo == null || dateTo.isBlank())) {
            return transactions;
        }

        LocalDateTime from = null;
        LocalDateTime to = null;

        try {
            if (dateFrom != null && !dateFrom.isBlank()) {
                from = parseToStartOfDay(dateFrom);
            }
            if (dateTo != null && !dateTo.isBlank()) {
                to = parseToEndOfDay(dateTo);
            }
        } catch (DateTimeParseException e) {
            // If parsing fails, return unfiltered list (controller may choose to handle differently)
            return transactions;
        }

        final LocalDateTime finalFrom = from;
        final LocalDateTime finalTo = to;

        return transactions.stream()
            .filter(tx -> {
                LocalDateTime txDate = tx.getTransactionDate();
                if (finalFrom != null && txDate.isBefore(finalFrom)) {
                    return false;
                }
                if (finalTo != null && txDate.isAfter(finalTo)) {
                    return false;
                }
                return true;
            })
            .collect(Collectors.toList());
    }

    private static LocalDateTime parseToStartOfDay(String value) {
        try {
            return LocalDateTime.parse(value, ISO_DATE_TIME);
        } catch (DateTimeParseException ex) {
            LocalDate d = LocalDate.parse(value, ISO_DATE);
            return d.atStartOfDay();
        }
    }

    private static LocalDateTime parseToEndOfDay(String value) {
        try {
            return LocalDateTime.parse(value, ISO_DATE_TIME);
        } catch (DateTimeParseException ex) {
            LocalDate d = LocalDate.parse(value, ISO_DATE);
            return LocalDateTime.of(d, LocalTime.MAX);
        }
    }

    public static List<TransactionLedger> filterTransactionsByAccountType(List<TransactionLedger> transactions, String accountType) {
        if (accountType == null || accountType.isBlank()) {
            return transactions;
        }

        final String requested = accountType.trim().toUpperCase(Locale.ROOT);

        return transactions.stream()
            .filter(tx -> {
                String inflowType = classifyAccountType(tx.getInflowAccount());
                String destType = classifyAccountType(tx.getDestinationAccount());
                return requested.equals(inflowType) || requested.equals(destType);
            })
            .collect(Collectors.toList());
    }

    public static String classifyAccountType(String accountNumber) {
        if (accountNumber == null) {
            return "OTHER";
        }
        String an = accountNumber.toUpperCase(Locale.ROOT);
        // First check for embedded loan sub-account markers (LN##_INSURANCE, LN##_MANAGEMENT, etc.)
        if (an.contains("_INSURANCE")) {
            return "INSURANCE_ACCOUNT";
        } else if (an.contains("_MANAGEMENT")) {
            return "MANAGEMENT_ACCOUNT";
        } else if (an.contains("_PENALTY")) {
            return "PENALTY_ACCOUNT";
        } else if (an.contains("_INTEREST")) {
            return "INTEREST_ACCOUNT";
        } else if (an.contains("_SEARCH")) {
            return "SEARCH_ACCOUNT";
        } else if (an.contains("_LOAN")) {
            return "LOAN_ACCOUNT";
        }

        if (an.startsWith("ML")) {
            return "MASTER_LOAN_ACCOUNT";
        } else if (an.startsWith("MP")) {
            return "MASTER_PENALTY_ACCOUNT";
        } else if (an.startsWith("MM")) {
            return "MASTER_MANAGEMENT_ACCOUNT";
        } else if (an.startsWith("MI")) {
            return "MASTER_INSURANCE_ACCOUNT";
        } else if (an.startsWith("MINT")) {
            return "MASTER_INTEREST_ACCOUNT";
        } else if (an.startsWith("LN")) {
            return "LOAN_ACCOUNT";
        } else if (an.startsWith("PEN")) {
            return "PENALTY_ACCOUNT";
        } else if (an.startsWith("MAN")) {
            return "MANAGEMENT_ACCOUNT";
        } else if (an.startsWith("INS")) {
            return "INSURANCE_ACCOUNT";
        } else if (an.startsWith("INT")) {
            return "INTEREST_ACCOUNT";
        } else if (an.startsWith("SRCH")) {
            return "SEARCH_ACCOUNT";
        } else if (an.startsWith("COMMERCIAL") || an.startsWith("CA")) {
            return "COMMERCIAL";
        } else {
            return "OTHER";
        }
    }

    /**
     * Filter transactions by entry type: accepts "D", "C", "DEBIT", "CREDIT" (case-insensitive).
     */
    public static List<TransactionLedger> filterTransactionsByEntryType(List<TransactionLedger> transactions, String entryType) {
        if (entryType == null || entryType.isBlank()) return transactions;
        String req = entryType.trim().toUpperCase(Locale.ROOT);
        if (req.equals("DEBIT")) req = "D";
        if (req.equals("CREDIT")) req = "C";

        final String finalReq = req;
        if (!finalReq.equals("D") && !finalReq.equals("C")) return transactions;

        return transactions.stream()
            .filter(tx -> finalReq.equalsIgnoreCase(tx.getParticularType()))
            .collect(Collectors.toList());
    }

    /**
     * Compute total debits and credits for a given list of transactions and a simple balanced flag/discrepancy.
     */
    public static Map<String, Object> computeDebitCreditSums(List<TransactionLedger> transactions) {
        BigDecimal totalDebits = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;

        for (TransactionLedger tx : transactions) {
            if ("D".equalsIgnoreCase(tx.getParticularType())) {
                totalDebits = totalDebits.add(tx.getAmount());
            } else if ("C".equalsIgnoreCase(tx.getParticularType())) {
                totalCredits = totalCredits.add(tx.getAmount());
            }
        }

        Map<String, Object> out = new HashMap<>();
        out.put("totalDebits", totalDebits);
        out.put("totalCredits", totalCredits);
        out.put("isBalanced", totalDebits.compareTo(totalCredits) == 0);
        out.put("discrepancy", totalDebits.subtract(totalCredits));
        return out;
    }
}


