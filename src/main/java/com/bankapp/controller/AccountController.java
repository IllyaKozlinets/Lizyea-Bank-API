package com.bankapp.controller;

import com.bankapp.mapper.AccountMapper;
import com.bankapp.model.dto.AccountResponse;
import com.bankapp.model.dto.CreateAccountRequest;
import com.bankapp.model.entity.Account;
import com.bankapp.model.entity.UserPrincipal;
import com.bankapp.model.entity.enums.Currency;
import com.bankapp.service.AccountService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class AccountController {
    private final AccountService accountService;
    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/accounts/{id}")
    public AccountResponse readAccount(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal principal){
        Account account = accountService.getAccount(id, principal.getId());
        return AccountMapper.toResponse(account);
    }

    @GetMapping("/accounts")
    public List<AccountResponse> readAllAccounts(@AuthenticationPrincipal UserPrincipal principal){
        return accountService.getAccountsByUserId(principal.getId()).stream().map(AccountMapper::toResponse).toList();
    }

    @PostMapping("/accounts")
    public AccountResponse createAccount(@RequestBody CreateAccountRequest createAccountRequest,
                                         @AuthenticationPrincipal UserPrincipal principal) {
        Account newAccount = accountService.createAccount(principal.getId(), createAccountRequest.getCurrency());
        return AccountMapper.toResponse(newAccount);
    }

    @PutMapping("/accounts/{id}/currency")
    public void updateAccount(@PathVariable UUID id, @RequestParam Currency currency,
                              @AuthenticationPrincipal UserPrincipal principal) {
        accountService.changeCurrency(id, principal.getId(), currency);
    }

    @DeleteMapping("/accounts/{id}")
    public void deleteAccount(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal principal) {
        accountService.deleteAccount(id, principal.getId());
    }
}
