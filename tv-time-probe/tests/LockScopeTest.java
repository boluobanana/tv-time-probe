import com.example.tvtimeprobe.*;
public class LockScopeTest {
    static void check(boolean ok) {if(!ok)throw new AssertionError();}
    public static void main(String[] args) {
        for(boolean blocked:new boolean[]{false,true})
            for(boolean whole:new boolean[]{false,true})
                for(boolean target:new boolean[]{false,true})
                    for(boolean navigating:new boolean[]{false,true}) {
                        boolean actual=LockScope.covers(blocked,whole,target,navigating);
                        if(!blocked)check(!actual);
                        else if(whole)check(actual);
                        else check(actual==(target && !navigating));
                    }
        GuardPolicy p=new GuardPolicy();p.enabled=true;p.usedMs=1000;p.todayMs=1000;
        p.startRest(0,100000,1);long end=p.restEndElapsed;
        p.wholeTv=true;p.wholeTv=false;
        check(p.blocked() && p.restEndElapsed==end && p.usedMs==1000 && p.todayMs==1000);
        check(p.restLeft(5000,105000,1)==p.restDurationMs-5000);
        System.out.println("PASS: app/whole-TV lock scope, source navigation, rest and quotas preserved");
    }
}
