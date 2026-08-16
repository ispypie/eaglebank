package com.eaglebank.test.helpers;

import com.eaglebank.account.BankAccount;
import com.eaglebank.account.api.CreateBankAccountRequest;
import java.math.BigDecimal;
import java.time.Instant;

public final class TestAccounts {

    private TestAccounts() {}

    public static final class Personal {

        private Personal() {}

        public static BankAccount account() {
            var now = Instant.parse("2026-08-16T08:00:00Z");

            return new BankAccount(
                    "01234567",
                    TestUsers.John.user().id(),
                    "10-10-10",
                    "Personal Bank Account",
                    "personal",
                    new BigDecimal("0.00"),
                    "GBP",
                    now,
                    now);
        }

        public static CreateBankAccountRequest createRequest() {
            return new CreateBankAccountRequest("Personal Bank Account", "personal");
        }
    }
}
