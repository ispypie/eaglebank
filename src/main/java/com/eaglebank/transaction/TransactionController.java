package com.eaglebank.transaction;

import com.eaglebank.transaction.api.CreateTransactionRequest;
import com.eaglebank.transaction.api.ListTransactionsResponse;
import com.eaglebank.transaction.api.TransactionResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/accounts/{accountNumber}/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> create(
            @PathVariable String accountNumber,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateTransactionRequest request,
            Authentication authentication) {

        var result = transactionService.create(authentication.getName(), accountNumber, idempotencyKey, request);

        var response = ResponseEntity.status(HttpStatus.CREATED);
        if (result.replayed()) {
            response.header("Idempotency-Replayed", "true");
        }

        return response.body(TransactionResponse.from(result.transaction()));
    }

    @GetMapping
    public ListTransactionsResponse list(@PathVariable String accountNumber, Authentication authentication) {

        var transactions = transactionService.list(authentication.getName(), accountNumber);

        return new ListTransactionsResponse(
                transactions.stream().map(TransactionResponse::from).toList());
    }

    @GetMapping("/{transactionId}")
    public TransactionResponse get(
            @PathVariable String accountNumber, @PathVariable String transactionId, Authentication authentication) {

        return TransactionResponse.from(transactionService.get(authentication.getName(), accountNumber, transactionId));
    }
}
