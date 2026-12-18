package com.jaiganesh.interviewSathi.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.jaiganesh.interviewSathi.model.CreditPack;

class CreditPackTest {

    @Test
    void everyPackHasPositiveCreditsAndAtLeastTheMinimumRazorpayAmount() {
        for (CreditPack p : CreditPack.values()) {
            assertTrue(p.getCredits() > 0, p.getId() + " must give credits");
            assertTrue(p.getAmountPaise() >= 100, p.getId() + " is below Razorpay's 100 paise minimum");
        }
    }

    @Test
    void packIdsAreUnique() {
        long distinct = Arrays.stream(CreditPack.values()).map(CreditPack::getId).distinct().count();
        assertEquals(CreditPack.values().length, distinct);
    }

    @Test
    void lookupByIdFindsEveryPack() {
        for (CreditPack p : CreditPack.values()) {
            assertEquals(p, CreditPack.fromId(p.getId()).orElseThrow());
        }
    }

    @Test
    void unknownOrNullIdIsEmpty() {
        assertTrue(CreditPack.fromId("hacked").isEmpty());
        assertTrue(CreditPack.fromId(null).isEmpty());
    }
}