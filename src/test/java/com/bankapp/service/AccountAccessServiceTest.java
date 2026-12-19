package com.bankapp.service;

import com.bankapp.model.entity.Account;
import com.bankapp.model.entity.User;
import com.bankapp.model.entity.enums.Currency;
import com.bankapp.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountAccessServiceTest {

    @Mock
    private AccountRepository accountRepository;
    @InjectMocks
    private AccountAccessService accountAccessService;

    @Test
    void getOwnedAccount_returnsAccountForOwner() {
        UUID ownerId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        User owner = new User();
        owner.setId(ownerId);
        Account account = new Account(accountId, owner, BigDecimal.TEN, Currency.EUR);
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertEquals(account, accountAccessService.getOwnedAccount(accountId, ownerId));
    }

    @Test
    void getOwnedAccount_throwsForAccountOfAnotherUser() {
        UUID accountId = UUID.randomUUID();
        User owner = new User();
        owner.setId(UUID.randomUUID());
        Account account = new Account(accountId, owner, BigDecimal.TEN, Currency.EUR);
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThrows(NoSuchElementException.class,
                () -> accountAccessService.getOwnedAccount(accountId, UUID.randomUUID()));
    }
}