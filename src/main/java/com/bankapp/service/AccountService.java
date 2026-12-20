package com.bankapp.service;

import com.bankapp.model.entity.Account;
import com.bankapp.model.entity.enums.Currency;
import com.bankapp.repository.AccountRepository;
import com.bankapp.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;


@Service
public class AccountService {
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    public AccountService(AccountRepository accountRepository, UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
    }

    public Account createAccount(UUID userId, Currency currency) {
        Account account = new Account();
        var user = userRepository.findById(userId).orElseThrow();
        account.setUser(user);
        account.setCurrency(currency);
        account.setBalance(BigDecimal.ZERO);
        accountRepository.save(account);
        return account;
    }

    // Returns the account only if it belongs to userId; otherwise NoSuchElementException (404),
    // so other users' account ids are not revealed.
    public Account getAccount(UUID id, UUID userId) {
        return accountRepository.findByIdAndUserId(id, userId).orElseThrow();
    }

    public List<Account> getAccountsByUserId(UUID userId){
        return accountRepository.findAllByUserId(userId);
    }

    public void changeCurrency(UUID id, UUID userId, Currency currency){
        Account account = accountRepository.findByIdAndUserId(id, userId).orElseThrow();
        if (currency.equals(account.getCurrency())) {
            throw new IllegalArgumentException("Same currency");
        }
        account.setCurrency(currency);
        accountRepository.save(account);
    }

    public void deleteAccount(UUID id, UUID userId){
        Account account = accountRepository.findByIdAndUserId(id, userId).orElseThrow();
        accountRepository.delete(account);
    }
}
