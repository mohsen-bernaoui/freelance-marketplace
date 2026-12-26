package io.github.mohsenbernaoui.marketplace.complaint;

enum ComplaintStatus {
    OPEN, IN_REVIEW, RESOLVED, REJECTED;

    boolean closed() {
        return this == RESOLVED || this == REJECTED;
    }
}
