package sgdc.dc.coverage;

import sgdc.dc.input.Input;
import sgdc.dc.predicates.Predicate;
import sgdc.dc.predicates.sets.PredicateBitSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * One fixed sample for a search. Draw uniform ordered pairs with replacement,
 * excluding self-pairs. Only predicate bitmaps are materialized lazily.
 * CoverageProvider serializes access to the bitmap cache.
 */
final class PairSample {
    private final int[] left;
    private final int[] right;
    private final List<long[]> bitmaps = new ArrayList<>();

    PairSample(Input input, long seed, int count) {
        int rows = input.getLineCount();
        int size = rows >= 2 ? count : 0;
        left = new int[size];
        right = new int[size];
        Random random = new Random(seed);
        for (int j = 0; j < size; j++) {
            int t = random.nextInt(rows);
            int s = random.nextInt(rows - 1);
            left[j] = t;
            right[j] = s >= t ? s + 1 : s;
        }
    }

    boolean isEmpty() {
        return left.length == 0;
    }

    int size() {
        return left.length;
    }

    int words() {
        return (size() + 63) >>> 6;
    }

    /** Bit j records predicate truth on draw j. Unused high bits are zero. */
    long[] bitmap(int predicateIndex) {
        while (bitmaps.size() <= predicateIndex) bitmaps.add(null);
        long[] bm = bitmaps.get(predicateIndex);
        if (bm == null) {
            bm = new long[words()];
            Predicate p = PredicateBitSet.getPredicate(predicateIndex);
            for (int j = 0; j < size(); j++) {
                if (p.satisfies(left[j], right[j])) bm[j >>> 6] |= 1L << (j & 63);
            }
            bitmaps.set(predicateIndex, bm);
        }
        return bm;
    }
}
