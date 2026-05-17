package com.explorenext.auth;

import com.explorenext.auth.config.TestBeansConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestBeansConfig.class)
class AuthServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
