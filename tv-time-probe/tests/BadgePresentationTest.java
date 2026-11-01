import com.example.tvtimeprobe.BadgePresentation;
public class BadgePresentationTest {
    private static void check(boolean value) {if(!value)throw new AssertionError();}
    public static void main(String[] args) {
        BadgePresentation b=new BadgePresentation();
        b.update(true,"PLAYING",300000,100);check(b.expanded && b.refreshInMs==2000);
        b.update(true,"PLAYING",298001,2099);check(b.expanded && b.refreshInMs==1);
        b.update(true,"PLAYING",298000,2100);check(!b.expanded);
        b.update(true,"PAUSED",298000,4000);check(b.expanded);
        b.update(true,"PLAYING",298000,9000);check(b.expanded);
        b.update(true,"PLAYING",296000,11000);check(!b.expanded);
        b.update(true,"PLAYING",60001,12000);check(!b.expanded);
        b.update(true,"PLAYING",60000,12001);check(b.expanded && b.refreshInMs==0);
        b.update(false,"PLAYING",200000,13000);check(!b.expanded);
        b.update(true,"PLAYING",200000,14000);check(b.expanded);
        System.out.println("BadgePresentationTest passed");
    }
}
