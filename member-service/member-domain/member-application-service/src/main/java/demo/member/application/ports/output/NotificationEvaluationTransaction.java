package demo.member.application.ports.output;

public interface NotificationEvaluationTransaction {
    void execute(Runnable evaluation);
}
