package com.explorenext.booking.service;

import com.explorenext.booking.dto.response.AvailabilitySlotResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AvailabilitySyncService {
    private final SimpMessagingTemplate messagingTemplate;
    private final BookingMapper mapper;

    public void publishAvailabilityUpdate(UUID inventoryId, List<AvailabilitySlotResponse> slots) {
        messagingTemplate.convertAndSend("/topic/inventory/" + inventoryId + "/availability", slots);
    }

    public void publishBookingUpdate(UUID bookingId, Object payload) {
        messagingTemplate.convertAndSend("/topic/bookings/" + bookingId, payload);
    }

    public void publishInventorySlots(UUID inventoryId, List<com.explorenext.booking.entity.InventoryAvailability> slots) {
        List<AvailabilitySlotResponse> responses = slots.stream().map(mapper::toSlot).toList();
        publishAvailabilityUpdate(inventoryId, responses);
    }
}
