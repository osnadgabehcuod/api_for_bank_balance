package com.example.demo.controller;

import com.example.demo.model.Account;
import com.example.demo.model.TransactionRecord;
import com.example.demo.dto.TransferRequest;
import com.example.demo.repository.AccountRepository;
import com.example.demo.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.security.core.Authentication;

import java.util.List;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {
    //create a holder for the connection AccountRepository
    private final AccountRepository accountRepository;
    private final AccountService accountService;

    //bring an instance of the accountRepository connection alive
    public AccountController(AccountRepository accountRepository, AccountService accountService){
        //save that connection into this.accountRepository
        this.accountRepository = accountRepository;
        //bring AccountService connection alive as well
        this.accountService = accountService;
    }

    //fetch all accounts in the db
    @GetMapping("/balance")
    //pull out a specific user's account details

    //auth for the account balance pull up
    public ResponseEntity<List<Account>> getMyBalances(Authentication authentication){
        String loggedInUser = authentication.getName();
        return ResponseEntity.ok(accountService.getAccountsForUser(loggedInUser));
    }

//    public List<Account> getAllAccounts(){
//        return accountRepository.findAll();
//    }
    //from postman, get all entries from the user and post them into the db
    @PostMapping
    public Account createAccount(@Valid @RequestBody Account newAccount, Authentication authentication){
        newAccount.setOwnerUsername(authentication.getName());
        //prevent accidental addition of 'id' parameter during account creation
        if (newAccount.getId() != null){
            throw new IllegalArgumentException("Bad request: No need to provide an id!");
        }

        return accountRepository.save(newAccount);
    }
    //create transfer path endpoint
    @PostMapping("/transfer")
    public TransactionRecord transferFunds(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody TransferRequest request, Authentication authentication){
        return accountService.transferFunds(idempotencyKey, request, authentication.getName());
//        return "Transfer was a success! Funds have been transferred accordingly.";
    }

}
