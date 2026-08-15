package com.elevate.health_care.common.exception;

public class SlotAlreadyBookedException extends RuntimeException {

    public SlotAlreadyBookedException() {
        super("The requested appointment slot is already booked.");
    }

    public SlotAlreadyBookedException(String message) {
        super(message);
    }
}
