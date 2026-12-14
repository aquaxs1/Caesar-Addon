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
      }

      g.dispose();
      return img;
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
