package com.explorenext.auth.subscription;

import com.explorenext.auth.config.AppProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RazorpaySubscriptionGatewayPaymentFailedParseTest {

    private RazorpaySubscriptionGateway gateway;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getRazorpay().setKeyId("rzp_test");
        props.getRazorpay().setKeySecret("secret");
        props.getRazorpay().setWebhookSecret("whsec");
        gateway = new RazorpaySubscriptionGateway(props, new ObjectMapper());
    }

    @Test
    void parsePaymentFailed_readsSubscriptionIdFromPaymentEntity() {
        UUID userId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        String payload = """
                {
                  "id": "evt_payment_failed_1",
                  "event": "payment.failed",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_failed_1",
                        "status": "failed",
                        "subscription_id": "sub_ABC123",
                        "notes": { "userId": "%s" }
                      }
                    }
                  }
                }
                """.formatted(userId);

        var parsed = gateway.parseWebhook(payload);

        assertThat(parsed.eventType()).isEqualTo("payment.failed");
        assertThat(parsed.eventId()).isEqualTo("evt_payment_failed_1");
        assertThat(parsed.subscriptionId()).isEqualTo("sub_ABC123");
        assertThat(parsed.userId()).isEqualTo(userId);
    }

    @Test
    void parseSubscriptionCharged_stillReadsSubscriptionEntity() {
        String payload = """
                {
                  "id": "evt_charged_1",
                  "event": "subscription.charged",
                  "payload": {
                    "subscription": {
                      "entity": {
                        "id": "sub_XYZ",
                        "status": "active",
                        "notes": { "userId": "22222222-2222-2222-2222-222222222222" }
                      }
                    }
                  }
                }
                """;

        var parsed = gateway.parseWebhook(payload);

        assertThat(parsed.subscriptionId()).isEqualTo("sub_XYZ");
        assertThat(parsed.userId()).isEqualTo(UUID.fromString("22222222-2222-2222-2222-222222222222"));
    }

    @Test
    void parsePaymentFailed_withoutSubscriptionId_leavesNull() {
        String payload = """
                {
                  "id": "evt_unrelated",
                  "event": "payment.failed",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_solo",
                        "status": "failed"
                      }
                    }
                  }
                }
                """;

        var parsed = gateway.parseWebhook(payload);
        assertThat(parsed.subscriptionId()).isNull();
        assertThat(parsed.userId()).isNull();
    }
}
