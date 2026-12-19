package ru.edu.pr12;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 18 базовых проверок + проверки варианта 3 (резервный канал EMAIL -> INTERNAL). */
public class SelfCheck {

    private static int pass = 0;
    private static int fail = 0;

    static void check(String name, boolean ok) {
        if (ok) { pass++; System.out.println("PASS  " + name); }
        else    { fail++; System.out.println("FAIL  " + name); }
    }

    // ---------- тестовые двойники ----------
    /** Управляемый канал: принимает любого адресата, send успешен или нет, считает вызовы send. */
    static class StubChannel implements NotificationChannel {
        final boolean sendOk;
        final boolean accepts;
        int sendCalls = 0;
        StubChannel(boolean sendOk) { this(sendOk, true); }
        StubChannel(boolean sendOk, boolean accepts) { this.sendOk = sendOk; this.accepts = accepts; }
        public boolean supports(NotificationRequest r) { return accepts; }
        public NotificationResult send(NotificationRequest r) {
            sendCalls++;
            return new NotificationResult(sendOk, sendOk ? "stub ok" : "stub failed");
        }
    }

    /** Фейковая фабрика: возвращает предзаполненные каналы (подстановка через DI). */
    static class FakeFactory extends ChannelFactory {
        private final Map<ChannelType, NotificationChannel> map = new EnumMap<>(ChannelType.class);
        FakeFactory with(ChannelType t, NotificationChannel c) { map.put(t, c); return this; }
        @Override public NotificationChannel get(ChannelType t) { return map.get(t); }
    }

    static NotificationRequest req(ChannelType t, String to, String msg) {
        return new NotificationRequest(t, to, msg);
    }

    /** Часть Б: количество переключений EMAIL->INTERNAL, зафиксированных в результате отправки (0 или 1). */
    static int addFallbackCount(NotificationResult r) {
        return r != null && r.details() != null && r.details().contains(NotificationService.FALLBACK_MARK) ? 1 : 0;
    }

    public static void main(String[] args) {
        base();
        partA();
        partB();
        System.out.println("-----------------------------------");
        System.out.printf("Итого: PASS = %d, FAIL = %d, всего = %d%n", pass, fail, pass + fail);
        if (fail > 0) System.exit(1);
    }

    static void base() {
        NotificationRequest rq = req(ChannelType.EMAIL, "user@example.com", "hi");
        check("01 NotificationRequest: record создан, accessor-методы работают",
                rq.type() == ChannelType.EMAIL && rq.recipient().equals("user@example.com") && rq.message().equals("hi"));
        EmailChannel email = new EmailChannel();
        check("02 EmailChannel.supports: user@example.com -> true", email.supports(req(ChannelType.EMAIL, "user@example.com", "m")));
        check("03 EmailChannel.supports: user (без @) -> false", !email.supports(req(ChannelType.EMAIL, "user", "m")));
        check("04 EmailChannel.send: корректный e-mail -> success=true", email.send(rq).success());
        SmsChannel sms = new SmsChannel();
        check("05 SmsChannel.supports: +79990000000 -> true", sms.supports(req(ChannelType.SMS, "+79990000000", "m")));
        check("06 SmsChannel.supports: 89990000000 (без +) -> false", !sms.supports(req(ChannelType.SMS, "89990000000", "m")));
        check("07 SmsChannel.send: корректный телефон -> success=true", sms.send(req(ChannelType.SMS, "+79990000000", "m")).success());
        InternalChannel in = new InternalChannel();
        check("08 InternalChannel.supports: u-100 -> true", in.supports(req(ChannelType.INTERNAL, "u-100", "m")));
        check("09 InternalChannel.supports: пустой recipient -> false", !in.supports(req(ChannelType.INTERNAL, "", "m")));
        ChannelFactory f = new ChannelFactory();
        check("10 ChannelFactory.get: EMAIL -> EmailChannel", f.get(ChannelType.EMAIL).getClass() == EmailChannel.class);
        check("11 ChannelFactory.get: SMS -> SmsChannel", f.get(ChannelType.SMS).getClass() == SmsChannel.class);
        check("12 ChannelFactory.get: INTERNAL -> InternalChannel", f.get(ChannelType.INTERNAL).getClass() == InternalChannel.class);
        NotificationService s = new NotificationService(f);
        check("13 notify: EMAIL с корректным адресом -> success=true", s.notify(rq).success());
        NotificationResult badSms = s.notify(req(ChannelType.SMS, "123", "m"));
        check("14 notify: SMS с некорректным телефоном -> success=false, «invalid recipient»",
                !badSms.success() && badSms.details().equals("invalid recipient"));
        check("15 notify: INTERNAL с пустым recipient -> success=false", !s.notify(req(ChannelType.INTERNAL, "", "m")).success());
        NotificationResult nullType = s.notify(req(null, "user@example.com", "m"));
        check("16 notify: type=null -> контролируемая ошибка (success=false, без исключения)",
                !nullType.success() && nullType.details().contains("type"));
        NotificationResult emptyMsg = s.notify(req(ChannelType.EMAIL, "user@example.com", ""));
        check("17 notify: пустое message -> контролируемая ошибка (R2)", !emptyMsg.success() && emptyMsg.details().contains("message"));
        StubChannel stub = new StubChannel(true);
        NotificationService withFake = new NotificationService(new FakeFactory().with(ChannelType.SMS, stub));
        NotificationResult viaFake = withFake.notify(req(ChannelType.SMS, "whatever", "m"));
        check("18 DI: сервис использует подставленный фейковый канал", viaFake.success() && stub.sendCalls == 1);
    }

    // Часть А (вариант 3): резервный канал EMAIL -> INTERNAL, один повтор
    static void partA() {
        NotificationRequest email = req(ChannelType.EMAIL, "user@example.com", "hi");

        StubChannel emailDown = new StubChannel(false), internalOk = new StubChannel(true);
        NotificationResult r1 = new NotificationService(new FakeFactory()
                .with(ChannelType.EMAIL, emailDown).with(ChannelType.INTERNAL, internalOk)).notify(email);
        check("A1 неудача EMAIL, успех повтора через INTERNAL -> success=true, отправки: 1 + 1",
                r1.success() && emailDown.sendCalls == 1 && internalOk.sendCalls == 1);

        StubChannel emailDown2 = new StubChannel(false), internalDown = new StubChannel(false);
        NotificationResult r2 = new NotificationService(new FakeFactory()
                .with(ChannelType.EMAIL, emailDown2).with(ChannelType.INTERNAL, internalDown)).notify(email);
        check("A2 неудача EMAIL и неудача повтора -> success=false, повтор выполнен ровно один раз",
                !r2.success() && emailDown2.sendCalls == 1 && internalDown.sendCalls == 1);

        StubChannel emailOk = new StubChannel(true), internalIdle = new StubChannel(true);
        NotificationResult r3 = new NotificationService(new FakeFactory()
                .with(ChannelType.EMAIL, emailOk).with(ChannelType.INTERNAL, internalIdle)).notify(email);
        check("A3 успех EMAIL -> резервный канал не вызывается", r3.success() && internalIdle.sendCalls == 0
                && !r3.details().contains(NotificationService.FALLBACK_MARK));

        StubChannel smsDown = new StubChannel(false), internal4 = new StubChannel(true);
        NotificationResult r4 = new NotificationService(new FakeFactory()
                .with(ChannelType.SMS, smsDown).with(ChannelType.INTERNAL, internal4))
                .notify(req(ChannelType.SMS, "+79990000000", "hi"));
        check("A4 неудача SMS не запускает резерв: результат success=false, INTERNAL не вызывался",
                !r4.success() && internal4.sendCalls == 0);

        StubChannel emailStrict = new StubChannel(false, false), internal5 = new StubChannel(true);
        NotificationResult r5 = new NotificationService(new FakeFactory()
                .with(ChannelType.EMAIL, emailStrict).with(ChannelType.INTERNAL, internal5)).notify(email);
        check("A5 некорректный адресат (supports=false) не повторяется через резерв",
                !r5.success() && r5.details().equals("invalid recipient") && internal5.sendCalls == 0);
    }

    // Часть Б (вариант 3): int addFallbackCount(NotificationResult r)
    static void partB() {
        NotificationResult plain = new NotificationResult(true, "EMAIL sent to user@example.com");
        check("B1 addFallbackCount: обычный результат -> 0", addFallbackCount(plain) == 0);

        StubChannel emailDown = new StubChannel(false), internalOk = new StubChannel(true);
        NotificationResult viaFallback = new NotificationService(new FakeFactory()
                .with(ChannelType.EMAIL, emailDown).with(ChannelType.INTERNAL, internalOk))
                .notify(req(ChannelType.EMAIL, "user@example.com", "hi"));
        check("B2 addFallbackCount: результат переключения EMAIL->INTERNAL -> 1 (фиксируется как отдельный результат, R3)",
                addFallbackCount(viaFallback) == 1);

        List<NotificationResult> prepared = List.of(plain, viaFallback,
                new NotificationResult(false, "invalid recipient"),
                new NotificationResult(false, NotificationService.FALLBACK_MARK + " failed"));
        int total = 0;
        for (NotificationResult r : prepared) total += addFallbackCount(r);
        check("B3 addFallbackCount: в подготовленном наборе из 4 результатов 2 переключения", total == 2);

        check("B4 addFallbackCount: null-безопасность (null и null details -> 0)",
                addFallbackCount(null) == 0 && addFallbackCount(new NotificationResult(false, null)) == 0);
    }
}
