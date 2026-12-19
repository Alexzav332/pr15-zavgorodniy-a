package ru.edu.pr12;

/** Канал e-mail: знает только формат e-mail адреса. */
public class EmailChannel implements NotificationChannel {

    @Override
    public boolean supports(NotificationRequest r) {              // TODO 1
        String to = r.recipient();
        return to != null && !to.isBlank() && to.contains("@");
    }

    @Override
    public NotificationResult send(NotificationRequest r) {       // TODO 2
        return new NotificationResult(true, "EMAIL sent to " + r.recipient());
    }
}
