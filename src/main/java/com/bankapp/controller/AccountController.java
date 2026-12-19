package com.bankapp.controller;

import com.bankapp.mapper.AccountMapper;
import com.bankapp.model.dto.AccountResponse;
import com.bankapp.model.dto.CreateAccountRequest;
import com.bankapp.model.entity.Account;
import com.bankapp.model.entity.UserPrincipal;
import com.bankapp.service.AccountAccessService;
import com.bankapp.service.AccountService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@SecurityRequirement(name = "bearerAuth")
public class AccountController {
    private final AccountService accountService;
    private final AccountAccessService accountAccessService;

    public AccountController(AccountService accountService, AccountAccessService accountAccessService) {
        this.accountService = accountService;
        this.accountAccessService = accountAccessService;
    }

    @GetMapping("/accounts/{id}")
    public AccountResponse readAccount(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id) {
        Account account = accountAccessService.getOwnedAccount(id, principal.getId());
        return AccountMapper.toResponse(account);
    }

    @GetMapping("/accounts")
    public List<AccountResponse> readAllAccounts(@AuthenticationPrincipal UserPrincipal principal) {
        return accountService.getAccountsByUserId(principal.getId()).stream().map(AccountMapper::toResponse).toList();
    }

    @PostMapping("/accounts")
    public AccountResponse createAccount(@AuthenticationPrincipal UserPrincipal principal,
                                         @RequestBody CreateAccountRequest createAccountRequest) {
        Account newAccount = accountService.createAccount(principal.getId(), createAccountRequest.getCurrency());
        return AccountMapper.toResponse(newAccount);
    }


    @DeleteMapping("/accounts/{id}")
    public void deleteAccount(@AuthenticationPrincipal UserPrincipal principal, @PathVariable UUID id) {
        accountAccessService.getOwnedAccount(id, principal.getId());
        accountService.deleteAccount(id);
    }
}