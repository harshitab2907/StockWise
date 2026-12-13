package com.stockwise.web;

import com.stockwise.model.DemandRecord;
import com.stockwise.model.HistoricalDemand;
import com.stockwise.model.Inventory;
import com.stockwise.model.Prediction;
import com.stockwise.model.Prediction.MonthConsumption;
import com.stockwise.model.StockHistory;
import com.stockwise.model.Student;
import com.stockwise.service.ReportService.CategoryValuationSummary;
import com.stockwise.service.ReportService.ConsumptionMatrix;
import com.stockwise.service.ReportService.DashboardMetrics;
import com.stockwise.service.ReportService.MonthlyDemandAggregate;
import com.stockwise.service.StockAlertService.StockAlertItem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Zero-dependency JSON serializer and flat-object parser written in pure Java.
 */
public class JsonUtil {

    private JsonUtil() {}

    public static String escape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"'  -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    public static String q(String s) {
        return s == null ? "null" : "\"" + escape(s) + "\"";
    }

    public static String errorJson(String message) {
        return "{\"error\":" + q(message == null ? "Unexpected error" : message) + "}";
    }

    public static String inventoryToJson(Inventory i) {
        return "{"
                + "\"itemId\":" + q(i.getItemId())
                + ",\"itemName\":" + q(i.getItemName())
                + ",\"category\":" + q(i.getCategory())
                + ",\"description\":" + q(i.getDescription())
                + ",\"availableQuantity\":" + i.getAvailableQuantity()
                + ",\"price\":" + i.getPrice()
                + ",\"minimumStock\":" + i.getMinimumStock()
                + ",\"dateAdded\":" + q(i.getDateAdded().toString())
                + ",\"status\":" + q(i.getStockStatus().name())
                + ",\"statusDisplay\":" + q(i.getStockStatus().getDisplayName())
                + ",\"valuation\":" + String.format(java.util.Locale.US, "%.2f", i.getAvailableQuantity() * i.getPrice())
                + "}";
    }

    public static String studentToJson(Student s) {
        return "{"
                + "\"studentId\":" + q(s.getStudentId())
                + ",\"studentName\":" + q(s.getStudentName())
                + ",\"rollNumber\":" + q(s.getRollNumber())
                + ",\"department\":" + q(s.getDepartment())
                + ",\"email\":" + q(s.getEmail())
                + ",\"phoneNumber\":" + q(s.getPhoneNumber())
                + "}";
    }

    public static String demandToJson(DemandRecord d) {
        return "{"
                + "\"demandId\":" + q(d.getDemandId())
                + ",\"studentId\":" + q(d.getStudentId())
                + ",\"itemId\":" + q(d.getItemId())
                + ",\"requestedQuantity\":" + d.getRequestedQuantity()
                + ",\"requestDate\":" + q(d.getRequestDate().toString())
                + ",\"status\":" + q(d.getStatus().name())
                + ",\"remarks\":" + q(d.getRemarks())
                + "}";
    }

    public static String historyToJson(StockHistory h) {
        return "{"
                + "\"historyId\":" + q(h.getHistoryId())
                + ",\"itemId\":" + q(h.getItemId())
                + ",\"transactionType\":" + q(h.getTransactionType().name())
                + ",\"quantityChanged\":" + h.getQuantityChanged()
                + ",\"transactionDate\":" + q(h.getTransactionDate().toString())
                + ",\"remarks\":" + q(h.getRemarks())
                + "}";
    }

    public static String historicalDemandToJson(HistoricalDemand hd) {
        return "{"
                + "\"id\":" + q(hd.getId())
                + ",\"itemId\":" + q(hd.getItemId())
                + ",\"yearMonth\":" + q(hd.getYearMonth().toString())
                + ",\"consumedQuantity\":" + hd.getConsumedQuantity()
                + ",\"remarks\":" + q(hd.getRemarks())
                + "}";
    }

    public static String predictionToJson(Prediction p) {
        StringBuilder refs = new StringBuilder("[");
        List<MonthConsumption> list = p.getReferenceMonths();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) refs.append(',');
            MonthConsumption mc = list.get(i);
            refs.append("{")
                .append("\"yearMonth\":").append(q(mc.getYearMonth().toString()))
                .append(",\"consumedQuantity\":").append(mc.getConsumedQuantity())
                .append(",\"covered\":").append(mc.isCovered())
                .append(",\"sourceDescription\":").append(q(mc.getSourceDescription()))
                .append("}");
        }
        refs.append(']');

        return "{"
                + "\"predictionId\":" + q(p.getPredictionId())
                + ",\"itemId\":" + q(p.getItemId())
                + ",\"targetYearMonth\":" + q(p.getTargetYearMonth().toString())
                + ",\"predictedDemand\":" + String.format(java.util.Locale.US, "%.2f", p.getPredictedDemand())
                + ",\"suggestedRestockQuantity\":" + p.getSuggestedRestockQuantity()
                + ",\"predictionDate\":" + q(p.getPredictionDate().toString())
                + ",\"status\":" + q(p.getStatus().name())
                + ",\"highDemand\":" + p.isHighDemand()
                + ",\"referenceMonths\":" + refs
                + ",\"explanation\":" + q(p.getExplanation())
                + "}";
    }

    public static String alertToJson(StockAlertItem a) {
        return "{"
                + "\"itemId\":" + q(a.getItemId())
                + ",\"itemName\":" + q(a.getItemName())
                + ",\"category\":" + q(a.getCategory())
                + ",\"currentStock\":" + a.getCurrentStock()
                + ",\"minimumStock\":" + a.getMinimumStock()
                + ",\"stockStatus\":" + q(a.getStockStatus().name())
                + ",\"predictedDemand\":" + (a.getPredictedDemand() == null ? "null" : String.format(java.util.Locale.US, "%.2f", a.getPredictedDemand()))
                + ",\"suggestedRestock\":" + (a.getSuggestedRestock() == null ? "null" : a.getSuggestedRestock())
                + ",\"lowStock\":" + a.isLowStock()
                + ",\"outOfStock\":" + a.isOutOfStock()
                + ",\"highDemand\":" + a.isHighDemand()
                + ",\"alertMessage\":" + q(a.getAlertMessage())
                + "}";
    }

    public static String dashboardToJson(DashboardMetrics m,
                                         List<CategoryValuationSummary> categories,
                                         ConsumptionMatrix matrix,
                                         List<MonthlyDemandAggregate> monthly) {
        StringBuilder sb = new StringBuilder();
        sb.append("{")
          .append("\"totalItems\":").append(m.totalItems)
          .append(",\"totalAvailableStock\":").append(m.totalAvailableStock)
          .append(",\"totalInventoryValuation\":").append(String.format(java.util.Locale.US, "%.2f", m.totalInventoryValuation))
          .append(",\"totalStudents\":").append(m.totalStudents)
          .append(",\"totalPendingDemands\":").append(m.totalPendingDemands)
          .append(",\"totalIssuedDemands\":").append(m.totalIssuedDemands)
          .append(",\"totalRejectedDemands\":").append(m.totalRejectedDemands)
          .append(",\"currentMonthIssuedUnits\":").append(m.currentMonthIssuedUnits)
          .append(",\"lowStockCount\":").append(m.lowStockCount)
          .append(",\"outOfStockCount\":").append(m.outOfStockCount)
          .append(",\"highDemandCount\":").append(m.highDemandCount)
          .append(",\"highDemandItemNames\":").append(stringListToJson(m.highDemandItemNames))
          .append(",\"recentTransactions\":[");
        for (int i = 0; i < m.recentTransactions.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(historyToJson(m.recentTransactions.get(i)));
        }
        sb.append("],\"categories\":[");
        for (int i = 0; i < categories.size(); i++) {
            if (i > 0) sb.append(',');
            CategoryValuationSummary c = categories.get(i);
            sb.append("{")
              .append("\"category\":").append(q(c.category))
              .append(",\"itemCount\":").append(c.itemCount)
              .append(",\"totalUnits\":").append(c.totalUnits)
              .append(",\"totalValue\":").append(String.format(java.util.Locale.US, "%.2f", c.totalValue))
              .append("}");
        }
        sb.append("],\"monthly\":[");
        for (int i = 0; i < monthly.size(); i++) {
            if (i > 0) sb.append(',');
            MonthlyDemandAggregate md = monthly.get(i);
            sb.append("{")
              .append("\"yearMonth\":").append(q(md.yearMonth.toString()))
              .append(",\"issuedDemandUnits\":").append(md.issuedDemandUnits)
              .append(",\"historicalDemandUnits\":").append(md.historicalDemandUnits)
              .append(",\"totalConsumedUnits\":").append(md.totalConsumedUnits)
              .append("}");
        }
        sb.append("],\"matrix\":{")
          .append("\"rowItemIds\":").append(stringArrayToJson(matrix.rowItemIds))
          .append(",\"rowItemNames\":").append(stringArrayToJson(matrix.rowItemNames))
          .append(",\"colHeaders\":").append(stringArrayToJson(matrix.colHeaders))
          .append(",\"values\":[");
        for (int r = 0; r < matrix.values.length; r++) {
            if (r > 0) sb.append(',');
            sb.append('[');
            for (int c = 0; c < matrix.values[r].length; c++) {
                if (c > 0) sb.append(',');
                sb.append(matrix.values[r][c]);
            }
            sb.append(']');
        }
        sb.append("]}}");
        return sb.toString();
    }

    public static String stringListToJson(List<String> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(q(list.get(i)));
        }
        sb.append(']');
        return sb.toString();
    }

    public static String stringArrayToJson(String[] arr) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(q(arr[i]));
        }
        sb.append(']');
        return sb.toString();
    }

    /**
     * Parses a flat JSON object string (e.g., {"key":"val","num":10}) into a key->value Map.
     */
    public static Map<String, String> parseFlatObject(String json) {
        Map<String, String> map = new LinkedHashMap<>();
        if (json == null) return map;
        String s = json.trim();
        if (s.startsWith("{")) s = s.substring(1);
        if (s.endsWith("}")) s = s.substring(0, s.length() - 1);

        int i = 0;
        int len = s.length();
        while (i < len) {
            while (i < len && (Character.isWhitespace(s.charAt(i)) || s.charAt(i) == ',')) i++;
            if (i >= len) break;

            if (s.charAt(i) != '"') break;
            int[] nextIdx = new int[1];
            String key = readJsonString(s, i, nextIdx);
            i = nextIdx[0];

            while (i < len && Character.isWhitespace(s.charAt(i))) i++;
            if (i < len && s.charAt(i) == ':') i++;
            while (i < len && Character.isWhitespace(s.charAt(i))) i++;
            if (i >= len) break;

            String val;
            if (s.charAt(i) == '"') {
                val = readJsonString(s, i, nextIdx);
                i = nextIdx[0];
            } else {
                int start = i;
                while (i < len && s.charAt(i) != ',' && s.charAt(i) != '}') i++;
                val = s.substring(start, i).trim();
                if ("null".equals(val)) val = null;
            }
            map.put(key, val);
        }
        return map;
    }

    private static String readJsonString(String s, int quoteStart, int[] outNextIndex) {
        StringBuilder sb = new StringBuilder();
        int i = quoteStart + 1;
        int len = s.length();
        while (i < len) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < len) {
                char next = s.charAt(i + 1);
                switch (next) {
                    case '"'  -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/'  -> sb.append('/');
                    case 'b'  -> sb.append('\b');
                    case 'f'  -> sb.append('\f');
                    case 'n'  -> sb.append('\n');
                    case 'r'  -> sb.append('\r');
                    case 't'  -> sb.append('\t');
                    case 'u'  -> {
                        if (i + 5 < len) {
                            sb.append((char) Integer.parseInt(s.substring(i + 2, i + 6), 16));
                            i += 4;
                        }
                    }
                    default -> sb.append(next);
                }
                i += 2;
            } else if (c == '"') {
                outNextIndex[0] = i + 1;
                return sb.toString();
            } else {
                sb.append(c);
                i++;
            }
        }
        outNextIndex[0] = len;
        return sb.toString();
    }
}

