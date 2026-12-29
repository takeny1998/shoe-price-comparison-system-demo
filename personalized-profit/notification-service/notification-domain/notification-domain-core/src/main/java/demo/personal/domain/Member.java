package demo.personal.domain;

public record Member(String id, boolean subscribed, long discountWon, long minimumProfitWon,
                     boolean deliveryAvailable) {}
