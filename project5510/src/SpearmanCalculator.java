import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

public class SpearmanCalculator {

    public static class Item {
        int wrpmRank;   // Rank từ WRPM (1..40)
        int expertRank; // 1 = High, 2 = Medium, 3 = Low
    }

    public static void main(String[] args) {
        String csvPath = "requirements_ranked.csv"; // đổi tên file nếu cần

        try {
            List<Item> items = loadData(csvPath);
            double rho = computeSpearman(items);

            System.out.println("=====================================");
            System.out.println("Spearman Rank Correlation Result");
            System.out.println("=====================================");
            System.out.println("Spearman rho = " + rho);
            System.out.println("n = " + items.size());
            System.out.println("=====================================");

        } catch (Exception e) {
            System.out.println("Error calculating Spearman: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Đọc dữ liệu từ CSV
    private static List<Item> loadData(String csvPath) throws Exception {
        List<Item> list = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(csvPath))) {
            String line = br.readLine(); // bỏ dòng header

            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                String[] parts = line.split(",");

                Item it = new Item();

                // Column 0 = Rank
                it.wrpmRank = Integer.parseInt(parts[0].trim());

                // Column 6 = ExpertPriority
                String expert = parts[6].trim();

                // Mã hóa: 1 = High, 2 = Medium, 3 = Low
                if (expert.equalsIgnoreCase("High")) {
                    it.expertRank = 1;
                } else if (expert.equalsIgnoreCase("Medium")) {
                    it.expertRank = 2;
                } else {
                    it.expertRank = 3; // Low
                }

                list.add(it);
            }
        }

        return list;
    }

    // Tính "Spearman" = Pearson correlation giữa Rank và ExpertPriority
    private static double computeSpearman(List<Item> items) {
        int n = items.size();
        double[] x = new double[n]; // WRPM rank
        double[] y = new double[n]; // Expert rank (1,2,3)

        for (int i = 0; i < n; i++) {
            Item it = items.get(i);
            x[i] = it.wrpmRank;
            y[i] = it.expertRank;
        }

        // Tính Pearson correlation giữa x và y
        double meanX = 0.0, meanY = 0.0;
        for (int i = 0; i < n; i++) {
            meanX += x[i];
            meanY += y[i];
        }
        meanX /= n;
        meanY /= n;

        double num = 0.0;
        double sx = 0.0;
        double sy = 0.0;

        for (int i = 0; i < n; i++) {
            double dx = x[i] - meanX;
            double dy = y[i] - meanY;
            num += dx * dy;
            sx += dx * dx;
            sy += dy * dy;
        }

        return num / Math.sqrt(sx * sy);
    }
}
