package me.ichun.mods.mobdismemberment.common.core;

public final class DismemberSettings {
   public static final int UNLIMITED = -1;
   public static final int DEFAULT_MAX_PIECES = 7;
   public static final int SAFETY_MAX_PIECES = 4096;
   public static volatile int maxPieces = 7;
   public static volatile int pieceMultiplier = 1;

   private DismemberSettings() {
   }

   public static int resolvePieceCount(int availableParts) {
      if (availableParts <= 0) {
         return 0;
      } else {
         int budget = maxPieces < 0 ? availableParts : Math.min(maxPieces, availableParts);
         if (budget <= 0) {
            return 0;
         } else {
            long wanted = (long)budget * Math.max(1, pieceMultiplier);
            return (int)Math.min(wanted, 4096L);
         }
      }
   }
}
