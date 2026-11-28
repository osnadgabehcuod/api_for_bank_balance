package com.example.demo;

import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

   @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArguments(IllegalArgumentException sample){
       //Problem details is the standard used for banks
       ProblemDetail problemOne = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, sample.getMessage());
       problemOne.setTitle("Transaction Rejected!");
       problemOne.setType(URI.create("https://bank.local"));
       problemOne.setProperty("timestamp", Instant.now());
       return problemOne;
   }
   //To catch whenever an id is manually added during an account creation
   @ExceptionHandler(InvalidDataAccessApiUsageException.class)
    public ProblemDetail handleAddIdError(InvalidDataAccessApiUsageException sample){
       ProblemDetail problemTwo = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "No need to provide an id initially! It is generated automatically.");

       problemTwo.setTitle("Invalid Accout Creation!");
       problemTwo.setType(URI.create("https://bank.local"));
       problemTwo.setProperty("timestamp", Instant.now());
       return problemTwo;
   }

   //Catch any @Valid input errors due to human error
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidErrors (MethodArgumentNotValidException sample) {
        Map<String, String> fieldErrors = new HashMap<>();
        sample.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.put(error.getField(), error.getDefaultMessage())
        );

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Input Validation failed");
        problem.setTitle("Invalid Request Data");
        problem.setProperty("errors", fieldErrors);
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}