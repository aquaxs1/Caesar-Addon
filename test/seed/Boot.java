package test;
import net.minecraft.SharedConstants;
import net.minecraft.Bootstrap;
public class Boot {
    public static void main(String[] a) throws Exception {
        long t = System.currentTimeMillis();
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        System.out.println("bootstrap ok " + (System.currentTimeMillis() - t) + " ms");
    }
}
