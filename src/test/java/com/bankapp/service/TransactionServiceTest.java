package com.bankapp.service;

import com.bankapp.model.dto.TransactionCreatedEvent;
import com.bankapp.model.entity.Account;
import com.bankapp.model.entity.Transaction;
import com.bankapp.repository.AccountRepository;
import com.bankapp.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static com.bankapp.model.entity.enums.TransactionStatus.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private RabbitTemplate rabbitTemplate;
    @InjectMocks
    private TransactionService transactionService;

    @Test
    void transfer_success_movesBalanceBetweenAccounts() {
        UUID senderId = UUID.randomUUID();
        UUID fromID = UUID.randomUUID();
        UUID toID = UUID.randomUUID();

        Account fromAccount = new Account(fromID,null, new BigDecimal("100.000"),null);
        Account toAccount = new Account(toID,null, new BigDecimal("200.000"),null);

        when(accountRepository.findByIdAndUserId(fromID, senderId)).thenReturn(Optional.of(fromAccount));
        when(accountRepository.findById(toID)).thenReturn(Optional.of(toAccount));

        Transaction result = transactionService.transfer(senderId, fromID, toID, new BigDecimal("100.000"));

        assertEquals(new BigDecimal("0.000"), fromAccount.getBalance());
        assertEquals(new BigDecimal("300.000"), toAccount.getBalance());

        assertEquals(SUCCESS, result.getStatus());

        verify(accountRepository).save(fromAccount);
        verify(accountRepository).save(toAccount);
        verify(transactionRepository).save(result);
    }

    @Test
    void transfer_throwsWhenAmountIsZeroOrNegative() {
        UUID senderId = UUID.randomUUID();
        UUID fromId = UUID.randomUUID();
        UUID toId = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class, () -> {
            transactionService.transfer(senderId, fromId, toId, BigDecimal.ZERO);
        });
    }

    @Test
    void transfer_throwsWhenFromEqualsAccount() {
        UUID senderId = UUID.randomUUID();
        UUID fromId = UUID.randomUUID();
        UUID toId = fromId;

        assertThrows(IllegalArgumentException.class, () -> {
            transactionService.transfer(senderId, fromId, toId, new BigDecimal("100.000"));
        });
    }

    @Test
    void transfer_throwsWhenInsufficientBalance(){
        UUID senderId = UUID.randomUUID();
        UUID fromId = UUID.randomUUID();
        UUID toId = UUID.randomUUID();

        Account fromAccount = new Account(fromId,null, new BigDecimal("100.000"),null);
        Account toAccount = new Account(toId,null, new BigDecimal("200.000"),null);

        when(accountRepository.findByIdAndUserId(fromId, senderId)).thenReturn(Optional.of(fromAccount));
        when(accountRepository.findById(toId)).thenReturn(Optional.of(toAccount));

        assertThrows(IllegalArgumentException.class, () -> {
            transactionService.transfer(senderId, fromId, toId, new BigDecimal("2100.000"));
        });
    }

    @Test
    void transfer_sendsCorrectEventToRabbit() {
        UUID senderId = UUID.randomUUID();
        UUID fromId = UUID.randomUUID();
        UUID toId = UUID.randomUUID();
        Account fromAccount = new Account(fromId, null, new BigDecimal("100.000"), null);
        Account toAccount = new Account(toId, null, new BigDecimal("200.000"), null);
        when(accountRepository.findByIdAndUserId(fromId, senderId)).thenReturn(Optional.of(fromAccount));
        when(accountRepository.findById(toId)).thenReturn(Optional.of(toAccount));

        Transaction result = transactionService.transfer(senderId, fromId, toId, new BigDecimal("30.000"));

        ArgumentCaptor<TransactionCreatedEvent> eventCaptor =
                ArgumentCaptor.forClass(TransactionCreatedEvent.class);

        verify(rabbitTemplate, times(1)).convertAndSend(eq("transaction.queue"), eventCaptor.capture());

        TransactionCreatedEvent capturedEvent = eventCaptor.getValue();
        assertEquals(result.getId(), capturedEvent.transactionId());
        assertEquals(new BigDecimal("30.000"), capturedEvent.amount());
        assertEquals(fromId, capturedEvent.sender());
        assertEquals(toId, capturedEvent.receiver());
        assertEquals(SUCCESS, capturedEvent.status());
    }

    @Test
    void transfer_throwsWhenFromAccountNotFound() {
        UUID senderId = UUID.randomUUID();
        UUID fromId = UUID.randomUUID();
        UUID toId = UUID.randomUUID();

        when(accountRepository.findByIdAndUserId(fromId, senderId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> {
            transactionService.transfer(senderId, fromId, toId, new BigDecimal("10.000"));
        });
    }

    @Test
    void transfer_throwsWhenSenderDoesNotOwnFromAccount() {
        UUID attackerId = UUID.randomUUID();
        UUID victimAccountId = UUID.randomUUID();
        UUID toId = UUID.randomUUID();

        when(accountRepository.findByIdAndUserId(victimAccountId, attackerId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> {
            transactionService.transfer(attackerId, victimAccountId, toId, new BigDecimal("10.000"));
        });
        verify(accountRepository, never()).save(any(Account.class));
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void transfer_throwsWhenToAccountNotFound() {
        UUID senderId = UUID.randomUUID();
        UUID fromId = UUID.randomUUID();
        UUID toId = UUID.randomUUID();
        Account fromAccount = new Account(fromId, null, new BigDecimal("100.000"), null);
        when(accountRepository.findByIdAndUserId(fromId, senderId)).thenReturn(Optional.of(fromAccount));
        when(accountRepository.findById(toId)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> {
            transactionService.transfer(senderId, fromId, toId, new BigDecimal("10.000"));
        });
    }
}
