package com.explorenext.booking.platform.spi;

import com.explorenext.booking.exception.BookingException;
import com.explorenext.booking.platform.enums.PlatformEntityType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class BookingCancellationRegistry {
    private final Map<PlatformEntityType, BookingCancellationHandler> handlers;

    public BookingCancellationRegistry(List<BookingCancellationHandler> beans) {
        this.handlers = new EnumMap<>(PlatformEntityType.class);
        for (BookingCancellationHandler handler : beans) {
            handlers.put(handler.entityType(), handler);
        }
    }

    public BookingCancellationHandler require(PlatformEntityType type) {
        BookingCancellationHandler handler = handlers.get(type);
        if (handler == null) {
            throw new BookingException("Cancellation not supported for " + type, HttpStatus.BAD_REQUEST);
        }
        return handler;
    }
}
