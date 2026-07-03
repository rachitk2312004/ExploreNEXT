package com.explorenext.trip.ai.integration;

import lombok.Data;

import java.util.List;

@Data
public class PlannerSearchResult {
    private List<PlannerListingCard> accommodations;
    private List<PlannerListingCard> transport;
    private List<PlannerListingCard> activities;
}
