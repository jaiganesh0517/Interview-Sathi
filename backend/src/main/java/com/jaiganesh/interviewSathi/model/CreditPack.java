package com.jaiganesh.interviewSathi.model;

import java.util.Arrays;
import java.util.Optional;

public enum CreditPack {
    STARTER("starter", "Starter", 5, 9900),
    STANDARD("standard", "Standard", 15, 24900),
    PRO("pro", "Pro", 40, 59900);

    private final String id;
    private final String label;
    private final int credits;
    private final long amountPaise;

    CreditPack(String id, String label, int credits, long amountPaise) {
        this.id = id; this.label = label; this.credits = credits; this.amountPaise = amountPaise;
    }

    public String getId() { return id; }
    public String getLabel() { return label; }
    public int getCredits() { return credits; }
    public long getAmountPaise() { return amountPaise; }

    public static Optional<CreditPack> fromId(String id) {
        return Arrays.stream(values()).filter(p -> p.id.equals(id)).findFirst();
    }
}
