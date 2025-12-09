package com.example.authentication.model;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transaction_ledgers")
@Data
public class TransactionLedger {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String particulars; // Name of the Particulars/Transfer Narration

    @Column(nullable = false)
    private String inflowAccount; // Where it's coming from

    @Column(nullable = false)
    private String destinationAccount; // Where it's going to

    @Column(nullable = false)
    private String particularType; // D (Debit) or C (Credit)

    @Column(nullable = false)
    private LocalDateTime transactionDate;

    @Column(nullable = false)
    private String accountName; // Name of The Account

    @Column(nullable = false)
    private BigDecimal amount; // Amount in Naira and Kobo

    @Column(nullable = false)
    private String loanAccountNumber; // Reference to loan account

    // All table must contain date of transaction, amount, sender account, 
    // destination account, particulars etc - AS SPECIFIED
}