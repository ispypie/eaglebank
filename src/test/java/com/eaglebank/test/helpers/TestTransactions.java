package com.eaglebank.test.helpers;

import com.eaglebank.transaction.Transaction;
import java.math.BigDecimal;
import java.time.Instant;

public final class TestTransactions {

    private TestTransactions() {}

    public static final class Deposit {

        private Deposit() {}

        public static Transaction transaction() {
            return new Transaction(
                    "tan-abc123",
                    TestAccounts.Personal.account().accountNumber(),
                    TestUsers.John.user().id(),
                    new BigDecimal("100.00"),
                    "GBP",
                    "deposit",
                    "Initial deposit",
                    Instant.parse("2026-08-16T14:00:00Z"));
        }
    }
}
