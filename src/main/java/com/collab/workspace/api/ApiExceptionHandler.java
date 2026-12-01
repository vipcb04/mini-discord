package com.collab.workspace.api;

import com.collab.shared.kernel.BaseException;
import com.collab.workspace.application.EmailAlreadyRegisteredException;
import com.collab.workspace.application.ForbiddenOperationException;
import com.collab.workspace.application.AlreadyServerMemberException;
import com.collab.workspace.application.InviteNotFoundException;
import com.collab.workspace.application.InvalidCredentialsException;
import com.collab.workspace.application.InvalidTokenException;
import com.collab.workspace.application.UserNotFoundException;
import com.collab.workspace.application.WorkspaceResourceNotFoundException;
import com.collab.workspace.domain.invite.InviteCodeGenerationException;
import com.collab.workspace.domain.invite.InviteExhaustedException;
import com.collab.workspace.domain.invite.InviteExpiredException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(BaseException.class)
    public ProblemDetail handleBaseException(BaseException exception) {
        HttpStatus status = statusFor(exception);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
        problem.setTitle(status.getReasonPhrase());
        problem.setType(URI.create("about:blank"));
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .findFirst()
                .orElse("Request validation failed");
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setTitle(HttpStatus.BAD_REQUEST.getReasonPhrase());
        return problem;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        problem.setTitle(HttpStatus.BAD_REQUEST.getReasonPhrase());
        return problem;
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(ObjectOptimisticLockingFailureException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "The resource was changed by another request; retry the operation"
        );
        problem.setTitle(HttpStatus.CONFLICT.getReasonPhrase());
        return problem;
    }

    private HttpStatus statusFor(BaseException exception) {
        if (exception instanceof EmailAlreadyRegisteredException) {
            return HttpStatus.CONFLICT;
        }
        if (exception instanceof InvalidCredentialsException || exception instanceof InvalidTokenException) {
            return HttpStatus.UNAUTHORIZED;
        }
        if (exception instanceof ForbiddenOperationException) {
            return HttpStatus.FORBIDDEN;
        }
        if (exception instanceof InviteNotFoundException
                || exception instanceof UserNotFoundException
                || exception instanceof WorkspaceResourceNotFoundException) {
            return HttpStatus.NOT_FOUND;
        }
        if (exception instanceof AlreadyServerMemberException) {
            return HttpStatus.CONFLICT;
        }
        if (exception instanceof InviteExpiredException || exception instanceof InviteExhaustedException) {
            return HttpStatus.GONE;
        }
        if (exception instanceof InviteCodeGenerationException) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        return HttpStatus.BAD_REQUEST;
    }
}
