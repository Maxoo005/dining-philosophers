package pl.dining.export;

import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExcelReportExporterTest {

    @Test
    @DisplayName("xlsx contains every table as a sheet, numbers as numeric cells and a native chart")
    void roundTrip(@TempDir Path dir) throws Exception {
        ReportTable pivot = new ReportTable("Throughput",
                List.of("Strategy", "balanced", "high-contention"),
                List.of(List.of("Waiter", 120.5, 98.25), List.of("Chandy-Misra", 118.0, 101.75)),
                new ReportTable.ChartSpec("Throughput by scenario", "meals / s"));
        ReportTable raw = new ReportTable("Runs", List.of("Strategy", "Meals", "Fair"),
                List.of(List.of("Waiter", 42L, true)));
        Path file = dir.resolve("report.xlsx");

        new ExcelReportExporter().write(List.of(pivot, raw), file);

        try (InputStream in = Files.newInputStream(file); XSSFWorkbook wb = new XSSFWorkbook(in)) {
            assertEquals(2, wb.getNumberOfSheets());
            XSSFSheet sheet = wb.getSheet("Throughput");
            assertEquals("Strategy", sheet.getRow(0).getCell(0).getStringCellValue());
            assertEquals(120.5, sheet.getRow(1).getCell(1).getNumericCellValue(), 1e-9);
            assertEquals(1, sheet.getDrawingPatriarch().getCharts().size());
            assertEquals(42.0, wb.getSheet("Runs").getRow(1).getCell(1).getNumericCellValue(), 1e-9);
            assertTrue(wb.getSheet("Runs").getRow(1).getCell(2).getBooleanCellValue());
        }
    }
}
