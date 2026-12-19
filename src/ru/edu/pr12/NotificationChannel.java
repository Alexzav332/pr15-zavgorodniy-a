package ru.edu.pr12;

/** Контракт канала (паттерн Strategy): проверка адресата и отправка. */
public interface NotificationChannel {
    boolean supports(NotificationRequest r);
    NotificationResult send(NotificationRequest r);
}
