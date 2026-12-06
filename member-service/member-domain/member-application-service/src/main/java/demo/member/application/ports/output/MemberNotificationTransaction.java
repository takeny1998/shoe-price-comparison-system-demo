package demo.member.application.ports.output;

public interface MemberNotificationTransaction {
    void execute(Runnable operation);
}
