package ru.edu.pr12;

/** Иммутабельный запрос на отправку уведомления. */
public record NotificationRequest(ChannelType type, String recipient, String message) { }
