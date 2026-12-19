package com.bankapp.controller;

import com.bankapp.model.dto.TransferRequest;
import com.bankapp.model.entity.Transaction;
import com.bankapp.model.entity.UserPrincipal;
import com.bankapp.model.entity.enums.Currency;
import com.bankapp.service.AccountAccessService;
import com.bankapp.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SecurityRequirement(name = "bearerAuth")
public class TransactionController {
    private final TransactionService transactionService;
    private final AccountAccessService accountAccessService;

    public TransactionController(TransactionService transactionService, AccountAccessService accountAccessService) {
        this.transactionService = transactionService;
        this.accountAccessService = accountAccessService;
    }

    @PostMapping("/api/transfers")
    @Operation(summary = "Transfer money between accounts")
    public Transaction moneyTransfer(@AuthenticationPrincipal UserPrincipal principal,
                                     @RequestBody @Valid TransferRequest transferRequest) {
        accountAccessService.getOwnedAccount(transferRequest.getFromID(), principal.getId());
        return transactionService.transfer(transferRequest.getFromID(), transferRequest.getToID(), transferRequest.getAmount());
    }
}