package demo.member.application.ports.output.transaction;

public interface MemberNotificationTransaction {
    void execute(Runnable operation);
}
