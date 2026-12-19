package ru.edu.pr12;

/** Внутренний канал: любой непустой идентификатор. */
public class InternalChannel implements NotificationChannel {

    @Override
    public boolean supports(NotificationRequest r) {
        return r.recipient() != null && !r.recipient().isBlank();
    }

    @Override
    public NotificationResult send(NotificationRequest r) {
        return new NotificationResult(true, "INTERNAL delivered to " + r.recipient());
    }
}
