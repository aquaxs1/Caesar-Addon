/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.render.cosmetic;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import net.caesar.client.module.impl.render.cosmetic.LaurelCrownMesh;

final class LaurelMesh {
    private static final String MODEL = "/assets/caesar/models/laurel_wreath.bin";

    private LaurelMesh() {
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    static LaurelCrownMesh head() {
        LaurelCrownMesh.Builder builder = new LaurelCrownMesh.Builder();
        try (InputStream inputStream = LaurelMesh.class.getResourceAsStream(MODEL);){
            if (inputStream == null) {
                LaurelCrownMesh laurelCrownMesh = new LaurelCrownMesh(builder);
                return laurelCrownMesh;
            }
            DataInputStream dataInputStream = new DataInputStream(inputStream);
            int n = dataInputStream.readInt();
            float[] fArray = new float[15];
            int i = 0;
            while (i < n) {
                int n2;
                for (n2 = 0; n2 < 15; ++n2) {
                    fArray[n2] = dataInputStream.readFloat();
                }
                n2 = dataInputStream.readByte();
                builder.quad(fArray[0], fArray[1], fArray[2], fArray[3], fArray[4], fArray[5], fArray[6], fArray[7], fArray[8], fArray[9], fArray[10], fArray[11], fArray[12], fArray[13], fArray[14], n2);
                ++i;
            }
            return new LaurelCrownMesh(builder);
        }
        catch (IOException iOException) {
            return new LaurelCrownMesh(new LaurelCrownMesh.Builder());
        }
    }

    static LaurelCrownMesh empty() {
        return new LaurelCrownMesh(new LaurelCrownMesh.Builder());
    }
}
