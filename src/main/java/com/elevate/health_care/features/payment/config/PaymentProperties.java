package com.elevate.health_care.features.payment.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app.payment")
public class PaymentProperties {

    /**
     * Default currency for payment transactions (e.g. EGP, USD, EUR).
     */
    private String defaultCurrency = "EGP";
}
