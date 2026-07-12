package com.explorenext.notification.dto.response;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPreferenceResponse {
    private boolean bookingUpdates;
    private boolean tripReminders;
    private boolean socialActivity;
    private boolean promotions;
    private boolean pushEnabled;
    private boolean emailProduct;
}
