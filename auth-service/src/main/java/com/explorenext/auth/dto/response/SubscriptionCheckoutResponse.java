package com.explorenext.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionCheckoutResponse {
    private String checkoutKey;
    private String subscriptionId;
    private long amountPaise;
    private String currency;
    private String planName;
    private String userEmail;
    private String userName;
}
