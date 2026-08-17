package com.eaglebank.transaction;

import static org.assertj.core.api.Assertions.assertThat;

import com.eaglebank.IntegrationTest;
import com.eaglebank.account.AccountRepository;
import com.eaglebank.test.helpers.TestAccounts;
import com.eaglebank.test.helpers.TestTransactions;
import com.eaglebank.test.helpers.TestUsers;
import com.eaglebank.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class TransactionRepositoryIT extends IntegrationTest {

    @Autowired
    private TransactionRepository repository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Test
    void savesAndRetrievesTransaction() {
        var user = TestUsers.John.user();
        var account = TestAccounts.Personal.account();
        var transaction = TestTransactions.Deposit.transaction();

        userRepository.save(user);
        accountRepository.save(account);
        repository.save(transaction, "deposit-key", "a".repeat(64));

        var result = repository.findById(transaction.id());

        assertThat(result).hasValue(transaction);
    }

    @Test
    void findsTransactionsByAccountNumber() {
        var user = TestUsers.John.user();
        var account = TestAccounts.Personal.account();
        var transaction = TestTransactions.Deposit.transaction();

        userRepository.save(user);
        accountRepository.save(account);
        repository.save(transaction, "deposit-key", "a".repeat(64));

        var result = repository.findByAccountNumber(account.accountNumber());

        assertThat(result).containsExactly(transaction);
    }
}
