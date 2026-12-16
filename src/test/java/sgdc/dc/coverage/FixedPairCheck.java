package sgdc.dc.coverage;

import ch.javasoft.bitset.IBitSet;
import ch.javasoft.bitset.LongBitSet;
import sgdc.dc.input.Input;
import sgdc.dc.input.RelationalInput;
import sgdc.dc.predicates.Predicate;
import sgdc.dc.predicates.PredicateBuilder;
import sgdc.dc.predicates.sets.PredicateBitSet;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Standalone regression check. Pass a CSV path, e.g. rerun/data/airport.csv. */
public class FixedPairCheck {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    public static void main(String[] args) throws Exception {
        Input input = new Input(new RelationalInput(new File(args[0])), 2000, -1);
        PredicateBuilder pb = new PredicateBuilder(input, true, 0.15d);
        List<Predicate> ps = new ArrayList<>(pb.getPredicates());
        ps.sort(Comparator.comparing(Predicate::toString));
        for (Predicate p : ps) PredicateBitSet.getIndex(p);
        check(ps.size() >= 3 && input.getLineCount() >= 2, "insufficient test data");
        for (int n : new int[]{1, 63, 64, 65, 10000, 10001}) {
            verify(input, pb, ps, n, 17L);
        }
    }

    private static void verify(Input input, PredicateBuilder pb, List<Predicate> ps, int n, long seed) {
        PairSample sample = new PairSample(input, seed, n);
        CoverageProvider provider = new CoverageProvider(input, pb, n, seed);
        check(sample.size() == n && sample.words() == (n + 63) / 64, "sample size");
        int count = Math.min(24, ps.size());
        int[] indices = new int[count];
        boolean[][] truth = new boolean[count][n];
        Random random = new Random(seed);
        for (int j = 0; j < n; j++) {
            int left = random.nextInt(input.getLineCount());
            int right = random.nextInt(input.getLineCount() - 1);
            if (right >= left) right++;
            for (int i = 0; i < count; i++) truth[i][j] = ps.get(i).satisfies(left, right);
        }
        for (int i = 0; i < count; i++) {
            indices[i] = PredicateBitSet.getIndex(ps.get(i));
            long[] bits = sample.bitmap(indices[i]);
            for (int j = 0; j < bits.length * 64; j++) {
                boolean actual = (bits[j / 64] & (1L << (j % 64))) != 0;
                check(actual == (j < n && truth[i][j]), "bitmap mismatch or nonzero padding");
            }
        }
        int minAccepted = n;
        for (int i = 0; i < count; i++) {
            for (int h = i + 1; h < count; h++) {
                int[] path = {i, h, (h + 1 == count ? (i + 1) % (count - 1) : h + 1)};
                double bound = 1;
                for (int m = 1; m <= path.length; m++) {
                    IBitSet s = LongBitSet.FACTORY.create();
                    for (int k = 0; k < m; k++) s.set(indices[path[k]]);
                    int accepted = 0, sum = 0;
                    for (int j = 0; j < n; j++) {
                        int hits = 0;
                        for (int k = 0; k < m; k++) if (truth[path[k]][j]) hits++;
                        if (hits < m) {
                            accepted++;
                            sum += hits + 1;
                        }
                    }
                    if (m >= 2) minAccepted = Math.min(minAccepted, accepted);
                    double cov = provider.calculate(s);
                    double beta = provider.violationFraction(s);
                    check(cov == (accepted == 0 ? 0 : (double) sum / (m * accepted)), "coverage");
                    check(beta == (double) (n - accepted) / n, "violation fraction");
                    check(cov <= bound + 1e-12, "extension exceeds parent bound");
                    bound = beta + (1 - beta) * (m * cov + 1) / (m + 1);
                    if (m == 3) {
                        provider.clearCache();
                        check(provider.calculate(s) == cov && provider.violationFraction(s) == beta,
                                "sample changed after cache reset");
                    }
                }
            }
        }
        check(provider.minAccepted() == minAccepted, "minimum non-violating count");
        System.out.println("PASS n=" + n + " predicates=" + count + " minAccepted=" + minAccepted);
    }
}
