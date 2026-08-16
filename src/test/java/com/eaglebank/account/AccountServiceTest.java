package com.eaglebank.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.eaglebank.account.api.CreateBankAccountRequest;
import com.eaglebank.account.api.UpdateBankAccountRequest;
import com.eaglebank.test.helpers.TestAccounts;
import com.eaglebank.test.helpers.TestUsers;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Test
    void createsAccount() {
        var now = Instant.parse("2026-08-16T08:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new AccountService(accountRepository, clock);

        var request = new CreateBankAccountRequest("Personal Bank Account", "personal");

        var account = service.create("usr-123", request);

        var captor = ArgumentCaptor.forClass(BankAccount.class);
        verify(accountRepository).save(captor.capture());

        var savedAccount = captor.getValue();

        assertThat(savedAccount.accountNumber()).matches("^01\\d{6}$");
        assertThat(savedAccount.userId()).isEqualTo("usr-123");
        assertThat(savedAccount.sortCode()).isEqualTo("10-10-10");
        assertThat(savedAccount.name()).isEqualTo(request.name());
        assertThat(savedAccount.accountType()).isEqualTo("personal");
        assertThat(savedAccount.balance()).isEqualByComparingTo("0.00");
        assertThat(savedAccount.currency()).isEqualTo("GBP");
        assertThat(savedAccount.createdTimestamp()).isEqualTo(now);
        assertThat(savedAccount.updatedTimestamp()).isEqualTo(now);

        assertThat(account).isEqualTo(savedAccount);
    }

    @Test
    void retriesOnDuplicateAccountNumber() {
        var now = Instant.parse("2026-08-16T08:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new AccountService(accountRepository, clock);

        var request = TestAccounts.Personal.createRequest();

        doThrow(new DuplicateKeyException("duplicate account number"))
                .doNothing()
                .when(accountRepository)
                .save(any(BankAccount.class));

        var account = service.create(TestUsers.John.user().id(), request);

        var captor = ArgumentCaptor.forClass(BankAccount.class);

        verify(accountRepository, times(2)).save(captor.capture());

        var attempts = captor.getAllValues();

        assertThat(attempts).hasSize(2);
        assertThat(attempts.get(0).accountNumber()).matches("^01\\d{6}$");
        assertThat(attempts.get(1).accountNumber()).matches("^01\\d{6}$");

        assertThat(account).isEqualTo(attempts.get(1));
    }

    @Test
    void failsWhenDuplicateAccountNumberHandlingExhausted() {
        var now = Instant.parse("2026-08-16T08:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new AccountService(accountRepository, clock);

        doThrow(new DuplicateKeyException("duplicate account number"))
                .when(accountRepository)
                .save(any(BankAccount.class));

        assertThatThrownBy(() -> service.create(TestUsers.John.user().id(), TestAccounts.Personal.createRequest()))
                .isInstanceOf(AccountNumberGenerationException.class);

        verify(accountRepository, times(3)).save(any(BankAccount.class));
    }

    @Test
    void getsAccountForUser() {
        var now = Instant.parse("2026-08-16T08:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new AccountService(accountRepository, clock);

        var account = TestAccounts.Personal.account();

        when(accountRepository.findByAccountNumber(account.accountNumber())).thenReturn(Optional.of(account));

        var result = service.get(account.userId(), account.accountNumber());

        assertThat(result).isEqualTo(account);
    }

    @Test
    void rejectsAccountNotFound() {
        var now = Instant.parse("2026-08-16T08:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new AccountService(accountRepository, clock);

        when(accountRepository.findByAccountNumber("01234567")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get("usr-123", "01234567")).isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void rejectsAccountOwnedByAnotherUser() {
        var now = Instant.parse("2026-08-16T08:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new AccountService(accountRepository, clock);

        var account = TestAccounts.Personal.account();

        when(accountRepository.findByAccountNumber(account.accountNumber())).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> service.get("usr-someone-else", account.accountNumber()))
                .isInstanceOf(AccountAccessDeniedException.class);
    }

    @Test
    void updatesAccount() {
        var now = Instant.parse("2026-08-16T08:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new AccountService(accountRepository, clock);

        var account = TestAccounts.Personal.account();

        when(accountRepository.findByAccountNumber(account.accountNumber())).thenReturn(Optional.of(account));

        var request = new UpdateBankAccountRequest("Holiday Account", "personal");

        var result = service.update(account.userId(), account.accountNumber(), request);

        var captor = ArgumentCaptor.forClass(BankAccount.class);
        verify(accountRepository).update(captor.capture());

        var updated = captor.getValue();

        assertThat(updated.accountNumber()).isEqualTo(account.accountNumber());
        assertThat(updated.userId()).isEqualTo(account.userId());
        assertThat(updated.name()).isEqualTo("Holiday Account");
        assertThat(updated.accountType()).isEqualTo("personal");
        assertThat(updated.balance()).isEqualByComparingTo(account.balance());
        assertThat(updated.createdTimestamp()).isEqualTo(account.createdTimestamp());
        assertThat(updated.updatedTimestamp()).isEqualTo(Instant.parse("2026-08-16T08:00:00Z"));

        assertThat(result).isEqualTo(updated);
    }

    @Test
    void deletesAccount() {
        var now = Instant.parse("2026-08-16T08:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new AccountService(accountRepository, clock);

        var account = TestAccounts.Personal.account();

        when(accountRepository.findByAccountNumber(account.accountNumber())).thenReturn(Optional.of(account));

        service.delete(account.userId(), account.accountNumber());

        verify(accountRepository).delete(account.accountNumber());
    }
}
