package com.eaglebank.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.eaglebank.IntegrationTest;
import com.eaglebank.test.helpers.TestAccounts;
import com.eaglebank.test.helpers.TestUsers;
import com.eaglebank.user.UserRepository;
import java.math.BigDecimal;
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

    @Test
    void depositsIntoAccount() {
        var user = TestUsers.John.user();
        var account = TestAccounts.Personal.account();

        userRepository.save(user);
        repository.save(account);

        var updatedTimestamp = account.updatedTimestamp().plusSeconds(60);

        repository.deposit(account.accountNumber(), new BigDecimal("100.00"), updatedTimestamp);

        var result = repository.findByAccountNumber(account.accountNumber());

        assertThat(result).hasValueSatisfying(updated -> {
            assertThat(updated.balance()).isEqualByComparingTo("100.00");
            assertThat(updated.updatedTimestamp()).isEqualTo(updatedTimestamp);
        });
    }

    @Test
    void withdrawsFromAccountWhenFundsAreAvailable() {
        var user = TestUsers.John.user();
        var account = TestAccounts.Personal.account();

        userRepository.save(user);
        repository.save(account);

        repository.deposit(account.accountNumber(), new BigDecimal("100.00"), account.updatedTimestamp());

        var withdrawn = repository.withdraw(
                account.accountNumber(),
                new BigDecimal("40.00"),
                account.updatedTimestamp().plusSeconds(60));

        assertThat(withdrawn).isTrue();

        var result = repository.findByAccountNumber(account.accountNumber());

        assertThat(result)
                .hasValueSatisfying(updated -> assertThat(updated.balance()).isEqualByComparingTo("60.00"));
    }

    @Test
    void doesNotWithdrawWhenFundsAreInsufficient() {
        var user = TestUsers.John.user();
        var account = TestAccounts.Personal.account();

        userRepository.save(user);
        repository.save(account);

        var withdrawn =
                repository.withdraw(account.accountNumber(), new BigDecimal("100.00"), account.updatedTimestamp());

        assertThat(withdrawn).isFalse();

        var result = repository.findByAccountNumber(account.accountNumber());

        assertThat(result)
                .hasValueSatisfying(updated -> assertThat(updated.balance()).isEqualByComparingTo("0.00"));
    }
}
