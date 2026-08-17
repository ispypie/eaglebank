package com.eaglebank.exception;

import com.eaglebank.account.AccountAccessDeniedException;
import com.eaglebank.account.AccountNotFoundException;
import com.eaglebank.account.AccountNumberGenerationException;
import com.eaglebank.auth.InvalidCredentialsException;
import com.eaglebank.transaction.IdempotencyKeyInvalidException;
import com.eaglebank.transaction.IdempotencyKeyReusedException;
import com.eaglebank.transaction.InsufficientFundsException;
import com.eaglebank.transaction.TransactionNotFoundException;
import com.eaglebank.user.UserAccessDeniedException;
import com.eaglebank.user.UserAlreadyExistsException;
import com.eaglebank.user.UserHasAccountsException;
import com.eaglebank.user.UserNotFoundException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation() {
        var problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Invalid request");
        problem.setDetail("One or more request fields failed validation.");
        problem.setProperty("code", "VALIDATION_ERROR");

        return problem;
    }

    @ExceptionHandler(IdempotencyKeyInvalidException.class)
    ProblemDetail handleInvalidIdempotencyKey() {
        var problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Invalid idempotency key");
        problem.setDetail("Idempotency-Key must contain between 1 and 255 non-blank characters.");
        problem.setProperty("code", "INVALID_IDEMPOTENCY_KEY");

        return problem;
    }

    @ExceptionHandler(IdempotencyKeyReusedException.class)
    ProblemDetail handleIdempotencyKeyReused() {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Idempotency key reused");
        problem.setDetail("The idempotency key has already been used for a different transaction request.");
        problem.setProperty("code", "IDEMPOTENCY_KEY_REUSED");

        return problem;
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    ProblemDetail handleUserAlreadyExists(UserAlreadyExistsException exception) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("User already exists");
        problem.setDetail(exception.getMessage());
        problem.setProperty("code", "USER_ALREADY_EXISTS");

        return problem;
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ProblemDetail handleInvalidCredentials(InvalidCredentialsException exception) {
        var problem = ProblemDetail.forStatus(HttpStatus.UNAUTHORIZED);
        problem.setTitle("Unauthorized");
        problem.setDetail(exception.getMessage());
        problem.setProperty("code", "INVALID_CREDENTIALS");

        return problem;
    }

    @ExceptionHandler(AccountNotFoundException.class)
    ProblemDetail handleAccountNotFound() {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Account not found");
        problem.setDetail("The bank account could not be found.");
        problem.setProperty("code", "ACCOUNT_NOT_FOUND");

        return problem;
    }

    @ExceptionHandler(AccountAccessDeniedException.class)
    ProblemDetail handleAccountAccessDenied() {
        var problem = ProblemDetail.forStatus(HttpStatus.FORBIDDEN);
        problem.setTitle("Forbidden");
        problem.setDetail("You do not have permission to access this bank account.");
        problem.setProperty("code", "ACCOUNT_ACCESS_DENIED");

        return problem;
    }

    @ExceptionHandler(InsufficientFundsException.class)
    ProblemDetail handleInsufficientFunds() {
        var problem = ProblemDetail.forStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        problem.setTitle("Insufficient funds");
        problem.setDetail("The account has insufficient funds for this transaction.");
        problem.setProperty("code", "INSUFFICIENT_FUNDS");

        return problem;
    }

    @ExceptionHandler(TransactionNotFoundException.class)
    ProblemDetail handleTransactionNotFound() {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Transaction not found");
        problem.setDetail("The transaction could not be found.");
        problem.setProperty("code", "TRANSACTION_NOT_FOUND");

        return problem;
    }

    @ExceptionHandler(UserNotFoundException.class)
    ProblemDetail handleUserNotFound() {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("User not found");
        problem.setDetail("The user could not be found.");
        problem.setProperty("code", "USER_NOT_FOUND");

        return problem;
    }

    @ExceptionHandler(UserAccessDeniedException.class)
    ProblemDetail handleUserAccessDenied() {
        var problem = ProblemDetail.forStatus(HttpStatus.FORBIDDEN);
        problem.setTitle("Forbidden");
        problem.setDetail("You are not allowed to access this user.");
        problem.setProperty("code", "USER_ACCESS_DENIED");

        return problem;
    }

    @ExceptionHandler(UserHasAccountsException.class)
    ProblemDetail handleUserHasAccounts() {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("User has bank accounts");
        problem.setDetail("A user cannot be deleted while they are associated with a bank account.");
        problem.setProperty("code", "USER_HAS_ACCOUNTS");

        return problem;
    }

    @ExceptionHandler(AccountNumberGenerationException.class)
    ProblemDetail handleAccountNumberGeneration() {
        var problem = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        problem.setTitle("Account number generation failed");
        problem.setDetail("A unique account number could not be allocated.");
        problem.setProperty("code", "ACCOUNT_NUMBER_GENERATION_FAILED");

        return problem;
    }

    @ExceptionHandler(DataAccessException.class)
    ProblemDetail handleDataAccess() {
        var problem = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        problem.setTitle("Database operation failed");
        problem.setDetail("The request could not be completed due to a database error.");
        problem.setProperty("code", "DATABASE_ERROR");

        return problem;
    }
}
