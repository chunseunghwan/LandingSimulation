package landing;

import landing.AirPlane;


public class test {
    static int pass = 0, fail = 0;

    static void check(String name, boolean cond) {
        if (cond) { pass++; System.out.println("[PASS] " + name); }
        else      { fail++; System.out.println("[FAIL] " + name); }
    }

    public static void main(String[] args) {
        // 1. id 규칙: 착륙기는 짝수, 이륙기는 홀수, 매번 2씩 증가
        AirPlane l1 = AirPlane.landing(0);
        AirPlane l2 = AirPlane.landing(0);
        AirPlane t1 = AirPlane.takeoff(0);
        AirPlane t2 = AirPlane.takeoff(0);
        check("착륙기 id 짝수", l1.id % 2 == 0 && l2.id % 2 == 0);
        check("착륙기 id 2씩 증가", l2.id - l1.id == 2);
        check("이륙기 id 홀수", t1.id % 2 == 1 && t2.id % 2 == 1);
        check("이륙기 id 2씩 증가", t2.id - t1.id == 2);


        // 2. 도착 시각 저장
        AirPlane p = AirPlane.landing(5);
        check("arrivalTime 저장", p.arrivalTime == 5);

        // 3. 초기 limitTime = fuel / burnRate
        check("초기 limitTime 계산", p.limitTime == p.fuel / p.burnRate);

        // 4. tick 한 번에 limitTime 감소
        int before = p.limitTime;
        p.tick();
        check("tick 후 limitTime 감소", p.limitTime == Math.max(0, before - 1));

        // 5. 계속 tick해도 0 아래로 내려가지 않음
        for (int i = 0; i < 100; i++) p.tick();
        check("limitTime 음수 안 됨", p.limitTime == 0);

        // 6. 이륙기는 tick해도 에러 없고 값 그대로
        int tLimit = t1.limitTime;
        try {
            t1.tick();
            check("이륙기 tick 에러 없음", true);
        } catch (ArithmeticException e) {
            check("이륙기 tick 에러 없음", false);
        }
        check("이륙기 limitTime 불변", t1.limitTime == tLimit);

        System.out.printf("%n결과: %d 통과, %d 실패%n", pass, fail);
        Statistics stats = new Statistics();    //객체 생성 확인
        System.out.println(stats.getArrivals());//초기 값은 0이 맞음
        System.out.println(stats.getLands());
        System.out.println(stats.getTakeoffs());
        System.out.println(stats.getCrashes());

    }
}
