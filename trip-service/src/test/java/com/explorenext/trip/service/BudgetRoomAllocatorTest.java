package com.explorenext.trip.service;

import com.explorenext.trip.entity.TripMember;
import com.explorenext.trip.enums.BudgetType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BudgetRoomAllocatorTest {

    @Test
    void twoAdultsTwoYoungKids_oneDoubleRoom() {
        var plan = BudgetRoomAllocator.planStay(List.of(
                TripMember.builder().age(30).build(),
                TripMember.builder().age(32).build(),
                TripMember.builder().age(5).build(),
                TripMember.builder().age(7).build()
        ), 4, BudgetType.MEDIUM);

        assertThat(plan.roomsRequired()).isEqualTo(1);
    }

    @Test
    void fourAdults_twoDoubleRooms() {
        var plan = BudgetRoomAllocator.planStay(List.of(
                TripMember.builder().age(28).build(),
                TripMember.builder().age(29).build(),
                TripMember.builder().age(30).build(),
                TripMember.builder().age(31).build()
        ), 4, BudgetType.MEDIUM);

        assertThat(plan.roomsRequired()).isEqualTo(2);
    }
}
