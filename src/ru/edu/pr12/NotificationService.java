package ru.edu.pr12;

/**
 * Сервисный слой: координирует выбор канала и отправку (R3 – не знает конкретных классов каналов).
 * Зависимость ChannelFactory передаётся через конструктор (Dependency Injection).
 *
 * <p>Вариант 3, часть А – политика резервного канала: при неудаче отправки через EMAIL сервис один раз
 * повторяет отправку через INTERNAL, используя тот же интерфейс NotificationChannel.
 */
public class NotificationService {

    /** Маркер в details итогового результата: произошло переключение EMAIL -> INTERNAL. */
    public static final String FALLBACK_MARK = "fallback:EMAIL->INTERNAL";

    private static final ChannelType FALLBACK_FROM = ChannelType.EMAIL;
    private static final ChannelType FALLBACK_TO = ChannelType.INTERNAL;

    private final ChannelFactory factory;

    public NotificationService(ChannelFactory f) {
        factory = f;
    }

    public NotificationResult notify(NotificationRequest r) {
        // TODO A1: общие данные запроса проверяются до выбора канала (контролируемая ошибка, не исключение)
        if (r == null || r.type() == null) {
            return new NotificationResult(false, "invalid request: type is null");
        }
        if (r.recipient() == null || r.recipient().isBlank()) {
            return new NotificationResult(false, "invalid request: recipient is empty");
        }
        if (r.message() == null || r.message().isBlank()) {
            return new NotificationResult(false, "invalid request: message is empty");
        }

        NotificationChannel c = factory.get(r.type());
        if (!c.supports(r)) {
            return new NotificationResult(false, "invalid recipient");
        }
        NotificationResult primary = c.send(r);
        if (primary.success() || r.type() != FALLBACK_FROM) {
            return primary;
        }
        return retryViaFallback(r, primary);
    }

    /** Вариант 3, часть А: единственный повтор через резервный канал; итог фиксируется отдельным результатом. */
    private NotificationResult retryViaFallback(NotificationRequest original, NotificationResult primary) {
        NotificationRequest retry = new NotificationRequest(FALLBACK_TO, original.recipient(), original.message());
        NotificationChannel backup = factory.get(FALLBACK_TO);
        if (!backup.supports(retry)) {
            return new NotificationResult(false,
                    FALLBACK_MARK + " failed: backup does not support recipient; primary: " + primary.details());
        }
        NotificationResult second = backup.send(retry);
        if (second.success()) {
            return new NotificationResult(true,
                    FALLBACK_MARK + " delivered; primary: " + primary.details() + "; backup: " + second.details());
        }
        return new NotificationResult(false,
                FALLBACK_MARK + " failed; primary: " + primary.details() + "; backup: " + second.details());
    }
}
