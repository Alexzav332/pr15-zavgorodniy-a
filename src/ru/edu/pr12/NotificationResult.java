package ru.edu.pr12;

/** Иммутабельный результат отправки. */
public record NotificationResult(boolean success, String details) { }
