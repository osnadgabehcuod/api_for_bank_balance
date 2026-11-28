package com.example.demo;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AccountService {
    private final AccountRepository accountRepository;
    private final TransactionRecordRepository transactionRecordRepository;

    public AccountService(AccountRepository accountRepository, TransactionRecordRepository transactionRecordRepository){
        this.accountRepository = accountRepository;
        this.transactionRecordRepository = transactionRecordRepository;
    }

    @Transactional
    public TransactionRecord transferFunds(String idempotencyKey, TransferRequest request, String authenticatedUsername){
        if (idempotencyKey == null || idempotencyKey.isBlank()){
            throw new IllegalArgumentException("Idempotency key header is required!");
        }

        if(request.getAmount() == null || request.getAmount() <=0 ){
            throw new IllegalArgumentException(
                    "Transfer amount must be greater than zero!"
            );
        }

        //to not replicate the same request again
        Optional<TransactionRecord> alreadyExistingTransactionRequest = transactionRecordRepository.findByIdempotencyKey(idempotencyKey);
        if (alreadyExistingTransactionRequest.isPresent()){
            return alreadyExistingTransactionRequest.get();
        }

        Long SourceAccountId = request.getSourceAccountId();
        Long TargetAccountId = request.getTargetAccountId();

        if (SourceAccountId.equals(TargetAccountId)){
            throw new IllegalArgumentException("Cannot Transfer funds to same account number!");
        }
        //Idempotency: locking rows in ascending order
        Long firstLockId = Math.min(SourceAccountId, TargetAccountId);
        Long secondLockId = Math.max(SourceAccountId, TargetAccountId);

        Account firstLocked =accountRepository.findIdWhileLocking(firstLockId)
                .orElseThrow(() -> new IllegalArgumentException("Account" + firstLockId + "not found!"));
        Account secondLocked = accountRepository.findIdWhileLocking(secondLockId)
                .orElseThrow(() -> new IllegalArgumentException("Account" + secondLockId + "not found!"));

        //return the locked ids back to their intial source and target
        Account source = SourceAccountId.equals(firstLockId) ? firstLocked : secondLocked;
        Account target = TargetAccountId.equals(firstLockId) ? firstLocked : secondLocked;

            //does the user who just logged in actually own the source account
        if (!source.getOwnerUsername().equals(authenticatedUsername)){
            throw new IllegalArgumentException("Unauthorized: You don not own this account!");
        }


        //Fetch sender account details from db

        if (source.getAccountBalance() < request.getAmount()){
            throw new IllegalArgumentException("Insufficient funds for this transaction!");
        }

        if (!source.getCurrency().equals(target.getCurrency())){
            throw new IllegalArgumentException("Currency mismatch! Choose similar currency. i.e. CAD - CAD or USD - USD");
        }
    //Banking Math logic
        target.setAccountBalance(target.getAccountBalance() + request.getAmount());
        source.setAccountBalance(source.getAccountBalance() - request.getAmount());

        accountRepository.save(source);
        accountRepository.save(target);

        //save immutable transaction receipt
        TransactionRecord record = new TransactionRecord(idempotencyKey, SourceAccountId,TargetAccountId,request.getAmount(), "COMPLETED");
        return transactionRecordRepository.save(record);
    }
}