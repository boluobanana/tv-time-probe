import com.example.tvtimeprobe.GuardPolicy;
import com.example.tvtimeprobe.KidTimeModel;

public final class KidTimeModelTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args) {
        GuardPolicy p=new GuardPolicy();p.enabled=true;
        p.usedMs=300000;p.todayMs=2500000;
        check(KidTimeModel.watchLeft(p)==200000,"badge respects lower daily remaining allowance");
        check(Math.abs(KidTimeModel.watchFraction(p)-200000f/900000)<.001f,"stars match displayed effective remaining time");
        p.todayMs=p.dailyLimitMs;check(KidTimeModel.watchFraction(p)==0,"exhausted daily allowance shows no stars");
        check(KidTimeModel.restFraction(900000,900000)==0,"rest begins with flower buds");
        check(KidTimeModel.restFraction(0,900000)==1,"flowers fully open at rest completion");
        check(KidTimeModel.restFraction(999999,900000)==0,"clock restoration does not create negative flowers");
        System.out.println("PASS: child countdown respects both limits; stars/flowers reflect real time boundaries");
    }
}
