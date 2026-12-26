package demo.personal.demo;

import demo.personal.domain.Opportunity;

public final class DemoApplication {
    public static void main(String[] args) {
        var opportunity = new Opportunity("상품-1", 100_000, 150_000);
        System.out.println("공개 차액 " + opportunity.spreadWon() + "원");
    }
}
