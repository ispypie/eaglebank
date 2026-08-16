package com.eaglebank.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.eaglebank.IntegrationTest;
import com.eaglebank.test.helpers.TestAccounts;
import com.eaglebank.test.helpers.TestUsers;
import com.eaglebank.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class AccountRepositoryIT extends IntegrationTest {

    @Autowired
    private AccountRepository repository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void savesAndRetrievesAccount() {
        var user = TestUsers.John.user();
        var account = TestAccounts.Personal.account();

        userRepository.save(user);
        repository.save(account);

        var result = repository.findByAccountNumber(account.accountNumber());

        assertThat(result).hasValue(account);
    }

    @Test
    void findsAccountsByUserId() {
        var user = TestUsers.John.user();
        var account = TestAccounts.Personal.account();

        userRepository.save(user);
        repository.save(account);

        var result = repository.findByUserId(user.id());

        assertThat(result).containsExactly(account);
    }

    @Test
    void updatesAccount() {
        var user = TestUsers.John.user();
        var account = TestAccounts.Personal.account();

        userRepository.save(user);
        repository.save(account);

        var updatedAccount = new BankAccount(
                account.accountNumber(),
                account.userId(),
                account.sortCode(),
                "Holiday Account",
                account.accountType(),
                account.balance(),
                account.currency(),
                account.createdTimestamp(),
                account.updatedTimestamp().plusSeconds(60));

        repository.update(updatedAccount);

        var result = repository.findByAccountNumber(account.accountNumber());

        assertThat(result).hasValue(updatedAccount);
    }

    @Test
    void deletesAccount() {
        var user = TestUsers.John.user();
        var account = TestAccounts.Personal.account();

        userRepository.save(user);
        repository.save(account);

        repository.delete(account.accountNumber());

        assertThat(repository.findByAccountNumber(account.accountNumber())).isEmpty();
    }
}
