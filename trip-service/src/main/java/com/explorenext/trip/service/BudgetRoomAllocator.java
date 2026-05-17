package com.explorenext.trip.service;

import com.explorenext.trip.entity.TripMember;
import com.explorenext.trip.enums.BudgetType;

import java.util.ArrayList;
import java.util.List;

/**
 * Estimates hotel rooms from traveler ages (children under 12 share with parents).
 */
public final class BudgetRoomAllocator {

    private static final int CHILD_SHARE_MAX_AGE = 11;

    private BudgetRoomAllocator() {
    }

    public record StayPlan(
            int roomsRequired,
            int typicalRoomCapacity,
            String roomTypeLabel,
            String planningNote) {
    }

    public static StayPlan planStay(List<TripMember> members, int fallbackMemberCount, BudgetType budgetType) {
        List<Integer> ages = resolveAges(members, fallbackMemberCount);
        int adults = 0;
        int youngChildren = 0;
        int teens = 0;

        for (int age : ages) {
            if (age <= CHILD_SHARE_MAX_AGE) {
                youngChildren++;
            } else if (age < 18) {
                teens++;
            } else {
                adults++;
            }
        }

        int bedsNeeded = adults + teens;
        if (bedsNeeded == 0 && youngChildren > 0) {
            bedsNeeded = 1;
        }

        int rooms;
        int capacity;
        String label;

        if (budgetType == BudgetType.LOW) {
            capacity = ages.size() <= 4 ? 4 : (ages.size() <= 6 ? 6 : 8);
            rooms = (int) Math.ceil(ages.size() / (double) capacity);
            label = capacity + "-bed dorm / shared";
        } else if (teens > 0 && bedsNeeded <= 3 && youngChildren == 0) {
            rooms = 1;
            capacity = 3;
            label = "triple room";
        } else {
            int adultRooms = (int) Math.ceil(bedsNeeded / 2.0);
            int kidsAttachable = Math.min(youngChildren, adultRooms * 2);
            int extraKidRooms = (int) Math.ceil(Math.max(0, youngChildren - kidsAttachable) / 2.0);
            rooms = Math.max(1, adultRooms + extraKidRooms);
            capacity = 2;
            label = "double room";
        }

        String note = buildNote(rooms, label, capacity, youngChildren, teens, ages.size());
        return new StayPlan(Math.max(1, rooms), capacity, label, note);
    }

    private static List<Integer> resolveAges(List<TripMember> members, int fallbackMemberCount) {
        List<Integer> ages = new ArrayList<>();
        if (members != null) {
            for (TripMember m : members) {
                if (m.getAge() != null) {
                    ages.add(m.getAge());
                }
            }
        }
        if (ages.isEmpty()) {
            for (int i = 0; i < Math.max(1, fallbackMemberCount); i++) {
                ages.add(25);
            }
        }
        return ages;
    }

    private static String buildNote(
            int rooms, String label, int capacity, int youngChildren, int teens, int travelers) {
        StringBuilder sb = new StringBuilder();
        sb.append(rooms).append(" ").append(label);
        if (rooms > 1) {
            sb.append("s");
        }
        sb.append(" for ").append(travelers).append(" travelers");
        if (youngChildren > 0) {
            sb.append(" · children ≤11 share with parents (no extra room)");
        }
        if (teens > 0) {
            sb.append(" · ages 12–17 counted for bed space");
        }
        if (capacity > 2) {
            sb.append(" · partner listings up to ").append(capacity).append(" per unit");
        }
        return sb.toString();
    }
}
