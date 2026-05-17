package com.explorenext.booking.service;

import com.explorenext.booking.config.AppProperties;
import com.explorenext.booking.exception.BookingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingLockServiceTest {

    private BookingLockService lockService;
    private InMemoryDistributedLockClient lockClient;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getBooking().setLockTtlMinutes(15);
        props.getBooking().setLockKeyPrefix("booking:lock:");
        lockClient = new InMemoryDistributedLockClient();
        lockService = new BookingLockService(lockClient, props);
    }

    @Test
    void acquireLock_success_returnsKey() {
        UUID inventoryId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        String key = lockService.acquireLock(inventoryId, userId);

        assertThat(key).isEqualTo("booking:lock:" + inventoryId);
        assertThat(lockService.isLocked(inventoryId)).isTrue();
    }

    @Test
    void acquireLock_whenAlreadyLocked_throwsConflict() {
        UUID inventoryId = UUID.randomUUID();
        lockService.acquireLock(inventoryId, UUID.randomUUID());

        assertThatThrownBy(() -> lockService.acquireLock(inventoryId, UUID.randomUUID()))
                .isInstanceOf(BookingException.class)
                .satisfies(ex -> assertThat(((BookingException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void releaseLock_allowsReacquire() {
        UUID inventoryId = UUID.randomUUID();
        String key = lockService.acquireLock(inventoryId, UUID.randomUUID());
        lockService.releaseLock(key);

        assertThat(lockService.isLocked(inventoryId)).isFalse();
        assertThat(lockService.acquireLock(inventoryId, UUID.randomUUID())).isNotBlank();
    }
}
