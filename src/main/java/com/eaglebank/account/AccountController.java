package com.eaglebank.account;

import com.eaglebank.account.api.BankAccountResponse;
import com.eaglebank.account.api.CreateBankAccountRequest;
import com.eaglebank.account.api.ListBankAccountsResponse;
import com.eaglebank.account.api.UpdateBankAccountRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BankAccountResponse create(
            @Valid @RequestBody CreateBankAccountRequest request, Authentication authentication) {

        var account = accountService.create(authentication.getName(), request);

        return BankAccountResponse.from(account);
    }

    @GetMapping
    public ListBankAccountsResponse list(Authentication authentication) {
        var accounts = accountService.list(authentication.getName());

        return new ListBankAccountsResponse(
                accounts.stream().map(BankAccountResponse::from).toList());
    }

    @GetMapping("/{accountNumber}")
    public BankAccountResponse get(@PathVariable String accountNumber, Authentication authentication) {

        return BankAccountResponse.from(accountService.get(authentication.getName(), accountNumber));
    }

    @PatchMapping("/{accountNumber}")
    public BankAccountResponse update(
            @PathVariable String accountNumber,
            @Valid @RequestBody UpdateBankAccountRequest request,
            Authentication authentication) {

        var account = accountService.update(authentication.getName(), accountNumber, request);

        return BankAccountResponse.from(account);
    }

    @DeleteMapping("/{accountNumber}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String accountNumber, Authentication authentication) {

        accountService.delete(authentication.getName(), accountNumber);
    }
}
