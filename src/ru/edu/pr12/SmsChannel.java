package ru.edu.pr12;

/** Канал SMS: знает только формат телефона. */
public class SmsChannel implements NotificationChannel {

    @Override
    public boolean supports(NotificationRequest r) {              // TODO 3
        String to = r.recipient();
        if (to == null || to.length() < 11 || to.charAt(0) != '+') {
            return false;
        }
        for (int i = 1; i < to.length(); i++) {
            if (!Character.isDigit(to.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public NotificationResult send(NotificationRequest r) {       // TODO 4
        return new NotificationResult(true, "SMS sent to " + r.recipient());
    }
}
