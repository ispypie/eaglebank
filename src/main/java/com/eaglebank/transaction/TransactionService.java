package com.eaglebank.transaction;

import com.eaglebank.account.AccountRepository;
import com.eaglebank.account.AccountService;
import com.eaglebank.transaction.api.CreateTransactionRequest;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionService {
    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final AccountService accountService;
    private final Clock clock;

    public TransactionService(
            TransactionRepository transactionRepository,
            AccountRepository accountRepository,
            AccountService accountService,
            Clock clock) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.accountService = accountService;
        this.clock = clock;
    }

    @Transactional
    public Transaction create(String userId, String accountNumber, CreateTransactionRequest request) {

        var account = accountService.get(userId, accountNumber);
        var now = Instant.now(clock);

        if ("deposit".equals(request.type())) {
            accountRepository.deposit(account.accountNumber(), request.amount(), now);
        } else if ("withdrawal".equals(request.type())) {
            var withdrawn = accountRepository.withdraw(account.accountNumber(), request.amount(), now);

            if (!withdrawn) {
                log.atWarn()
                        .addKeyValue("userId", userId)
                        .addKeyValue("accountNumberSuffix", accountNumberSuffix(account.accountNumber()))
                        .addKeyValue("transactionType", request.type())
                        .addKeyValue("amount", request.amount())
                        .addKeyValue("currency", request.currency())
                        .log("Transaction rejected due to insufficient funds");
                throw new InsufficientFundsException();
            }
        }

        var transaction = new Transaction(
                "tan-" + UUID.randomUUID().toString().replace("-", ""),
                account.accountNumber(),
                userId,
                request.amount(),
                request.currency(),
                request.type(),
                request.reference(),
                now);

        transactionRepository.save(transaction);

        log.atInfo()
                .addKeyValue("transactionId", transaction.id())
                .addKeyValue("userId", userId)
                .addKeyValue("accountNumberSuffix", accountNumberSuffix(account.accountNumber()))
                .addKeyValue("transactionType", transaction.type())
                .addKeyValue("amount", transaction.amount())
                .addKeyValue("currency", transaction.currency())
                .log("Transaction created");

        return transaction;
    }

    private String accountNumberSuffix(String accountNumber) {
        return accountNumber.substring(Math.max(0, accountNumber.length() - 4));
    }

    public List<Transaction> list(String userId, String accountNumber) {

        accountService.get(userId, accountNumber);

        return transactionRepository.findByAccountNumber(accountNumber);
    }

    public Transaction get(String userId, String accountNumber, String transactionId) {

        accountService.get(userId, accountNumber);

        var transaction = transactionRepository.findById(transactionId).orElseThrow(TransactionNotFoundException::new);

        if (!transaction.accountNumber().equals(accountNumber)) {
            throw new TransactionNotFoundException();
        }

        return transaction;
    }
}
