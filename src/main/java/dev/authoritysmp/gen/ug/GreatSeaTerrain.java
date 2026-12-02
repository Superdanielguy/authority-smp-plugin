package dev.authoritysmp.gen.ug;

public final class GreatSeaTerrain {
   public static final double OCEAN_X_MAX = -250821.0;
   public static final double OCEAN_X_MIN = -1000000.0;
   public static final double OCEAN_Z_MIN = -350000.0;
   public static final double OCEAN_Z_MAX = 350000.0;
   public static final double DOWN_SLOPE_W = 485.5;
   public static final double UP_SLOPE_W = 335.5;
   public static final double BEACH_WIDTH = 821.0;
   public static final double BEACH_START = -250000.0;
   public static final double PEAK_X = -250335.5;
   public static final double BEACH_END = -250821.0;
   public static final double FAR_BEACH_OCEAN_EDGE = -1000000.0;
   public static final double FAR_BEACH_PEAK_X = -1000485.5;
   public static final double FAR_BEACH_END = -1000821.0;
   public static final double NORTH_BEACH_INLAND = -350821.0;
   public static final double SOUTH_BEACH_INLAND = 350821.0;
   public static final double SEA_LEVEL = 63.0;
   public static final double PEAK_HEIGHT = 72.0;
   public static final double OCEAN_FLOOR = 37.0;

   private GreatSeaTerrain() {
   }

   private static double fade(double t) {
      return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
   }

   private static double lerp(double t, double a, double b) {
      return a + t * (b - a);
   }

   private static double grad2D(int hash, double x, double z) {
      int h = hash & 7;
      double u = h < 4 ? x : z;
      double v = h < 4 ? z : x;
      return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
   }

   private static double grad3D(int hash, double x, double y, double z) {
      int h = hash & 15;
      double u = h < 8 ? x : y;
      double v = h < 4 ? y : (h != 12 && h != 14 ? z : x);
      return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
   }

   private static int hashCoord(int x, int z, long seed) {
      long h = seed ^ x * -7046029254386353131L;
      h ^= z * 7809847782465536322L;
      h = (h ^ h >>> 30) * -4658895280553007687L;
      h = (h ^ h >>> 27) * -7723592293110705685L;
      return (int)(h ^ h >>> 31);
   }

   private static int hashCoord3D(int x, int y, int z, long seed) {
      long h = seed ^ x * -7046029254386353131L;
      h ^= y * -8796714885883575311L;
      h ^= z * 7809847782465536322L;
      h = (h ^ h >>> 30) * -4658895280553007687L;
      h = (h ^ h >>> 27) * -7723592293110705685L;
      return (int)(h ^ h >>> 31);
   }

   public static double noise2D(double x, double z, long seed) {
      int xi = (int)Math.floor(x);
      int zi = (int)Math.floor(z);
      double xf = x - xi;
      double zf = z - zi;
      double u = fade(xf);
      double v = fade(zf);
      double n00 = grad2D(hashCoord(xi, zi, seed), xf, zf);
      double n10 = grad2D(hashCoord(xi + 1, zi, seed), xf - 1.0, zf);
      double n01 = grad2D(hashCoord(xi, zi + 1, seed), xf, zf - 1.0);
      double n11 = grad2D(hashCoord(xi + 1, zi + 1, seed), xf - 1.0, zf - 1.0);
      return lerp(v, lerp(u, n00, n10), lerp(u, n01, n11));
   }

   public static double noise3D(double x, double y, double z, long seed) {
      int xi = (int)Math.floor(x);
      int yi = (int)Math.floor(y);
      int zi = (int)Math.floor(z);
      double xf = x - xi;
      double yf = y - yi;
      double zf = z - zi;
      double u = fade(xf);
      double v = fade(yf);
      double w = fade(zf);
      double n000 = grad3D(hashCoord3D(xi, yi, zi, seed), xf, yf, zf);
      double n100 = grad3D(hashCoord3D(xi + 1, yi, zi, seed), xf - 1.0, yf, zf);
      double n010 = grad3D(hashCoord3D(xi, yi + 1, zi, seed), xf, yf - 1.0, zf);
      double n110 = grad3D(hashCoord3D(xi + 1, yi + 1, zi, seed), xf - 1.0, yf - 1.0, zf);
      double n001 = grad3D(hashCoord3D(xi, yi, zi + 1, seed), xf, yf, zf - 1.0);
      double n101 = grad3D(hashCoord3D(xi + 1, yi, zi + 1, seed), xf - 1.0, yf, zf - 1.0);
      double n011 = grad3D(hashCoord3D(xi, yi + 1, zi + 1, seed), xf, yf - 1.0, zf - 1.0);
      double n111 = grad3D(hashCoord3D(xi + 1, yi + 1, zi + 1, seed), xf - 1.0, yf - 1.0, zf - 1.0);
      double x00 = lerp(u, n000, n100);
      double x10 = lerp(u, n010, n110);
      double x01 = lerp(u, n001, n101);
      double x11 = lerp(u, n011, n111);
      double y0 = lerp(v, x00, x10);
      double y1 = lerp(v, x01, x11);
      return lerp(w, y0, y1);
   }

   private static double smoothstep(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      return t * t * (3.0 - 2.0 * t);
   }

   public static double computeNoise(double x, double z) {
      double wx = noise2D(x / 700.0, z / 400.0, 1337L) * 200.0 + noise2D(x / 320.0, z / 200.0, 1338L) * 80.0;
      double wz = noise2D(x / 600.0, z / 350.0, 7331L) * 160.0 + noise2D(x / 280.0, z / 180.0, 7332L) * 60.0;
      double nx = x + wx;
      double nz = z + wz;
      double megaDune = noise2D(nx / 800.0, nz / 90.0, 42L) * 9.0;
      double largeDune = noise2D(nx / 450.0, nz / 55.0, 123L) * 5.0;
      double medDetail = noise2D(nx / 440.0, nz / 60.0, 456L) * 2.8;
      double fineDetail = noise2D(nx / 200.0, nz / 30.0, 789L) * 1.3;
      double micro = noise2D(nx / 90.0, nz / 16.0, 1010L) * 0.5;
      double hillLarge = noise2D(nx / 900.0, nz / 900.0, 314L) * 12.0;
      double hillMedium = noise2D(nx / 450.0, nz / 450.0, 271L) * 6.0;
      double rawBulge1 = noise2D(nx / 350.0, nz / 350.0, 5551L);
      double rawBulge2 = noise2D(nx / 200.0, nz / 200.0, 5552L);
      double slopeBulge = Math.pow(Math.max(0.0, rawBulge1), 2.0) * 25.0 + Math.pow(Math.max(0.0, rawBulge2), 2.0) * 15.0;
      return megaDune + largeDune + medDetail + fineDetail + micro + hillLarge + hillMedium + slopeBulge;
   }

   private static double beachHeightFromDist(double inlandDist, double[] envelopeOut) {
      if (inlandDist <= 485.5) {
         double t = inlandDist / 485.5;
         double tRev = 1.0 - t;
         double smoothT = tRev * 0.85 + Math.pow(tRev, 2.0) * 0.15;
         double peakY = 135.0;
         if (envelopeOut != null) {
            envelopeOut[0] = Math.cos(tRev * Math.PI / 2.0);
         }

         return peakY - smoothT * (peakY - 37.0);
      } else {
         double t = (inlandDist - 485.5) / 335.5;
         double tFwd = 1.0 - t;
         double smoothT = 0.5 - 0.5 * Math.cos(tFwd * Math.PI);
         if (envelopeOut != null) {
            envelopeOut[0] = Math.sin(tFwd * Math.PI / 2.0);
         }

         return 63.0 + smoothT * 72.0;
      }
   }

   public static boolean inGreatSeaZone(double x, double z) {
      boolean inXRange = x <= -250000.0 && x >= -1000821.0;
      boolean inZRange = z >= -350821.0 && z <= 350821.0;
      return inXRange && inZRange;
   }

   public static double computeHeight(double x, double z) {
      double noiseVal = computeNoise(x, z);
      double dxEast = -250821.0 - x;
      double dxWest = x - -1000000.0;
      double dzNorth = z - -350000.0;
      double dzSouth = 350000.0 - z;
      boolean inOcean = dxEast > 0.0 && dxWest > 0.0 && dzNorth > 0.0 && dzSouth > 0.0;
      if (inOcean) {
         double oceanNoise = noise2D(x / 140.0, z / 80.0, 5555L) * 3.0 + noise2D(x / 60.0, z / 35.0, 5556L) * 1.5;
         return 37.0 + oceanNoise;
      } else {
         double idEast = -dxEast;
         double idWest = -dxWest;
         double idNorth = -dzNorth;
         double idSouth = -dzSouth;
         double bestHeight = Double.MAX_VALUE;
         double bestEnvelope = 0.0;
         double bestDist = Double.MAX_VALUE;
         boolean isEast = false;
         boolean isWest = false;
         double[] env = new double[1];
         if (idEast >= 0.0 && idEast <= 821.0) {
            double h = beachHeightFromDist(idEast, env);
            if (h < bestHeight) {
               bestHeight = h;
               bestEnvelope = env[0];
               bestDist = idEast;
               isEast = true;
               isWest = false;
            }
         }

         if (idWest >= 0.0 && idWest <= 821.0) {
            double h = beachHeightFromDist(idWest, env);
            if (h < bestHeight) {
               bestHeight = h;
               bestEnvelope = env[0];
               bestDist = idWest;
               isEast = false;
               isWest = true;
            }
         }

         if (idNorth >= 0.0 && idNorth <= 821.0) {
            double h = beachHeightFromDist(idNorth, env);
            if (h < bestHeight) {
               bestHeight = h;
               bestEnvelope = env[0];
               bestDist = idNorth;
               isEast = false;
               isWest = false;
            }
         }

         if (idSouth >= 0.0 && idSouth <= 821.0) {
            double h = beachHeightFromDist(idSouth, env);
            if (h < bestHeight) {
               bestHeight = h;
               bestEnvelope = env[0];
               bestDist = idSouth;
               isEast = false;
               isWest = false;
            }
         }

         if (bestHeight == Double.MAX_VALUE) {
            return 63.0;
         } else {
            double heightAboveSea = bestHeight - 63.0;
            double stepSize = 5.0;
            double mod = (heightAboveSea % stepSize + stepSize) % stepSize;
            double stepFraction = mod / stepSize;
            double edgeFade = Math.sin(stepFraction * Math.PI);
            double wx = x + Math.sin(z / 25.0) * 15.0 + noise2D(x / 100.0, z / 100.0, 1234L) * 20.0;
            double wz = z + Math.cos(x / 25.0) * 15.0 + noise2D(x / 100.0, z / 100.0, 4321L) * 20.0;
            double randomMask = Math.max(0.0, (noise2D(wx / 45.0, wz / 45.0, 9911L) + 0.15) * 2.5);
            randomMask = Math.min(1.0, randomMask);
            double finalBlend = randomMask * edgeFade;
            double terraceHeight = 63.0 + Math.floor(heightAboveSea / stepSize) * stepSize + stepSize / 2.0;
            double var76 = bestHeight * (1.0 - finalBlend) + terraceHeight * finalBlend;
            double noiseScale = 0.25 + 0.75 * bestEnvelope;
            double height = var76 + noiseVal * noiseScale;
            if (bestDist < 30.0) {
               double blend = smoothstep((30.0 - bestDist) / 30.0);
               double oceanEdgeNoise = noise2D(x / 140.0, z / 80.0, 5555L) * 3.0 + noise2D(x / 60.0, z / 35.0, 5556L) * 1.5;
               height = height * (1.0 - blend) + (37.0 + oceanEdgeNoise) * blend;
            }

            return height;
         }
      }
   }

   public static double inlandBlendFactor(double x, double z) {
      double idEast = -250000.0 - x;
      double idWest = x - -1000821.0;
      double idNorth = -350000.0 - z + 821.0;
      double idSouth = z - 350000.0 + 821.0;
      double minDist = Double.MAX_VALUE;
      if (x >= -250821.0 && x <= -250000.0) {
         minDist = Math.min(minDist, -250000.0 - x);
      }

      if (x <= -1000000.0 && x >= -1000821.0) {
         minDist = Math.min(minDist, x - -1000821.0);
      }

      if (z <= -350000.0 && z >= -350821.0) {
         minDist = Math.min(minDist, z - -350821.0);
      }

      if (z >= 350000.0 && z <= 350821.0) {
         minDist = Math.min(minDist, 350821.0 - z);
      }

      if (minDist == Double.MAX_VALUE) {
         return 1.0;
      } else {
         double progress = minDist / 164.20000000000002;
         return Math.min(1.0, Math.max(0.0, progress));
      }
   }

   public static double inlandBlendFactor(double x) {
      return inlandBlendFactor(x, 0.0);
   }
}
