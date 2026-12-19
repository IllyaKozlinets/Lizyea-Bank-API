package com.bankapp.service;

import com.bankapp.model.entity.Account;
import com.bankapp.repository.AccountRepository;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class AccountAccessService {
    private final AccountRepository accountRepository;

    public AccountAccessService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    public Account getOwnedAccount(UUID accountId, UUID userId) {
        return accountRepository.findById(accountId)
                .filter(account -> account.getUser() != null && account.getUser().getId().equals(userId))
                .orElseThrow(() -> new NoSuchElementException("Account not found"));
    }
}