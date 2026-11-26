package net.caesar.client.module.impl.render;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

/** Laurel wreath cosmetic (replaces the pharaoh headdress). Geometry from lorbeerkranz.blend. */
final class LaurelMesh {
    private static final String MODEL = "/assets/caesar/models/laurel_wreath.bin";

    private LaurelMesh() {
    }

    static PharaohMesh head() {
        PharaohMesh.Builder b = new PharaohMesh.Builder();
        try (InputStream in = LaurelMesh.class.getResourceAsStream(MODEL)) {
            if (in == null) {
                return new PharaohMesh(b);
            }
            DataInputStream data = new DataInputStream(in);
            int quads = data.readInt();
            float[] v = new float[15];
            for (int q = 0; q < quads; q++) {
                for (int i = 0; i < 15; i++) {
                    v[i] = data.readFloat();
                }
                int material = data.readByte();
                b.quad(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11],
                        v[12], v[13], v[14], material);
            }
        } catch (IOException e) {
            return new PharaohMesh(new PharaohMesh.Builder());
        }
        return new PharaohMesh(b);
    }

    static PharaohMesh empty() {
        return new PharaohMesh(new PharaohMesh.Builder());
    }
}
