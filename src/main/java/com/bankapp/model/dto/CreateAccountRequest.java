package com.bankapp.model.dto;
import com.bankapp.model.entity.enums.Currency;
import lombok.Getter;
import lombok.Setter;


 @Setter
 @Getter
 public class CreateAccountRequest {
    private Currency currency;
 }
