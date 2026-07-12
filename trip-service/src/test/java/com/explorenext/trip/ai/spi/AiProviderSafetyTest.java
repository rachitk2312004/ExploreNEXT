package com.explorenext.trip.ai.spi;

import com.explorenext.trip.ai.enums.AiProviderType;
import com.explorenext.trip.ai.providers.MockAiProvider;
import com.explorenext.trip.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.*;

class AiProviderSafetyTest {

    @Test
    void selectorForbidsMockInProd() {
        AppProperties props = new AppProperties();
        props.getAi().setProvider("MOCK");
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        AiProviderSelector selector = new AiProviderSelector(props, env);
        var ex = assertThrows(com.explorenext.trip.exception.TripException.class, selector::resolve);
        assertEquals("AI_UNAVAILABLE", ex.getErrorCode());
    }

    @Test
    void secretsValidatorRejectsMockInProd() {
        AppProperties props = new AppProperties();
        props.getAi().setProvider("MOCK");
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        AiSecretsValidator validator = new AiSecretsValidator(props, env);
        assertThrows(IllegalStateException.class, validator::validate);
    }

    @Test
    void secretsValidatorRequiresOpenAiKeyInProd() {
        AppProperties props = new AppProperties();
        props.getAi().setProvider("OPENAI");
        props.getAi().getOpenai().setApiKey("");
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        AiSecretsValidator validator = new AiSecretsValidator(props, env);
        assertThrows(IllegalStateException.class, validator::validate);
    }

    @Test
    void secretsValidatorAcceptsOpenAiInProd() {
        AppProperties props = new AppProperties();
        props.getAi().setProvider("OPENAI");
        props.getAi().getOpenai().setApiKey("sk-test");
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        AiSecretsValidator validator = new AiSecretsValidator(props, env);
        assertDoesNotThrow(validator::validate);
    }

    @Test
    void mockProviderIsProfileRestricted() {
        assertTrue(MockAiProvider.class.isAnnotationPresent(Profile.class));
        Profile annotation = MockAiProvider.class.getAnnotation(Profile.class);
        assertArrayEquals(new String[]{"!prod"}, annotation.value());
    }

    @Test
    void nonProdOpenAiWithoutKeyFallsBackToMock() {
        AppProperties props = new AppProperties();
        props.getAi().setProvider("OPENAI");
        props.getAi().getOpenai().setApiKey("");
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("dev");
        AiProviderSelector selector = new AiProviderSelector(props, env);
        assertEquals(AiProviderType.MOCK, selector.resolve());
    }
}
