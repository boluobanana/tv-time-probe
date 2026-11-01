import com.example.tvtimeprobe.GuardPolicy;

public final class GuardPolicyTest {
    private static void check(boolean condition,String name){if(!condition)throw new AssertionError(name);}
    public static void main(String[] args) {
        GuardPolicy p=new GuardPolicy();p.enabled=true;p.watchLimitMs=5000;p.restDurationMs=10000;p.dailyLimitMs=12000;
        p.tick(1000,100000,1,"2026-11-01");
        check(!p.addPlayback(4000,5000,104000,1),"before limit");
        check(p.addPlayback(1500,6500,105500,1),"limit enters rest");
        check(p.usedMs==5000 && p.todayMs==5000 && p.blocked(),"cap overrun sample");
        p.addPlayback(2000,8500,107500,1);check(p.todayMs==5000,"blocked playback cannot earn a new quota");
        check(p.restLeft(8500,900000,1)==8000,"same boot uses monotonic clock");
        check(p.restLeft(500,107500,2)==8000,"reboot uses persisted wall deadline");
        p.tick(16500,115500,1,"2026-11-01");check(!p.blocked() && p.usedMs==0,"rest expires without playback");
        p.addPlayback(5000,20000,119000,1);p.newRound();check(p.todayMs==10000,"skip preserves daily usage");
        p.addPlayback(5000,25000,124000,1);check(p.todayMs==12000 && p.dailyExhausted(),"daily cap");
        p.newRound();check(p.blocked(),"skip cannot bypass exhausted day");
        p.addFiveMinutes();check(!p.blocked() && p.dayLeft()==300000,"parent extension");
        p.tick(26000,125000,1,"2026-10-31");check(p.todayMs==12000,"backward date no reset");
        p.tick(27000,126000,1,"2026-11-02");check(p.todayMs==0 && p.dailyBonusMs==0,"next day reset");
        p.setEnabled(false);check(!p.blocked(),"parent disable");
        long today=p.todayMs;p.addPlayback(5000,28000,127000,1);check(p.todayMs==today,"disabled does not count");
        System.out.println("PASS: quota, rest, monotonic clock, reboot deadline, daily cap, skip, extension, day rollover");
    }
}
