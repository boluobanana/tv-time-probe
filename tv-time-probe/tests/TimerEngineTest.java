import com.example.tvtimeprobe.TimerEngine;

public class TimerEngineTest {
    private static void check(boolean ok) { if(!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        check(TimerEngine.classify(true,true,false,false,true).equals("PLAYING"));
        check(TimerEngine.classify(true,true,true,false,true).equals("PAUSED"));
        check(TimerEngine.classify(true,true,false,true,true).equals("BUFFERING"));
        check(TimerEngine.classify(true,false,false,false,true).equals("BROWSING"));
        check(TimerEngine.classify(false,true,false,false,true).equals("OUTSIDE"));
        check(TimerEngine.classify(true,true,false,false,false).equals("UNKNOWN"));
        TimerEngine e=new TimerEngine();
        e.sample(1000,"PLAYING");e.sample(1500,"PLAYING");check(e.watchedMs==500);
        e.sample(2000,"PAUSED");e.sample(12000,"PAUSED");check(e.watchedMs==500);
        e.sample(12500,"PLAYING");e.sample(13000,"PLAYING");check(e.watchedMs==1000);
        e.sample(30000,"PLAYING");check(e.watchedMs==1000); // No credit across a stalled sampler.
        e.sample(30500,"UNKNOWN");e.sample(31000,"OUTSIDE");check(e.watchedMs==1000);
        System.out.println("PASS: classification, pause exclusion, resume, uncertain samples, long gaps");
    }
}
