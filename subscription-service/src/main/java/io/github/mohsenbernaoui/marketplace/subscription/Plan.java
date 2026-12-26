package io.github.mohsenbernaoui.marketplace.subscription;

/** Prices live here, on the server. A buyer only names the plan. */
enum Plan {
    MONTHLY(1, 1_200),
    QUARTERLY(3, 3_200),
    SEMIANNUAL(6, 6_000),
    ANNUAL(12, 11_000);

    final int months;
    final int priceCents;

    Plan(int months, int priceCents) {
        this.months = months;
        this.priceCents = priceCents;
    }
}
