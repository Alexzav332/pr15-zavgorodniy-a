package ru.edu.pr12;

/**
 * Фабрика каналов (R5): только создаёт канал по типу, send не вызывает и бизнес-логики не содержит.
 * Это единственное место в проекте, где допустим switch по ChannelType.
 */
public class ChannelFactory {

    public NotificationChannel get(ChannelType t) {               // TODO 5
        if (t == null) {
            throw new IllegalArgumentException("channel type must not be null");
        }
        return switch (t) {
            case EMAIL -> new EmailChannel();
            case SMS -> new SmsChannel();
            case INTERNAL -> new InternalChannel();
        };
    }
}
