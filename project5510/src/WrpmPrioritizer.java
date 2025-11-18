import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Weighted Requirements Prioritization Model (WRPM)
 *
 * - Input  CSV: ID,Impact,Cost,RiskReduction,StakeholderValue,ExpertPriority
 * - Output CSV: Rank + original columns + WRPMScore
 *
 * Assumptions:
 *  - Attributes are already normalized to [0,1].
 *  - Higher Impact, RiskReduction, StakeholderValue => higher priority.
 *  - Higher Cost => lower priority, so we use (1 - cost) in the score.
 */
public class WrpmPrioritizer {

    // ======== CONFIGURABLE WEIGHTS (you can change these) ========
    private static final double W_IMPACT = 0.35;
    private static final double W_COST   = 0.20; // applied on (1 - cost)
    private static final double W_RISK   = 0.25;
    private static final double W_VALUE  = 0.20;

    // Set to true if you want to normalize attributes from raw values.
    private static final boolean NORMALIZE_ATTRIBUTES = false;

    public static void main(String[] args) {
        // You can change input/output file paths here:
        String inputCsv  = "req1.csv";
        String outputCsv = "requirements_ranked.csv";

        try {
            List<Requirement> requirements = loadRequirements(inputCsv);

            if (NORMALIZE_ATTRIBUTES) {
                normalizeAttributes(requirements);
            }

            computeWrpmScores(requirements);

            // Sort by WRPM score in descending order
            requirements.sort(
                Comparator.comparingDouble(
                    Requirement::getWrpmScore).reversed());

            writeRankedRequirements(outputCsv, requirements);

            System.out.println("WRPM ranking completed.");
            System.out.println("Output written to: " + outputCsv);
            System.out.println("Top 40 requirements:");
            for (int i = 0; i < Math.min(40, requirements.size()); i++) {
                Requirement r = requirements.get(i);
                System.out.printf(
                        "%d. %s -> score = %.4f (Impact=%.2f, Cost=%.2f, Risk=%.2f, Value=%.2f, Label=%s)%n",
                        (i + 1),
                        r.id,
                        r.wrpmScore,
                        r.impact,
                        r.cost,
                        r.riskReduction,
                        r.stakeholderValue,
                        r.expertPriority
                );
            }

        } catch (IOException e) {
            System.err.println("Error while processing CSV: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ===================== DATA MODEL =====================

    public static class Requirement {
        String id;
        double impact;
        double cost;
        double riskReduction;
        double stakeholderValue;
        String expertPriority; // e.g., High / Medium / Low
        double wrpmScore;

        public double getWrpmScore() {
            return wrpmScore;
        }
    }

    // ===================== CSV LOADING =====================

    /**
     * Reads requirements from a CSV file.
     * Expected header:
     * ID,Impact,Cost,RiskReduction,StakeholderValue,ExpertPriority
     */
    private static List<Requirement> loadRequirements(String csvPath) throws IOException {
        List<Requirement> list = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(csvPath))) {
            String line = br.readLine(); // header
            if (line == null) {
                throw new IOException("Empty CSV file: " + csvPath);
            }

            int lineNo = 1;
            while ((line = br.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] parts = line.split(",");
                if (parts.length < 6) {
                    throw new IOException("Invalid CSV format at line " + lineNo
                            + ". Expected 6 columns, got " + parts.length);
                }

                Requirement r = new Requirement();
                r.id               = parts[0].trim();
                r.impact           = Double.parseDouble(parts[1].trim());
                r.cost             = Double.parseDouble(parts[2].trim());
                r.riskReduction    = Double.parseDouble(parts[3].trim());
                r.stakeholderValue = Double.parseDouble(parts[4].trim());
                r.expertPriority   = parts[5].trim();

                list.add(r);
            }
        }

        return list;
    }

    // ===================== NORMALIZATION (OPTIONAL) =====================

    /**
     * Min-max normalization on Impact, Cost, RiskReduction, StakeholderValue.
     * Only used if NORMALIZE_ATTRIBUTES = true.
     */
    private static void normalizeAttributes(List<Requirement> list) {
        if (list.isEmpty()) {
            return;
        }

        double minImp = Double.POSITIVE_INFINITY, maxImp = Double.NEGATIVE_INFINITY;
        double minCost = Double.POSITIVE_INFINITY, maxCost = Double.NEGATIVE_INFINITY;
        double minRisk = Double.POSITIVE_INFINITY, maxRisk = Double.NEGATIVE_INFINITY;
        double minVal = Double.POSITIVE_INFINITY, maxVal = Double.NEGATIVE_INFINITY;

        for (Requirement r : list) {
            minImp = Math.min(minImp, r.impact);
            maxImp = Math.max(maxImp, r.impact);

            minCost = Math.min(minCost, r.cost);
            maxCost = Math.max(maxCost, r.cost);

            minRisk = Math.min(minRisk, r.riskReduction);
            maxRisk = Math.max(maxRisk, r.riskReduction);

            minVal = Math.min(minVal, r.stakeholderValue);
            maxVal = Math.max(maxVal, r.stakeholderValue);
        }

        for (Requirement r : list) {
            r.impact = safeMinMax(r.impact, minImp, maxImp);
            r.cost   = safeMinMax(r.cost,   minCost, maxCost);
            r.riskReduction    = safeMinMax(r.riskReduction,    minRisk, maxRisk);
            r.stakeholderValue = safeMinMax(r.stakeholderValue, minVal,  maxVal);
        }
    }

    private static double safeMinMax(double value, double min, double max) {
        if (Double.compare(min, max) == 0) {
            return 0.0; // all values same -> map to 0
        }
        return (value - min) / (max - min);
    }

    // ===================== WRPM SCORE CALCULATION =====================

    /**
     * Compute WRPM score for each requirement.
     * Cost is inverted using (1 - cost) because higher cost => lower priority.
     */
    private static void computeWrpmScores(List<Requirement> list) {
        for (Requirement r : list) {
            double effectiveCost = 1.0 - r.cost; // penalize high cost
            r.wrpmScore =
                    (r.impact           * W_IMPACT) +
                    (effectiveCost      * W_COST)   +
                    (r.riskReduction    * W_RISK)   +
                    (r.stakeholderValue * W_VALUE);
        }
    }

    // ===================== WRITE OUTPUT CSV =====================

    /**
     * Writes ranked requirements to a CSV file.
     * Header:
     * Rank,ID,Impact,Cost,RiskReduction,StakeholderValue,ExpertPriority,WRPMScore
     */
    private static void writeRankedRequirements(String csvPath, List<Requirement> list) throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(csvPath))) {
            bw.write("Rank,ID,Impact,Cost,RiskReduction,StakeholderValue,ExpertPriority,WRPMScore");
            bw.newLine();

            int rank = 1;
            for (Requirement r : list) {
                bw.write(rank + ","
                        + r.id + ","
                        + String.format("%.4f", r.impact) + ","
                        + String.format("%.4f", r.cost) + ","
                        + String.format("%.4f", r.riskReduction) + ","
                        + String.format("%.4f", r.stakeholderValue) + ","
                        + r.expertPriority + ","
                        + String.format("%.6f", r.wrpmScore));
                bw.newLine();
                rank++;
            }
        }
    }
}
