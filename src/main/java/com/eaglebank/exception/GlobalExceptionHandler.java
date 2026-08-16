package com.eaglebank.exception;

import com.eaglebank.account.AccountAccessDeniedException;
import com.eaglebank.account.AccountNotFoundException;
import com.eaglebank.auth.InvalidCredentialsException;
import com.eaglebank.user.UserAlreadyExistsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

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
}
