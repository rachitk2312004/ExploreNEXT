package com.explorenext.place.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;
import java.util.UUID;

@Data
public class SubmitPlaceRequest {
    @NotBlank private String name;
    private String shortDescription;
    private String fullDescription;
    @NotBlank private String city;
    private String state;
    @NotNull private Double latitude;
    @NotNull private Double longitude;
    @NotEmpty private List<UUID> categoryIds;
    private String submissionNotes;
    private CreatePlaceRequest.TimingRequest timing;
    private CreatePlaceRequest.TicketRequest ticket;
}
