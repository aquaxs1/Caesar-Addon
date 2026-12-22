package net.caesar.addon.advanced.modules;

import java.util.Arrays;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Box meshes of the wings and the crown. Ported from SoberClient by Violet (GPL-3.0). */
final class AccessoryMesh {
   public static final int GOLD = 0xFFE6B84A;
   public static final int GOLD_DARK = 0xFF9C7425;
   public static final int FEATHER_A = -14276819;
   public static final int FEATHER_B = -15066336;
   public static final int FEATHER_BACK = -15724267;
   public static final int BONE = -13750216;
   private static final int[][] FACES = new int[][]{{0, 1, 2, 3}, {5, 4, 7, 6}, {4, 0, 3, 7}, {1, 5, 6, 2}, {4, 5, 1, 0}, {3, 2, 6, 7}};
   private static final float[][] NORMALS = new float[][]{
      {0.0F, 0.0F, -1.0F}, {0.0F, 0.0F, 1.0F}, {-1.0F, 0.0F, 0.0F}, {1.0F, 0.0F, 0.0F}, {0.0F, -1.0F, 0.0F}, {0.0F, 1.0F, 0.0F}
   };
   private static final float[] LENGTHS = new float[]{8.5F, 10.5F, 12.0F, 13.2F, 13.6F, 12.6F, 10.6F};
   private static final float[] ALONG = new float[]{2.2F, 4.8F, 7.2F, 2.0F, 5.0F, 1.4F, 4.2F};
   public float[] positions = new float[768];
   public float[] normals = new float[192];
   public int[] colors = new int[64];
   public boolean[] glow = new boolean[64];
   public int quads;
   private final Vector3f corner = new Vector3f();
   private final Vector3f normal = new Vector3f();

   public AccessoryMesh reset() {
      this.quads = 0;
      return this;
   }

   private void ensure(int more) {
      if (this.quads + more > this.colors.length) {
         int size = Math.max(this.colors.length * 2, this.quads + more);
         this.positions = Arrays.copyOf(this.positions, size * 12);
         this.normals = Arrays.copyOf(this.normals, size * 3);
         this.colors = Arrays.copyOf(this.colors, size);
         this.glow = Arrays.copyOf(this.glow, size);
      }
   }

   public void box(Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int color, boolean bright) {
      this.ensure(6);
      float[][] c = new float[][]{{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
      float[] p = new float[24];

      for (int i = 0; i < 8; i++) {
         m.transformPosition(this.corner.set(c[i][0], c[i][1], c[i][2]));
         p[i * 3] = this.corner.x;
         p[i * 3 + 1] = this.corner.y;
         p[i * 3 + 2] = this.corner.z;
      }

      for (int f = 0; f < 6; f++) {
         for (int k = 0; k < 4; k++) {
            int v = FACES[f][k];
            System.arraycopy(p, v * 3, this.positions, this.quads * 12 + k * 3, 3);
         }

         m.transformDirection(this.normal.set(NORMALS[f][0], NORMALS[f][1], NORMALS[f][2])).normalize();
         this.normals[this.quads * 3] = this.normal.x;
         this.normals[this.quads * 3 + 1] = this.normal.y;
         this.normals[this.quads * 3 + 2] = this.normal.z;
         this.colors[this.quads] = color;
         this.glow[this.quads] = bright;
         this.quads++;
      }
   }

   public void wing(Matrix4f body, int side, float spread, float flap, float size, int accent) {
      Matrix4f m = new Matrix4f(body).scale(side, 1.0F, 1.0F).translate(1.6F, 2.4F, 2.3F).scale(size);
      m.rotateY(-(0.5F - 0.42F * spread) - flap).rotateX(0.1F * (1.0F - spread));
      float lift = -(0.6F - 0.32F * spread);
      Matrix4f gem = new Matrix4f(m).translate(0.4F, 0.6F, 0.5F);
      this.box(gem, -2.1F, -2.1F, -0.7F, 2.1F, 2.1F, 0.7F, 0xFF9C7425, false);
      this.box(new Matrix4f(gem).rotateZ((float) (Math.PI / 4)), -1.25F, -1.25F, -0.95F, 1.25F, 1.25F, 0.95F, accent, true);
      Matrix4f bar = new Matrix4f(m).rotateZ(lift);
      this.box(bar, 1.2F, -1.1F, -0.8F, 8.0F, 1.1F, 0.8F, -13750216, false);
      Matrix4f bar2 = new Matrix4f(bar).translate(8.0F, 0.0F, 0.0F).rotateZ(0.2F);
      this.box(bar2, -0.3F, -1.0F, -0.7F, 7.0F, 1.0F, 0.7F, -13750216, false);
      Matrix4f bar3 = new Matrix4f(bar2).translate(7.0F, 0.0F, 0.0F).rotateZ(0.28F);
      this.box(bar3, -0.3F, -0.85F, -0.6F, 5.2F, 0.85F, 0.6F, -13750216, false);
      this.box(new Matrix4f(bar3).translate(5.2F, 0.0F, 0.0F).rotateZ(-1.2F), -0.4F, -0.7F, -0.55F, 2.6F, 0.7F, 0.55F, 0xFFE6B84A, false);
      Matrix4f[] frames = new Matrix4f[]{bar, bar, bar, bar2, bar2, bar3, bar3};
      Matrix4f inverse = new Matrix4f(m).invert();

      for (int i = 0; i < 7; i++) {
         float fold = (float)Math.toRadians(100.0F - i * 10.5F);
         float open = (float)Math.toRadians(82.0F - i * 10.5F);
         float angle = fold + (open - fold) * spread;
         Vector3f local = inverse.transformPosition(frames[i].transformPosition(new Vector3f(ALONG[i], 0.6F, 0.0F)));
         Matrix4f feather = new Matrix4f(m).translate(local.x, local.y, local.z + 0.12F * i).rotateZ(angle);
         float length = LENGTHS[i];
         this.box(feather, 0.0F, -1.3F, -0.35F, length - 2.4F, 1.3F, 0.35F, i % 2 == 0 ? -14276819 : -15066336, false);
         this.box(feather, length - 2.4F, -1.1F, -0.3F, length, 1.1F, 0.3F, accent, true);
         this.box(feather, -0.4F, -1.45F, -0.5F, 1.0F, 1.45F, 0.5F, 0xFFE6B84A, false);
         if (i < 6) {
            Matrix4f back = new Matrix4f(m).translate(local.x + 0.6F, local.y + 0.4F, local.z + 0.55F).rotateZ(angle - 0.09F);
            this.box(back, 0.0F, -1.05F, -0.3F, length * 0.6F, 1.05F, 0.3F, -15724267, false);
         }
      }
   }

   /** A flat four-cornered panel (x, y pairs) with a little thickness, seen from both sides. */
   private void panel(Matrix4f m, float z, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int color, boolean bright) {
      this.ensure(2);
      float[] c = {x0, y0, x1, y1, x2, y2, x3, y3};
      for (int face = 0; face < 2; face++) {
         float depth = face == 0 ? z - 0.12F : z + 0.12F;
         for (int k = 0; k < 4; k++) {
            int v = face == 0 ? k : 3 - k;
            m.transformPosition(this.corner.set(c[v * 2], c[v * 2 + 1], depth));
            this.positions[this.quads * 12 + k * 3] = this.corner.x;
            this.positions[this.quads * 12 + k * 3 + 1] = this.corner.y;
            this.positions[this.quads * 12 + k * 3 + 2] = this.corner.z;
         }
         m.transformDirection(this.normal.set(0, 0, face == 0 ? -1 : 1)).normalize();
         this.normals[this.quads * 3] = this.normal.x;
         this.normals[this.quads * 3 + 1] = this.normal.y;
         this.normals[this.quads * 3 + 2] = this.normal.z;
         this.colors[this.quads] = color;
         this.glow[this.quads] = bright;
         this.quads++;
      }
   }

   /** A box from one point to another. */
   private void bone(Matrix4f m, float x0, float y0, float x1, float y1, float z, float thick, int color, boolean bright) {
      float len = (float) Math.hypot(x1 - x0, y1 - y0);
      this.box(new Matrix4f(m).translate(x0, y0, z).rotateZ((float) Math.atan2(y1 - y0, x1 - x0)), 0, -thick / 2, -thick / 2, len, thick / 2, thick / 2, color, bright);
   }

   static int shade(int color, float k) {
      return 0xFF000000 | Math.min(255, Math.round((color >> 16 & 0xFF) * k)) << 16 | Math.min(255, Math.round((color >> 8 & 0xFF) * k)) << 8 | Math.min(255, Math.round((color & 0xFF) * k));
   }

   /** Where a wing of these styles starts, folded back while standing and open while gliding. */
   private static Matrix4f root(int side, float spread, float size) {
      return new Matrix4f().scale(side, 1.0F, 1.0F).translate(1.2F, 2.6F, 2.4F).scale(size).rotateY(-(0.55F - 0.45F * spread)).rotateX(0.08F * (1.0F - spread));
   }

   /** Angel: three rows of white feathers under a rounded arm. */
   public void angelWing(int side, float spread, float size, int accent) {
      Matrix4f m = root(side, spread, size);
      float[] ax = {0, 4.5F, 9.0F, 13.0F, 15.6F}, ay = {0, -4.2F, -6.4F, -5.6F, -2.8F};
      for (int i = 0; i < 4; i++) {
         this.bone(m, ax[i], ay[i], ax[i + 1], ay[i + 1], 0, 2.2F - i * 0.25F, 0xFFFFFFFF, false);
      }
      int[] tone = {0xFFFFFFFF, 0xFFF0F1F6, 0xFFDFE2EC};
      for (int row = 2; row >= 0; row--) {
         int n = 10 - row;
         for (int i = 0; i < n; i++) {
            float p = (i + 0.5F * row / 2) / (n - 1) * 3.999F;
            int k = Math.min(3, (int) p);
            float f = Math.min(1, p - k), x = ax[k] + (ax[k + 1] - ax[k]) * f, y = ay[k] + (ay[k + 1] - ay[k]) * f, along = p / 4;
            float angle = (float) Math.toRadians(100 - 62 * along * (0.45F + 0.55F * spread) - 10 * spread);
            float length = (7.0F + 9.5F * (float) Math.sin(Math.PI * (0.18F + 0.62F * along))) * (1.0F - 0.27F * (2 - row)) * 1.05F;
            Matrix4f feather = new Matrix4f(m).translate(x, y, 0.55F * (2 - row) - 0.2F + 0.02F * i).rotateZ(angle);
            this.box(feather, -0.4F, -0.95F, -0.2F, length - 1.4F, 0.95F, 0.2F, shade(tone[row], i % 2 == 0 ? 1.0F : 0.95F), false);
            this.box(feather, length - 1.4F, -0.6F, -0.18F, length, 0.6F, 0.18F, row == 2 ? accent : tone[row], row == 2);
         }
      }
   }

   /** Demon: long finger bones with skin between them. */
   public void demonWing(int side, float spread, float size, int accent) {
      Matrix4f m = root(side, spread, size);
      int bone = 0xFF1B1518, skin = shade(accent, 0.42F), skin2 = shade(accent, 0.34F);
      float ex = 6.5F, ey = -6.5F, open = 0.55F + 0.45F * spread;
      this.bone(m, 0, 0, ex, ey, 0, 1.6F, bone, false);
      this.bone(m, ex, ey, ex + 1.0F, ey - 3.2F, 0, 0.9F, 0xFFE8DCC4, false); // claw
      float[] deg = {-8, 26, 58, 88}, len = {15.5F, 16.5F, 15.0F, 12.0F};
      float[] tx = new float[5], ty = new float[5];
      for (int i = 0; i < 4; i++) {
         double a = Math.toRadians(90 - (90 - deg[i]) * open);
         tx[i] = ex + (float) Math.cos(a) * len[i];
         ty[i] = ey + (float) Math.sin(a) * len[i];
         this.bone(m, ex, ey, tx[i], ty[i], 0, 0.85F, bone, false);
         this.bone(m, tx[i], ty[i], tx[i] + (float) Math.cos(a) * 1.5F, ty[i] + (float) Math.sin(a) * 1.5F, 0, 0.5F, 0xFFE8DCC4, false);
      }
      tx[4] = 0.4F;
      ty[4] = 9.0F;
      for (int i = 0; i < 4; i++) {
         // the edge of the skin hangs in a curve between two finger tips
         float sx = i == 3 ? 0.0F : ex, sy = i == 3 ? 0.0F : ey;
         float mx = (tx[i] + tx[i + 1]) / 2 * 0.8F + (sx + ex) / 2 * 0.2F, my = (ty[i] + ty[i + 1]) / 2 * 0.8F + (sy + ey) / 2 * 0.2F;
         this.panel(m, 0.05F, ex, ey, tx[i], ty[i], mx, my, ex, ey, skin, false);
         this.panel(m, 0.05F, sx, sy, ex, ey, mx, my, tx[i + 1], ty[i + 1], skin2, false);
         this.bone(m, tx[i], ty[i], mx, my, 0.05F, 0.35F, accent, true);
         this.bone(m, mx, my, tx[i + 1], ty[i + 1], 0.05F, 0.35F, accent, true);
      }
   }

   /** Butterfly: two glowing lobes with a dark rim and light dots. */
   public void butterflyWing(int side, float spread, float size, int accent) {
      Matrix4f m = root(side, Math.max(spread, 0.25F), size);
      float[][] upper = {{0, 0}, {2.5F, -6.5F}, {7.0F, -11.0F}, {12.5F, -12.0F}, {15.0F, -9.0F}, {14.0F, -4.0F}, {10.5F, 0.0F}, {5.5F, 1.6F}};
      float[][] lower = {{0, 0.6F}, {5.5F, 2.0F}, {10.0F, 2.6F}, {11.5F, 6.0F}, {9.5F, 10.0F}, {6.0F, 12.2F}, {3.6F, 9.0F}, {1.4F, 5.0F}};
      int rim = 0xFF141016;
      for (float[][] lobe : new float[][][] {upper, lower}) {
         float cx = 0, cy = 0;
         for (float[] p : lobe) {
            cx += p[0] / lobe.length;
            cy += p[1] / lobe.length;
         }
         for (int i = 0; i < lobe.length; i++) {
            float[] a = lobe[i], b = lobe[(i + 1) % lobe.length];
            float k = 0.52F, ax = cx + (a[0] - cx) * k, ay = cy + (a[1] - cy) * k, bx = cx + (b[0] - cx) * k, by = cy + (b[1] - cy) * k;
            this.panel(m, 0, cx, cy, ax, ay, bx, by, cx, cy, shade(accent, 1.5F), true);
            this.panel(m, 0, ax, ay, a[0], a[1], b[0], b[1], bx, by, shade(accent, i % 2 == 0 ? 0.95F : 0.8F), true);
            this.bone(m, a[0], a[1], b[0], b[1], 0, 0.8F, rim, false);
            this.bone(m, cx * 0.35F, cy * 0.35F, a[0], a[1], 0, 0.3F, rim, false);
            if (i > 1 && i < 6) {
               float dx = cx + (a[0] - cx) * 0.86F, dy = cy + (a[1] - cy) * 0.86F;
               this.box(m, dx - 0.4F, dy - 0.4F, -0.35F, dx + 0.4F, dy + 0.4F, 0.35F, 0xFFFFFFFF, true);
            }
         }
      }
   }

   /** Energy: separate glowing blades that float behind you. */
   public void energyWing(int side, float spread, float size, int accent) {
      Matrix4f m = root(side, Math.max(spread, 0.75F), size);
      for (int i = 0; i < 6; i++) {
         float a = (float) Math.toRadians(-50 + i * 22 + 10 * (1 - spread)), len = 20.0F - Math.abs(i - 1.5F) * 2.6F;
         Matrix4f blade = new Matrix4f(m).translate(1.2F, 1.0F, 0.25F * i).rotateZ(a);
         this.panel(blade, 0, 4.0F, 0, 8.0F, -1.35F, len, 0, 8.0F, 1.35F, accent, true);
         this.panel(blade, 0.02F, 5.2F, 0, 8.2F, -0.55F, len - 2.5F, 0, 8.2F, 0.55F, 0xFFFFFFFF, true);
         this.box(new Matrix4f(blade).translate(len + 1.0F, 0, 0).rotateZ(0.785F), -0.4F, -0.4F, -0.4F, 0.4F, 0.4F, 0.4F, accent, true);
      }
   }

   private static Matrix4f around(float degrees, float radius, float y) {
      return new Matrix4f().rotateY((float) Math.toRadians(degrees)).translate(0, y, -radius);
   }

   /** Laurel wreath: leaves around the head, open at the front. */
   public void laurel(int metal, int accent) {
      for (int side = -1; side <= 1; side += 2) {
         for (int i = 0; i < 9; i++) {
            float deg = side * (14 + i * 20);
            Matrix4f at = around(deg, 5.35F, -6.6F);
            this.box(at, -1.0F, -0.25F, -0.25F, 1.0F, 0.25F, 0.25F, shade(metal, 0.65F), false);
            for (int k = -1; k <= 1; k += 2) {
               Matrix4f leaf = new Matrix4f(at).rotateZ(side * (k < 0 ? 2.45F : 0.7F)).rotateX(-0.25F * k);
               this.box(leaf, -0.55F, -2.5F, -0.2F, 0.55F, -0.3F, 0.2F, k < 0 ? metal : shade(metal, 0.86F), false);
               this.box(leaf, -0.28F, -3.1F, -0.18F, 0.28F, -2.5F, 0.18F, shade(metal, 1.1F), false);
            }
            if (i % 3 == 2) {
               this.box(at, -0.45F, -0.45F, -0.75F, 0.45F, 0.45F, 0.1F, accent, true);
            }
         }
      }
   }

   /** Two curved horns that get thinner towards their glowing tips. */
   public void horns(int metal, int accent) {
      for (int side = -1; side <= 1; side += 2) {
         Matrix4f m = new Matrix4f().scale(side, 1, 1).translate(3.2F, -7.4F, -2.0F).rotateZ(0.75F);
         for (int i = 0; i < 6; i++) {
            float r = 1.35F - i * 0.2F, len = 2.0F;
            this.box(m, -r, -len, -r, r, 0.2F, r, i == 5 ? accent : shade(metal, i % 2 == 0 ? 1.0F : 0.82F), i == 5);
            m.translate(0, -len + 0.1F, 0).rotateZ(-0.27F).rotateX(0.09F);
         }
      }
   }

   public void catEars(int metal, int accent) {
      for (int side = -1; side <= 1; side += 2) {
         Matrix4f m = new Matrix4f().scale(side, 1, 1).translate(2.6F, -8.0F, -0.6F).rotateZ(0.14F);
         for (int i = 0; i < 5; i++) {
            float half = 1.9F - i * 0.38F;
            this.box(m, -half, -0.8F * (i + 1), -0.6F, half, -0.8F * i + 0.02F, 0.6F, metal, false);
            if (i < 4) {
               this.box(m, -half + 0.55F, -0.8F * (i + 1) + 0.1F, -0.78F, half - 0.55F, -0.8F * i, -0.5F, accent, true);
            }
         }
      }
   }

   /** Ring of tall crystals; the tall ones stand at the front, the sides and the back. */
   public void ice(int metal, int accent) {
      for (int i = 0; i < 16; i++) {
         float tall = i % 4 == 0 ? 5.2F : i % 2 == 0 ? 3.4F : 2.1F;
         Matrix4f m = around(i * 22.5F, 5.2F, -7.2F);
         this.box(m, -1.1F, -0.5F, -0.4F, 1.1F, 0.6F, 0.4F, shade(metal, 0.8F), false);
         Matrix4f spike = new Matrix4f(m).rotateX(0.14F).rotateY(0.785F);
         this.box(spike, -0.6F, -tall, -0.6F, 0.6F, 0, 0.6F, i % 2 == 0 ? accent : shade(accent, 0.8F), true);
         this.box(spike, -0.3F, -tall - 0.9F, -0.3F, 0.3F, -tall, 0.3F, 0xFFFFFFFF, true);
      }
   }

   public void crown(Matrix4f head, int accent, int metal) {
      int dark = metal == 0xFFE6B84A
         ? 0xFF9C7425
         : 0xFF000000 | Math.round((metal >> 16 & 0xFF) * 0.8F) << 16 | Math.round((metal >> 8 & 0xFF) * 0.8F) << 8 | Math.round((metal & 0xFF) * 0.8F);
      Matrix4f m = new Matrix4f(head).translate(0.0F, -8.4F, 0.0F).rotateZ(0.05F);
      float r = 4.6F;
      float t = 0.8F;
      float top = -1.2F;
      float bottom = 0.9F;
      this.box(m, -r - t, top, -r - t, r + t, bottom, -r, metal, false);
      this.box(m, -r - t, top, r, r + t, bottom, r + t, metal, false);
      this.box(m, -r - t, top, -r, -r, bottom, r, metal, false);
      this.box(m, r, top, -r, r + t, bottom, r, metal, false);

      for (int side = 0; side < 4; side++) {
         Matrix4f s = new Matrix4f(m).rotateY((float)((Math.PI / 2) * side));
         this.box(s, -0.75F, top - 3.6F, -r - t, 0.75F, top, -r, metal, false);
         this.box(s, -0.6F, top - 4.8F, -r - t + 0.05F, 0.6F, top - 3.6F, -r - 0.05F, accent, true);

         for (int k = -1; k <= 1; k += 2) {
            this.box(s, k * 2.6F - 0.55F, top - 1.9F, -r - t, k * 2.6F + 0.55F, top, -r, dark, false);
         }

         this.box(s, -r - t - 0.2F, top - 2.4F, -r - t - 0.2F, -r + 0.2F, bottom + 0.2F, -r + 0.2F, metal, false);
         this.box(s, -r - t + 0.05F, top - 3.0F, -r - t + 0.05F, -r - 0.05F, top - 2.4F, -r - 0.05F, dark, false);
      }

      Matrix4f gem = new Matrix4f(m).translate(0.0F, (top + bottom) / 2.0F, -r - t - 0.2F).rotateZ((float) (Math.PI / 4));
      this.box(gem, -1.15F, -1.15F, -0.4F, 1.15F, 1.15F, 0.4F, accent, true);
   }

   /**
    * Adds a triangle mesh in the NLM1 layout (per triangle: three xyz corners, then the face normal, then two unused
    * floats; y up, head centre at the origin, pixel units), turned into head space (y down). Each triangle goes in as
    * a quad with its last corner doubled.
    */
   public void triangles(float[] data, int color, boolean bright) {
      int tris = data.length / 14;
      this.ensure(tris);
      for (int t = 0; t < tris; t++) {
         int o = t * 14;
         for (int k = 0; k < 4; k++) {
            int v = Math.min(k, 2);
            this.positions[this.quads * 12 + k * 3] = data[o + v * 3];
            this.positions[this.quads * 12 + k * 3 + 1] = -4.0F - data[o + v * 3 + 1];
            this.positions[this.quads * 12 + k * 3 + 2] = data[o + v * 3 + 2];
         }
         this.normals[this.quads * 3] = data[o + 9];
         this.normals[this.quads * 3 + 1] = -data[o + 10];
         this.normals[this.quads * 3 + 2] = data[o + 11];
         this.colors[this.quads] = color;
         this.glow[this.quads] = bright;
         this.quads++;
      }
   }

   /** Reads an NLM1 mesh from the jar ("models/hats/crown.bin"); null when it is missing or broken. */
   public static float[] load(String path) {
      try (java.io.InputStream in = AccessoryMesh.class.getResourceAsStream("/assets/caesar/" + path)) {
         if (in == null) {
            return null;
         }
         java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(in.readAllBytes()).order(java.nio.ByteOrder.LITTLE_ENDIAN);
         if (b.getInt() != 0x314D4C4E) {
            return null;
         }
         int tris = b.getInt();
         float[] out = new float[tris * 14];
         for (int i = 0; i < out.length; i++) {
            out[i] = b.getFloat();
         }
         return out;
      } catch (Exception e) {
         return null;
      }
   }
}
