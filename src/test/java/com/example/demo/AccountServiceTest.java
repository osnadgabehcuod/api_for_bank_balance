package com.example.demo;

import com.example.demo.dto.TransferCompletedEvent;
import com.example.demo.dto.TransferRequest;
import com.example.demo.model.Account;
import com.example.demo.model.TransactionRecord;
import com.example.demo.repository.AccountRepository;
import com.example.demo.repository.TransactionRecordRepository;
import com.example.demo.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest{

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRecordRepository transactionRecordRepository;

    @Mock
    private KafkaTemplate<String, TransferCompletedEvent> kafkaTemplate;

    @InjectMocks
    private AccountService accountService;

    private Account alexAccount;
    private Account richieAccount;

    @BeforeEach
    void setUp(){
        alexAccount = new Account("EQ-001-CAD", new Double("1500.00"), "CAD");
        alexAccount.setOwnerUsername("alex");

        richieAccount = new Account("TD-01-CAD", new Double("500.00"), "CAD");
        richieAccount.setOwnerUsername("richie");
    }

    @Test
    void transferFunds_Success(){
        TransferRequest request = new TransferRequest(1L, 2L, new Double("500.00"));
        when(transactionRecordRepository.findByIdempotencyKey("trx-001")).thenReturn(Optional.empty());
        when(accountRepository.findIdWhileLocking(1L)).thenReturn(Optional.of(alexAccount));
        when(accountRepository.findIdWhileLocking(2L)).thenReturn(Optional.of(richieAccount));
        when(transactionRecordRepository.save(any(TransactionRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionRecord result = accountService.transferFunds("trx-001", request, "alex");

        assertEquals("COMPLETED", result.getStatus());
        assertEquals(new Double("1000.00"), alexAccount.getAccountBalance());
        assertEquals(new Double("1000.00"), richieAccount.getAccountBalance());
        verify(kafkaTemplate, times(1)).send(eq("transfer-events"), eq("trx-001"), any(TransferCompletedEvent.class));

    }

    @Test
    void transferFunds_ThrowsWhenInsufficientFunds(){
        TransferRequest request = new TransferRequest(1L, 2L, new Double("5000.00"));

        when(transactionRecordRepository.findByIdempotencyKey("trx-002")).thenReturn(Optional.empty());
        when(accountRepository.findIdWhileLocking(1L)).thenReturn(Optional.of(alexAccount));
        when(accountRepository.findIdWhileLocking(2L)).thenReturn(Optional.of(richieAccount));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                accountService.transferFunds("trx-002", request, "alex")
        );

        assertEquals("Insufficient funds for this transaction!", ex.getMessage());
        verify(accountRepository, never()).save(any());
        verify(kafkaTemplate, never()).send(any(), any(), any());
    }

    @Test
    void transferFunds_ThrowsWhenUnauthorizedOwner(){
        TransferRequest request = new TransferRequest(1L, 2L, new Double("100.00"));

        when(transactionRecordRepository.findByIdempotencyKey("trx-003")).thenReturn(Optional.empty());
        when(accountRepository.findIdWhileLocking(1L)).thenReturn(Optional.of(alexAccount));
        when(accountRepository.findIdWhileLocking(2L)).thenReturn(Optional.of(richieAccount));

        //as richie tries to send money from alex's account
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                accountService.transferFunds("trx-003", request, "richie")
        );

        assertEquals("Unauthorized: You don not own this account!", ex.getMessage());
        verify(accountRepository, never()).save(any());
    }

    @Test
    void transferFunds_ReturnsExistingRecordOnDuplicatedIdempotencyKey(){
        TransactionRecord existing = new TransactionRecord("trx-duplicate",1L, 2L, new Double("500.00"), "COMPLETED");
        when(transactionRecordRepository.findByIdempotencyKey("trx-duplicate")).thenReturn(Optional.of(existing));

        TransferRequest request = new TransferRequest(1L, 2L, new Double("500.00"));
        TransactionRecord result = accountService.transferFunds("trx-duplicate", request, "alex");

        assertEquals("trx-duplicate", result.getIdempotencyKey());

        verify(accountRepository, never()).findIdWhileLocking(any());
    }

}