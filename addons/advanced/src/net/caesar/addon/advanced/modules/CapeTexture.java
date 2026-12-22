package net.caesar.addon.advanced.modules;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D.Double;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_12079.class_10726;
import net.minecraft.class_12079.class_12081;

/** Paints the animated Caesar cape (640x320 cape texture). Ported from SoberClient by Violet (GPL-3.0), with Caesar artwork. */
final class CapeTexture {
   private static final int S = 10;
   private static final int W = 640;
   private static final int H = 320;
   private static final int FACE_W = 100;
   private static final int FACE_H = 160;
   private static final class_2960 ID = class_2960.method_60655("caesar", "cape/caesar");
   private static final class_12081 ASSET = new class_10726(ID, ID);
   private static final long FRAME_MS = 80L;
   private static final String BOTTLE = "textures/cape/emblem.png";
   private static final String WORD = "textures/cape/word.png";
   private static final String BADGE = "textures/cape/wreath.png";
   private static final java.awt.Color SILVER = new java.awt.Color(232, 192, 96);
   private static final Map<String, BufferedImage> IMAGES = new HashMap<>();
   private static class_1043 texture;
   private static CapesModule.Style built;
   private static boolean builtMoving;
   private static long paintedAt;

   private CapeTexture() {
   }

   public static class_12081 asset(CapesModule.Style style, boolean effects) {
      long now = System.currentTimeMillis();
      if (texture == null) {
         texture = new class_1043(() -> "caesar cape", new class_1011(640, 320, true));
         class_310.method_1551().method_1531().method_4616(ID, texture);
         built = null;
      }

      boolean moving = effects && style != CapesModule.Style.Caesar && style != CapesModule.Style.Wordmark;
      if (style != built || moving != builtMoving || moving && now - paintedAt >= 80L) {
         paint(texture.method_4525(), style, moving ? now % 3600000L / 1000.0 : 1.2);
         texture.method_4524();
         built = style;
         builtMoving = moving;
         paintedAt = now;
      }

      return ASSET;
   }

   private static void paint(class_1011 image, CapesModule.Style style, double time) {
      if (image != null) {
         BufferedImage face = face(style, 100, 160, time);
         int edge = edge(style);
         image.method_4326(0, 0, 640, 320, edge);
         copy(image, face, 10, 10, 1.0F);
         copy(image, face, 120, 10, 0.45F);
         BufferedImage wing = new BufferedImage(100, 200, 2);
         Graphics2D g = wing.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
         g.drawImage(face, 0, 0, wing.getWidth(), wing.getHeight(), null);
         g.dispose();
         copy(image, wing, 240, 20, 1.0F);
         copy(image, wing, 360, 20, 0.8F);
      }
   }

   private static void copy(class_1011 image, BufferedImage src, int ox, int oy, float light) {
      int w = src.getWidth();
      int h = src.getHeight();
      int[] pixels = src.getRGB(0, 0, w, h, null, 0, w);

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int c = pixels[y * w + x];
            int r = Math.round((c >> 16 & 0xFF) * light);
            int gr = Math.round((c >> 8 & 0xFF) * light);
            int b = Math.round((c & 0xFF) * light);
            image.method_61941(ox + x, oy + y, 0xFF000000 | r << 16 | gr << 8 | b);
         }
      }
   }

   private static int edge(CapesModule.Style style) {
      return switch (style) {
         case Caesar, Drip, Wreath, Wordmark -> -15461354;
         case CaesarShine -> -13882318;
         case NeonEagle, Lightning -> -16185077;
         case NightSky -> -15987694;
         case Smoke -> -15198180;
         case Chrome -> -4933440;
         case Legion -> 0xFF5E0F14;
         case Galaxy, Synthwave -> 0xFF120A24;
         case Aurora -> 0xFF081420;
         case Lava -> 0xFF1C0A06;
         case Ocean -> 0xFF06283C;
         case Sakura -> 0xFFE6A3B6;
         case Matrix -> 0xFF030A05;
      };
   }

   private static BufferedImage image(String path) {
      BufferedImage cached = IMAGES.get(path);
      if (cached != null) {
         return cached;
      } else {
         BufferedImage loaded;
         try (InputStream stream = class_310.method_1551().method_1478().open(class_2960.method_60655("caesar", path))) {
            loaded = shrink(ImageIO.read(stream), 192);
         } catch (Exception var8) {
            
            loaded = new BufferedImage(1, 1, 2);
         }

         IMAGES.put(path, loaded);
         return loaded;
      }
   }

   private static BufferedImage shrink(BufferedImage image, int max) {
      while (Math.max(image.getWidth(), image.getHeight()) > max * 2) {
         BufferedImage half = new BufferedImage(Math.max(1, image.getWidth() / 2), Math.max(1, image.getHeight() / 2), 2);
         Graphics2D g = half.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
         g.drawImage(image, 0, 0, half.getWidth(), half.getHeight(), null);
         g.dispose();
         image = half;
      }

      return image;
   }

   /** Still picture of a cape's back for the style picker. */
   static BufferedImage preview(CapesModule.Style style) {
      return face(style, 100, 160, 0.0);
   }

   private static BufferedImage face(CapesModule.Style style, int w, int h, double t) {
      BufferedImage img = new BufferedImage(w, h, 2);
      Graphics2D g = img.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      Random rnd = new Random(31 + style.ordinal());
      float u = w / 200.0F;
      switch (style) {
         case Caesar:
            caesarBackground(g, w, h);
            stars(g, rnd, w, h, 30, u, 0.0, 0.6);
            glow(g, w * 0.5, h * 0.45, w * 0.55, new java.awt.Color(255, 255, 255, 55));
            draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.45, h * 0.68, 1.0F);
            border(g, w, h, silver(150), u);
            break;
         case Drip:
            caesarBackground(g, w, h);
            drops(g, w, h, u, t);
            glow(g, w * 0.5, h * 0.3, w * 0.55, new java.awt.Color(255, 255, 255, 45));
            draw(g, "textures/cape/word.png", w * 0.5, h * 0.3, w * 0.96, 1.0F);
            draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.66, h * 0.36, 0.9F);
            border(g, w, h, silver(140), u);
            break;
         case Wreath:
            caesarBackground(g, w, h);
            stars(g, rnd, w, h, 30, u, t, 0.5);
            AffineTransform saved = g.getTransform();
            g.rotate(t * 0.35, w * 0.5, h * 0.45);
            g.translate(w, 0);
            g.scale(-1.0, 1.0);
            draw(g, "textures/cape/wreath.png", w * 0.5, h * 0.45, w * 0.92, 1.0F);
            g.setTransform(saved);
            border(g, w, h, silver(140), u);
            break;
         case Wordmark:
            caesarBackground(g, w, h);
            glow(g, w * 0.5, h * 0.4, w * 0.6, new java.awt.Color(255, 255, 255, 50));
            draw(g, "textures/cape/word.png", w * 0.5, h * 0.4, w * 0.96, 1.0F);
            g.setColor(silver(120));
            g.setStroke(new BasicStroke(1.4F * u));
            g.drawLine(Math.round(w * 0.2F), Math.round(h * 0.62F), Math.round(w * 0.8F), Math.round(h * 0.62F));
            draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.78, h * 0.22, 0.85F);
            border(g, w, h, silver(140), u);
            break;
         case CaesarShine:
            g.setPaint(new GradientPaint(0.0F, 0.0F, new java.awt.Color(74, 74, 82), w, h, new java.awt.Color(18, 18, 22)));
            g.fillRect(0, 0, w, h);
            draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.45, h * 0.68, 1.0F);
            double sweep = t / 2.6 % 1.0 * 1.7 - 0.35;
            Polygon band = new Polygon(
               new int[]{(int)(w * (sweep - 0.25)), (int)(w * (sweep + 0.05)), (int)(w * (sweep + 0.35)), (int)(w * (sweep + 0.05))}, new int[]{0, 0, h, h}, 4
            );
            g.setPaint(
               new GradientPaint(
                  (float)(w * (sweep - 0.15)),
                  0.0F,
                  new java.awt.Color(255, 255, 255, 0),
                  (float)(w * (sweep + 0.1)),
                  0.0F,
                  new java.awt.Color(255, 255, 255, 130),
                  true
               )
            );
            g.fill(band);
            border(g, w, h, silver(130), u);
            break;
         case NeonEagle:
            g.setColor(new java.awt.Color(9, 9, 11));
            g.fillRect(0, 0, w, h);
            double flicker = 0.7 + 0.3 * Math.sin(t * 3.0) + (Math.sin(t * 23.0) > 0.96 ? -0.3 : 0.0);
            glow(g, w * 0.5, h * 0.45, w * 0.65, new java.awt.Color(255, 255, 255, clamp(80.0 * flicker)));
            draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.45, h * 0.72, (float)Math.max(0.25, Math.min(1.0, flicker)));
            neonFrame(g, w, h, u, flicker);
            break;
         case Lightning:
            g.setColor(new java.awt.Color(9, 9, 11));
            g.fillRect(0, 0, w, h);
            long strike = (long)Math.floor(t / 1.7);
            double phase = t / 1.7 - strike;
            double flash = phase < 0.18 ? 1.0 - phase / 0.18 : 0.0;
            if (flash > 0.0) {
               g.setColor(new java.awt.Color(220, 224, 235, (int)Math.round(55.0 * flash)));
               g.fillRect(0, 0, w, h);
               bolt(g, new Random(strike * 7919L), w, h, u, flash);
            }

            glow(g, w * 0.5, h * 0.45, w * 0.5, new java.awt.Color(255, 255, 255, clamp(50.0 + 120.0 * flash)));
            draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.45, h * 0.66, 1.0F);
            border(g, w, h, silver(clamp(100.0 + 120.0 * flash)), u);
            break;
         case NightSky:
            g.setPaint(new GradientPaint(0.0F, 0.0F, new java.awt.Color(6, 6, 9), 0.0F, h, new java.awt.Color(30, 30, 38)));
            g.fillRect(0, 0, w, h);
            stars(g, rnd, w, h, 70, u, t, 1.0);
            glow(g, w * 0.5, h * 0.45, w * 0.55, new java.awt.Color(255, 255, 255, clamp(70.0 + 50.0 * Math.sin(t * 1.6))));
            draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.45, h * 0.66, 1.0F);
            border(g, w, h, silver(120), u);
            break;
         case Smoke:
            g.setColor(new java.awt.Color(16, 16, 19));
            g.fillRect(0, 0, w, h);
            java.awt.Color[] smoke = new java.awt.Color[]{
               new java.awt.Color(200, 200, 210, 45), new java.awt.Color(150, 150, 160, 40), new java.awt.Color(240, 240, 245, 30)
            };

            for (int i = 0; i < 26; i++) {
               double bx = rnd.nextDouble() * w + Math.sin(t * 0.25 + i) * w * 0.08;
               double by = rnd.nextDouble() * h - (t * 0.04 * h + i * 13) % (h * 1.2) + h * 0.6;
               glow(g, bx, by, w * (0.25 + rnd.nextDouble() * 0.35), smoke[i % 3]);
            }

            stars(g, rnd, w, h, 40, u, 0.0, 0.0);
            glow(g, w * 0.5, h * 0.45, w * 0.5, new java.awt.Color(255, 255, 255, 60));
            draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.45, h * 0.66, 1.0F);
            border(g, w, h, silver(120), u);
            break;
         case Chrome:
            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  double v = (x * 0.6 + y) / (w * 0.6 + h) * 2.2 - t * 0.18;
                  double wave = 0.5 + 0.5 * Math.sin(v * Math.PI * 2.0);
                  int c = (int)Math.round(70.0 + 150.0 * Math.pow(wave, 2.2));
                  img.setRGB(x, y, 0xFF000000 | c << 16 | c << 8 | Math.min(255, c + 8));
               }
            }

            g.setPaint(new GradientPaint(0.0F, 0.0F, new java.awt.Color(255, 255, 255, 80), w, h, new java.awt.Color(0, 0, 0, 70)));
            g.fillRect(0, 0, w, h);
            glow(g, w * 0.5, h * 0.45, w * 0.5, new java.awt.Color(10, 10, 14, 120));
            draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.45, h * 0.66, 1.0F);
            border(g, w, h, new java.awt.Color(255, 255, 255, 170), u);
            break;
         case Legion:
            legion(g, w, h, u, t);
            break;
         case Galaxy:
         case Aurora:
         case Lava:
         case Ocean:
            field(img, style, w, h, t);
            if (style == CapesModule.Style.Galaxy || style == CapesModule.Style.Aurora) {
               stars(g, rnd, w, h, style == CapesModule.Style.Galaxy ? 80 : 45, u, t, 0.9);
            }
            if (style == CapesModule.Style.Ocean) {
               bubbles(g, rnd, w, h, u, t);
            }
            glow(g, w * 0.5, h * 0.45, w * 0.55, new java.awt.Color(0, 0, 0, 110));
            draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.45, h * 0.62, 1.0F);
            border(g, w, h, silver(130), u);
            break;
         case Sakura:
            sakura(g, rnd, w, h, u, t);
            break;
         case Matrix:
            matrix(g, w, h, t);
            glow(g, w * 0.5, h * 0.45, w * 0.55, new java.awt.Color(0, 12, 4, 190));
            draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.45, h * 0.6, 1.0F);
            border(g, w, h, new java.awt.Color(60, 230, 110, 150), u);
            break;
         case Synthwave:
            synthwave(g, rnd, w, h, u, t);
      }

      g.dispose();
      return img;
   }

   // ---- styles added with 2.2.4

   private static double noise(double x, double y) {
      int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
      double fx = x - xi, fy = y - yi;
      fx = fx * fx * (3 - 2 * fx);
      fy = fy * fy * (3 - 2 * fy);
      double a = hash(xi, yi), b = hash(xi + 1, yi), c = hash(xi, yi + 1), d = hash(xi + 1, yi + 1);
      return a + (b - a) * fx + (c - a) * fy + (a - b - c + d) * fx * fy;
   }

   private static double hash(int x, int y) {
      int n = x * 374761393 + y * 668265263;
      n = (n ^ n >>> 13) * 1274126177;
      return ((n ^ n >>> 16) & 0xFFFF) / 65535.0;
   }

   private static double cloud(double x, double y) {
      return noise(x, y) * 0.55 + noise(x * 2.1 + 7, y * 2.1 + 3) * 0.3 + noise(x * 4.3 + 1, y * 4.3 + 9) * 0.15;
   }

   private static int blend(int from, int to, double k) {
      k = Math.max(0.0, Math.min(1.0, k));
      int r = (int) ((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * k);
      int g = (int) ((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * k);
      int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * k);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   /** Backgrounds computed per pixel. */
   private static void field(BufferedImage img, CapesModule.Style style, int w, int h, double t) {
      int[] row = new int[w];
      for (int y = 0; y < h; y++) {
         double v = y / (double) h;
         for (int x = 0; x < w; x++) {
            double u = x / (double) w;
            row[x] = switch (style) {
               case Galaxy -> {
                  double c = cloud(u * 3 + t * 0.05, v * 5 - t * 0.03), d = cloud(u * 4 - t * 0.04 + 20, v * 6);
                  double band = Math.exp(-Math.pow((u - 0.5) * 1.3 + (v - 0.5) * 0.9, 2) * 9);
                  int base = blend(0x080614, 0x5A2A9C, c * band * 1.6);
                  yield blend(base, 0xE070D0, Math.max(0, d - 0.5) * 2.2 * band);
               }
               case Aurora -> {
                  double line = 0.35 + 0.1 * Math.sin(u * 5 + t * 0.7) + 0.05 * Math.sin(u * 13 - t * 1.1);
                  double k = v < line ? Math.exp(-(line - v) * 6.5) : Math.exp(-(v - line) * 22);
                  double rays = 0.6 + 0.4 * noise(u * 16 + t * 0.5, t * 0.3);
                  double line2 = 0.62 + 0.08 * Math.sin(u * 4 - t * 0.5 + 2), k2 = v < line2 ? Math.exp(-(line2 - v) * 8) : Math.exp(-(v - line2) * 24);
                  int base = blend(0x050B18, 0x0E2A3A, v);
                  yield blend(blend(base, 0x3CF0A0, k * rays), 0x9A5CFF, k2 * rays * 0.7);
               }
               case Lava -> {
                  double c = cloud(u * 4, v * 6 - t * 0.12), edge = Math.abs(cloud(u * 5 + 9, v * 7 + t * 0.1) - 0.5) * 2;
                  double hot = Math.pow(Math.max(0, 1 - edge * 3.4), 1.5) * (0.65 + 0.35 * Math.sin(t * 1.4 + c * 9));
                  yield blend(blend(blend(0x140808, 0x3A130A, c), 0xE8440C, hot * 1.4), 0xFFE070, hot * hot);
               }
               default -> { // ocean: light lines on water
                  double a = Math.abs(noise(u * 6 + t * 0.4, v * 9 - t * 0.2) - 0.5), b = Math.abs(noise(u * 6 - t * 0.35 + 40, v * 9 + t * 0.15) - 0.5);
                  double light = Math.pow(Math.max(0, 1 - (a + b) * 3.2), 2.5) * (1 - v * 0.7);
                  yield blend(blend(0x1790B4, 0x04243C, v), 0xBFF6FF, light);
               }
            };
         }
         img.setRGB(0, y, w, 1, row, 0, w);
      }
   }

   private static void bubbles(Graphics2D g, Random rnd, int w, int h, float u, double t) {
      for (int i = 0; i < 16; i++) {
         double x = rnd.nextDouble() * w, p = (rnd.nextDouble() + t * (0.05 + 0.07 * rnd.nextDouble())) % 1.0, r = (2.5 + rnd.nextDouble() * 5) * u;
         x += Math.sin(t * 1.5 + i) * 3 * u;
         g.setColor(new java.awt.Color(220, 250, 255, clamp(170 * Math.sin(Math.PI * p))));
         g.setStroke(new BasicStroke(1.2F * u));
         g.draw(new java.awt.geom.Ellipse2D.Double(x - r, h * (1 - p) - r, r * 2, r * 2));
      }
   }

   /** Red wool of a legion's standard with a gold hem and a laurel wreath around the eagle. */
   private static void legion(Graphics2D g, int w, int h, float u, double t) {
      g.setPaint(new GradientPaint(0, 0, new java.awt.Color(168, 26, 34), 0, h, new java.awt.Color(104, 12, 20)));
      g.fillRect(0, 0, w, h);
      for (int i = 0; i < 7; i++) { // folds of the cloth
         double x = w * (i + 0.5) / 7 + Math.sin(t * 0.9 + i) * 2 * u, r = w / 11.0;
         g.setPaint(new GradientPaint((float) (x - r), 0, new java.awt.Color(0, 0, 0, 0), (float) x, 0, new java.awt.Color(0, 0, 0, 44), true));
         g.fill(new java.awt.geom.Rectangle2D.Double(x - r, 0, r * 2, h));
      }
      g.setColor(silver(255));
      g.setStroke(new BasicStroke(2.4F * u));
      int m = Math.round(9 * u);
      g.drawRect(m, m, w - 1 - 2 * m, h - 1 - 2 * m);
      int y = Math.round(h - 34 * u), step = Math.round(20 * u);
      g.setStroke(new BasicStroke(2.2F * u));
      for (int x = m + Math.round(3 * u); x + step <= w - m; x += step) { // meander
         int a = Math.round(4 * u), b = Math.round(11 * u), c = Math.round(16 * u);
         g.drawPolyline(new int[] {x, x, x + c, x + c, x + a + a, x + a + a, x + b}, new int[] {y + c, y, y, y + b, y + b, y + Math.round(6 * u), y + Math.round(6 * u)}, 7);
         g.drawLine(x + c, y + c, x + step, y + c);
      }
      draw(g, "textures/cape/wreath.png", w * 0.5, h * 0.4, w * 0.86, 1.0F);
      java.awt.Font f = new java.awt.Font(java.awt.Font.SERIF, java.awt.Font.BOLD, Math.round(34 * u));
      g.setFont(f);
      String s = "S P Q R";
      int tw = g.getFontMetrics().stringWidth(s);
      g.setColor(new java.awt.Color(0, 0, 0, 90));
      g.drawString(s, (w - tw) / 2.0F + 1, h * 0.76F + 1);
      g.setColor(silver(255));
      g.drawString(s, (w - tw) / 2.0F, h * 0.76F);
   }

   private static void sakura(Graphics2D g, Random rnd, int w, int h, float u, double t) {
      g.setPaint(new GradientPaint(0, 0, new java.awt.Color(255, 226, 232), 0, h, new java.awt.Color(226, 134, 164)));
      g.fillRect(0, 0, w, h);
      glow(g, w * 0.68, h * 0.24, w * 0.4, new java.awt.Color(255, 255, 255, 210));
      g.setStroke(new BasicStroke(5 * u, 1, 1));
      g.setColor(new java.awt.Color(84, 48, 56));
      Path2D branch = new java.awt.geom.Path2D.Double();
      branch.moveTo(-5, h * 0.1);
      branch.curveTo(w * 0.25, h * 0.2, w * 0.5, h * 0.08, w * 0.9, h * 0.17);
      g.draw(branch);
      g.setStroke(new BasicStroke(3 * u, 1, 1));
      g.draw(new java.awt.geom.QuadCurve2D.Double(w * 0.3, h * 0.15, w * 0.45, h * 0.24, w * 0.62, h * 0.27));
      for (int i = 0; i < 46; i++) {
         double p = rnd.nextDouble(), x = w * p * 0.95, y = h * (0.12 + 0.05 * Math.sin(p * 6)) + (rnd.nextDouble() - 0.45) * h * 0.13;
         flower(g, x, y, (5 + rnd.nextDouble() * 5) * u, rnd.nextDouble() * 6, rnd.nextInt(3));
      }
      draw(g, "textures/cape/emblem.png", w * 0.5, h * 0.58, h * 0.46, 1.0F);
      for (int i = 0; i < 22; i++) { // falling petals
         double p = (rnd.nextDouble() + t * (0.06 + rnd.nextDouble() * 0.05)) % 1.0, x = (rnd.nextDouble() * w + Math.sin(t * 1.1 + i) * 9 * u + p * 26 * u) % w;
         AffineTransform saved = g.getTransform();
         g.translate(x, p * h);
         g.rotate(t * (0.8 + i % 3 * 0.4) + i);
         g.setColor(new java.awt.Color(255, 240, 245, 225));
         g.fill(new java.awt.geom.Ellipse2D.Double(-4 * u, -2 * u, 8 * u, 4 * u));
         g.setTransform(saved);
      }
      border(g, w, h, new java.awt.Color(255, 255, 255, 190), u);
   }

   private static void flower(Graphics2D g, double x, double y, double r, double turn, int tone) {
      g.setColor(tone == 0 ? new java.awt.Color(255, 246, 249) : tone == 1 ? new java.awt.Color(255, 196, 214) : new java.awt.Color(244, 158, 186));
      for (int k = 0; k < 5; k++) {
         double a = turn + k * Math.PI * 2 / 5, px = x + Math.cos(a) * r * 0.6, py = y + Math.sin(a) * r * 0.6;
         g.fill(new java.awt.geom.Ellipse2D.Double(px - r * 0.45, py - r * 0.45, r * 0.9, r * 0.9));
      }
      g.setColor(new java.awt.Color(214, 84, 124));
      g.fill(new java.awt.geom.Ellipse2D.Double(x - r * 0.22, y - r * 0.22, r * 0.44, r * 0.44));
   }

   /** Falling columns of small pixel signs. */
   private static void matrix(Graphics2D g, int w, int h, double t) {
      g.setColor(new java.awt.Color(2, 9, 4));
      g.fillRect(0, 0, w, h);
      int cell = 5, rows = h / 6 + 1;
      for (int col = 0; col < w / cell; col++) {
         double speed = 5 + hash(col, 1) * 9, head = (t * speed + hash(col, 2) * 60) % (rows + 18);
         for (int r = 0; r < rows; r++) {
            double d = head - r;
            if (d < 0 || d > 17) {
               continue;
            }
            int bits = (int) (hash(col * 31 + r, (int) (t * 2 + hash(r, col) * 5)) * 4095);
            int rgb = d < 1 ? 0xFFD8FFE4 : blend(0x34E070, 0x04280F, d / 17);
            for (int k = 0; k < 12; k++) {
               if ((bits >> k & 1) != 0) {
                  g.setColor(new java.awt.Color(rgb));
                  g.fillRect(col * cell + k % 3 + 1, r * 6 + k / 3, 1, 1);
               }
            }
         }
      }
   }

   private static void synthwave(Graphics2D g, Random rnd, int w, int h, float u, double t) {
      float horizon = h * 0.6F;
      g.setPaint(new GradientPaint(0, 0, new java.awt.Color(18, 8, 44), 0, horizon, new java.awt.Color(150, 30, 120)));
      g.fillRect(0, 0, w, h);
      stars(g, rnd, w, Math.round(horizon * 0.7F), 34, u, t, 0.9);
      double r = w * 0.34, cx = w * 0.5, cy = horizon - r * 0.75;
      glow(g, cx, cy, r * 1.6, new java.awt.Color(255, 90, 160, 110));
      g.setPaint(new GradientPaint(0, (float) (cy - r), new java.awt.Color(255, 224, 110), 0, (float) (cy + r), new java.awt.Color(255, 50, 140)));
      java.awt.geom.Area sun = new java.awt.geom.Area(new java.awt.geom.Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
      for (int i = 0; i < 6; i++) { // the dark lines wander down through the sun
         double p = (i + t * 0.25) % 6 / 6;
         sun.subtract(new java.awt.geom.Area(new java.awt.geom.Rectangle2D.Double(0, cy + r * p, w, r * 0.13 * p + 0.6)));
      }
      g.fill(sun);
      draw(g, "textures/cape/emblem.png", cx, cy, r * 1.75, 1.0F);
      g.setColor(new java.awt.Color(14, 5, 32));
      g.fill(new java.awt.geom.Rectangle2D.Double(0, horizon, w, h - horizon));
      g.setStroke(new BasicStroke(1.5F * u));
      for (int i = 0; i < 11; i++) {
         double z = (i + t * 0.8 % 1.0) / 11, y = horizon + (h - horizon) * z * z;
         g.setColor(new java.awt.Color(80, 230, 255, clamp(60 + 190 * z)));
         g.draw(new java.awt.geom.Line2D.Double(0, y, w, y));
      }
      g.setColor(new java.awt.Color(80, 230, 255, 170));
      for (int i = -9; i <= 9; i++) {
         g.draw(new java.awt.geom.Line2D.Double(cx + i * w * 0.07, horizon, cx + i * w * 0.34, h));
      }
      border(g, w, h, new java.awt.Color(255, 90, 190, 170), u);
   }

   private static java.awt.Color silver(int alpha) {
      return new java.awt.Color(SILVER.getRed(), SILVER.getGreen(), SILVER.getBlue(), clamp(alpha));
   }

   private static int clamp(double value) {
      return (int)Math.round(Math.max(0.0, Math.min(255.0, value)));
   }

   private static void caesarBackground(Graphics2D g, int w, int h) {
      g.setPaint(
         new RadialGradientPaint(
            new Double(w * 0.5, h * 0.4),
            h * 0.75F,
            new float[]{0.0F, 1.0F},
            new java.awt.Color[]{new java.awt.Color(92, 22, 28), new java.awt.Color(14, 6, 8)}
         )
      );
      g.fillRect(0, 0, w, h);
   }

   private static void drops(Graphics2D g, int w, int h, float u, double t) {
      Random rnd = new Random(77L);

      for (int i = 0; i < 9; i++) {
         double x = w * (0.12 + rnd.nextDouble() * 0.76);
         double speed = 0.18 + rnd.nextDouble() * 0.22;
         double phase = (t * speed + rnd.nextDouble()) % 1.0;
         double y = h * (0.38 + phase * 0.62);
         double size = (5.0 + rnd.nextDouble() * 4.0) * u * (0.6 + 0.4 * (1.0 - phase));
         int alpha = clamp(220.0 * (1.0 - phase * phase));
         g.setColor(silver(alpha / 3));
         g.setStroke(new BasicStroke((float)(size * 0.35), 1, 1));
         g.draw(new java.awt.geom.Line2D.Double(x, h * 0.36, x, y - size));
         g.setColor(silver(alpha));
         g.fill(new java.awt.geom.Ellipse2D.Double(x - size * 0.5, y - size, size, size * 1.3));
         g.setColor(new java.awt.Color(255, 255, 255, alpha));
         g.fill(new java.awt.geom.Ellipse2D.Double(x - size * 0.22, y - size * 0.75, size * 0.28, size * 0.36));
      }
   }

   private static void stars(Graphics2D g, Random rnd, int w, int h, int count, float u, double t, double twinkleAmount) {
      for (int i = 0; i < count; i++) {
         double sx = rnd.nextDouble() * w;
         double sy = rnd.nextDouble() * h;
         double phase = rnd.nextDouble() * Math.PI * 2.0;
         double speed = 1.2 + rnd.nextDouble() * 2.0;
         float size = (0.6F + rnd.nextFloat() * 2.0F) * u;
         double twinkle = 1.0 - twinkleAmount * (0.5 - 0.5 * Math.sin(t * speed + phase));
         g.setColor(new java.awt.Color(240, 240, 246, (int)Math.round((90 + rnd.nextInt(165)) * twinkle)));
         g.fill(new java.awt.geom.Ellipse2D.Double(sx, sy, size, size));
      }
   }

   private static void bolt(Graphics2D g, Random rnd, int w, int h, float u, double flash) {
      Path2D path = new java.awt.geom.Path2D.Double();
      double x = w * (0.2 + rnd.nextDouble() * 0.6);
      double y = 0.0;
      path.moveTo(x, y);

      while (y < h) {
         y += h * (0.06 + rnd.nextDouble() * 0.08);
         x += w * (rnd.nextDouble() - 0.5) * 0.35;
         path.lineTo(x, y);
      }

      for (int pass = 0; pass < 3; pass++) {
         float width = (pass == 0 ? 9.0F : (pass == 1 ? 4.0F : 1.5F)) * u;
         int alpha = (int)Math.round((pass == 0 ? 50 : (pass == 1 ? 120 : 255)) * flash);
         g.setColor(pass == 2 ? new java.awt.Color(255, 255, 255, alpha) : silver(alpha));
         g.setStroke(new BasicStroke(width, 1, 1));
         g.draw(path);
      }
   }

   private static void neonFrame(Graphics2D g, int w, int h, float u, double flicker) {
      g.setColor(new java.awt.Color(255, 255, 255, clamp(55.0 * flicker)));
      g.setStroke(new BasicStroke(6.0F * u));
      g.drawRect(Math.round(8.0F * u), Math.round(8.0F * u), w - 1 - Math.round(16.0F * u), h - 1 - Math.round(16.0F * u));
      g.setColor(new java.awt.Color(245, 245, 250, clamp(220.0 * flicker)));
      g.setStroke(new BasicStroke(1.6F * u));
      g.drawRect(Math.round(8.0F * u), Math.round(8.0F * u), w - 1 - Math.round(16.0F * u), h - 1 - Math.round(16.0F * u));
   }

   private static void border(Graphics2D g, int w, int h, java.awt.Color color, float u) {
      g.setColor(color);
      g.setStroke(new BasicStroke(2.0F * u));
      g.drawRect(Math.round(u), Math.round(u), w - 1 - Math.round(2.0F * u), h - 1 - Math.round(2.0F * u));
   }

   private static void glow(Graphics2D g, double cx, double cy, double r, java.awt.Color c) {
      g.setPaint(
         new RadialGradientPaint(
            new Double(cx, cy), (float)r, new float[]{0.0F, 1.0F}, new java.awt.Color[]{c, new java.awt.Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}
         )
      );
      g.fill(new java.awt.geom.Ellipse2D.Double(cx - r, cy - r, r * 2.0, r * 2.0));
   }

   private static void draw(Graphics2D g, String path, double cx, double cy, double size, float opacity) {
      BufferedImage image = image(path);
      double scale = Math.min(size / Math.max(image.getWidth(), image.getHeight()), 86.0 / image.getWidth());
      double dw = image.getWidth() * scale;
      double dh = image.getHeight() * scale;
      g.setComposite(AlphaComposite.getInstance(3, Math.max(0.0F, Math.min(1.0F, opacity))));
      g.drawImage(image, (int)Math.round(cx - dw / 2.0), (int)Math.round(cy - dh / 2.0), (int)Math.round(dw), (int)Math.round(dh), null);
      g.setComposite(AlphaComposite.SrcOver);
   }
}
