package com.eaglebank.account;

import com.eaglebank.account.api.CreateBankAccountRequest;
import com.eaglebank.account.api.UpdateBankAccountRequest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final Clock clock;

    public AccountService(AccountRepository accountRepository, Clock clock) {
        this.accountRepository = accountRepository;
        this.clock = clock;
    }

    public BankAccount create(String userId, CreateBankAccountRequest request) {
        var now = Instant.now(clock);

        for (int attempt = 0; attempt < 3; attempt++) {
            var account = new BankAccount(
                    generateAccountNumber(),
                    userId,
                    "10-10-10",
                    request.name(),
                    request.accountType(),
                    new BigDecimal("0.00"),
                    "GBP",
                    now,
                    now);

            try {
                accountRepository.save(account);
                return account;
            } catch (DuplicateKeyException exception) {
                // Retry with a new account number.
            }
        }

        throw new AccountNumberGenerationException();
    }

    public List<BankAccount> list(String userId) {
        return accountRepository.findByUserId(userId);
    }

    public BankAccount get(String userId, String accountNumber) {
        var account = accountRepository.findByAccountNumber(accountNumber).orElseThrow(AccountNotFoundException::new);

        if (!account.userId().equals(userId)) {
            throw new AccountAccessDeniedException();
        }

        return account;
    }

    public BankAccount update(String userId, String accountNumber, UpdateBankAccountRequest request) {
        var account = get(userId, accountNumber);
        var now = Instant.now(clock);

        var updatedAccount = new BankAccount(
                account.accountNumber(),
                account.userId(),
                account.sortCode(),
                request.name() != null ? request.name() : account.name(),
                request.accountType() != null ? request.accountType() : account.accountType(),
                account.balance(),
                account.currency(),
                account.createdTimestamp(),
                now);

        accountRepository.update(updatedAccount);

        return updatedAccount;
    }

    public void delete(String userId, String accountNumber) {
        var account = get(userId, accountNumber);

        accountRepository.delete(account.accountNumber());
    }

    private String generateAccountNumber() {
        var suffix = ThreadLocalRandom.current().nextInt(1_000_000);

        return "01" + String.format("%06d", suffix);
    }
}
