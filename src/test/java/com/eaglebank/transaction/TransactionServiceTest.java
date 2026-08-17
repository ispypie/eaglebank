package com.eaglebank.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.eaglebank.account.AccountRepository;
import com.eaglebank.account.AccountService;
import com.eaglebank.test.helpers.TestAccounts;
import com.eaglebank.transaction.api.CreateTransactionRequest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    private final Instant now = Instant.parse("2026-08-16T08:00:00Z");

    @Mock
    AccountRepository accountRepository;

    @Mock
    TransactionRepository transactionRepository;

    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        var clock = Clock.fixed(now, ZoneOffset.UTC);
        var accountService = new AccountService(accountRepository, clock);

        transactionService = new TransactionService(transactionRepository, accountRepository, accountService, clock);
    }

    @Test
    void createsDeposit() {
        var account = TestAccounts.Personal.account();

        when(accountRepository.findByAccountNumber(account.accountNumber())).thenReturn(Optional.of(account));

        var request = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "deposit", "Initial deposit");

        var result = transactionService.create(account.userId(), account.accountNumber(), "deposit-key", request);
        var transaction = result.transaction();

        verify(accountRepository).deposit(account.accountNumber(), new BigDecimal("100.00"), now);

        verify(transactionRepository).save(eq(transaction), eq("deposit-key"), anyString());

        assertThat(transaction.id()).startsWith("tan-");
        assertThat(transaction.accountNumber()).isEqualTo(account.accountNumber());
        assertThat(transaction.userId()).isEqualTo(account.userId());
        assertThat(transaction.amount()).isEqualByComparingTo("100.00");
        assertThat(transaction.currency()).isEqualTo("GBP");
        assertThat(transaction.type()).isEqualTo("deposit");
        assertThat(transaction.reference()).isEqualTo("Initial deposit");
        assertThat(transaction.createdTimestamp()).isEqualTo(now);
    }

    @Test
    void createsWithdrawal() {
        var account = TestAccounts.Personal.account();

        when(accountRepository.findByAccountNumber(account.accountNumber())).thenReturn(Optional.of(account));

        when(accountRepository.withdraw(account.accountNumber(), new BigDecimal("50.00"), now))
                .thenReturn(true);

        var request = new CreateTransactionRequest(new BigDecimal("50.00"), "GBP", "withdrawal", "Cash withdrawal");

        var result = transactionService.create(account.userId(), account.accountNumber(), "withdrawal-key", request);
        var transaction = result.transaction();

        verify(accountRepository).withdraw(account.accountNumber(), new BigDecimal("50.00"), now);

        verify(transactionRepository).save(eq(transaction), eq("withdrawal-key"), anyString());

        assertThat(transaction.type()).isEqualTo("withdrawal");
        assertThat(transaction.amount()).isEqualByComparingTo("50.00");
        assertThat(transaction.createdTimestamp()).isEqualTo(now);
    }

    @Test
    void rejectsWithdrawalWithInsufficientFunds() {
        var account = TestAccounts.Personal.account();

        when(accountRepository.findByAccountNumber(account.accountNumber())).thenReturn(Optional.of(account));

        when(accountRepository.withdraw(account.accountNumber(), new BigDecimal("100.00"), now))
                .thenReturn(false);

        var request = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "withdrawal", "Cash withdrawal");

        assertThatThrownBy(() ->
                        transactionService.create(account.userId(), account.accountNumber(), "withdrawal-key", request))
                .isInstanceOf(InsufficientFundsException.class);

        verify(transactionRepository, never()).save(any(Transaction.class), anyString(), anyString());
    }
}
