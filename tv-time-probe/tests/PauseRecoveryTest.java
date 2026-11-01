import com.example.tvtimeprobe.*;
public class PauseRecoveryTest {
    static void check(boolean ok) {if(!ok)throw new AssertionError();}
    public static void main(String[] args) {
        GuardPolicy p=new GuardPolicy();p.enabled=true;
        p.addPlayback(60000,60000,60000,1);
        check(p.recoverPause(15000)==15000 && p.usedMs==45000 && p.todayMs==60000);
        check(p.recoverPause(100000)==45000 && p.watchLeft()==p.watchLimitMs && p.todayMs==60000);
        p.addPlayback(30000,90000,90000,1);p.startRest(90000,90000,1);
        check(p.recoverPause(10000)==0 && p.usedMs==30000);
        p.newRound();p.todayMs=p.dailyLimitMs;p.usedMs=1000;
        check(p.recoverPause(1000)==0 && p.blocked());
        p.setEnabled(false);p.usedMs=1000;check(p.recoverPause(1000)==0);
        TimerEngine e=new TimerEngine();
        e.sample(0,"PAUSED",true);e.sample(1000,"PAUSED",true);check(e.pausedMs==1000);
        e.sample(1500,"PLAYING",true);e.sample(2000,"PAUSED",true);check(e.pausedMs==1000);
        e.sample(3000,"PAUSED",true);check(e.pausedMs==2000);
        e.sample(3500,"PAUSED",false);e.sample(4000,"PAUSED",true);check(e.pausedMs==2000);
        e.sample(10000,"PAUSED",true);check(e.pausedMs==2000);
        e.sample(10500,"OUTSIDE",true);e.sample(11000,"BUFFERING",true);e.sample(11500,"UNKNOWN",true);
        check(e.pausedMs==2000);
        e.sample(12000,"PAUSED",true);e.sample(12500,"PAUSED",true);check(e.pausedMs==2500);
        System.out.println("PASS: pause recovery rate, cap, daily preservation, rest/disabled exclusion, uncertain intervals");
    }
}
