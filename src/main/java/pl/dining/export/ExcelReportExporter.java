package pl.dining.export;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xddf.usermodel.XDDFColor;
import org.apache.poi.xddf.usermodel.XDDFShapeProperties;
import org.apache.poi.xddf.usermodel.XDDFSolidFillProperties;
import org.apache.poi.xddf.usermodel.chart.AxisCrossBetween;
import org.apache.poi.xddf.usermodel.chart.AxisCrosses;
import org.apache.poi.xddf.usermodel.chart.AxisPosition;
import org.apache.poi.xddf.usermodel.chart.BarDirection;
import org.apache.poi.xddf.usermodel.chart.BarGrouping;
import org.apache.poi.xddf.usermodel.chart.ChartTypes;
import org.apache.poi.xddf.usermodel.chart.LegendPosition;
import org.apache.poi.xddf.usermodel.chart.XDDFBarChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFCategoryAxis;
import org.apache.poi.xddf.usermodel.chart.XDDFChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFChartLegend;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSourcesFactory;
import org.apache.poi.xddf.usermodel.chart.XDDFNumericalDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFValueAxis;
import org.apache.poi.xssf.usermodel.XSSFChart;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import pl.dining.benchmark.BenchmarkReport;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ExcelReportExporter implements ReportExporter {

    private static final int[][] PALETTE = {
            {0, 114, 178}, {230, 159, 0}, {0, 158, 115}, {204, 121, 167},
            {86, 180, 233}, {213, 94, 0}, {240, 228, 66}, {0, 0, 0}};

    private static final int MAX_COLUMN_WIDTH = 60 * 256;

    @Override
    public String format() {
        return "xlsx";
    }

    @Override
    public List<Path> export(BenchmarkReport report, Path directory, String baseName) throws IOException {
        Files.createDirectories(directory);
        Path file = directory.resolve(baseName + ".xlsx");
        write(ReportTables.from(report), file);
        return List.of(file);
    }

    public void write(List<ReportTable> tables, Path file) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Styles styles = new Styles(workbook);
            for (ReportTable table : tables) {
                XSSFSheet sheet = workbook.createSheet(WorkbookUtil.createSafeSheetName(table.name()));
                writeTable(sheet, table, styles);
                if (table.hasChart() && !table.rows().isEmpty()) {
                    addBarChart(sheet, table);
                }
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                workbook.write(out);
            }
        }
    }

    private void writeTable(XSSFSheet sheet, ReportTable table, Styles styles) {
        Row header = sheet.createRow(0);
        header.setHeightInPoints(32);
        for (int c = 0; c < table.headers().size(); c++) {
            Cell cell = header.createCell(c);
            cell.setCellValue(table.headers().get(c));
            cell.setCellStyle(styles.header);
        }
        int r = 1;
        for (List<Object> values : table.rows()) {
            Row row = sheet.createRow(r++);
            for (int c = 0; c < values.size(); c++) {
                setCell(row.createCell(c), values.get(c), styles);
            }
        }
        sheet.createFreezePane(0, 1);
        int lastRow = Math.max(1, table.rows().size());
        sheet.setAutoFilter(new CellRangeAddress(0, lastRow, 0, table.headers().size() - 1));
        for (int c = 0; c < table.headers().size(); c++) {
            sheet.autoSizeColumn(c);
            if (sheet.getColumnWidth(c) > MAX_COLUMN_WIDTH) {
                sheet.setColumnWidth(c, MAX_COLUMN_WIDTH);
            }
        }
    }

    private static void setCell(Cell cell, Object value, Styles styles) {
        if (value instanceof Double || value instanceof Float) {
            cell.setCellValue(((Number) value).doubleValue());
            cell.setCellStyle(styles.decimal);
        } else if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
            cell.setCellStyle(styles.integer);
        } else if (value instanceof Boolean bool) {
            cell.setCellValue(bool);
            cell.setCellStyle(styles.text);
        } else {
            cell.setCellValue(String.valueOf(value));
            cell.setCellStyle(styles.text);
        }
    }

    private void addBarChart(XSSFSheet sheet, ReportTable table) {
        int columns = table.headers().size();
        int lastRow = table.rows().size();

        XSSFDrawing drawing = sheet.createDrawingPatriarch();
        XSSFClientAnchor anchor = drawing.createAnchor(0, 0, 0, 0,
                columns + 1, 1, columns + 14, Math.max(24, lastRow + 8));
        XSSFChart chart = drawing.createChart(anchor);
        chart.setTitleText(table.chart().title());
        chart.setTitleOverlay(false);

        XDDFChartLegend legend = chart.getOrAddLegend();
        legend.setPosition(LegendPosition.BOTTOM);

        XDDFCategoryAxis xAxis = chart.createCategoryAxis(AxisPosition.BOTTOM);
        XDDFValueAxis yAxis = chart.createValueAxis(AxisPosition.LEFT);
        yAxis.setTitle(table.chart().axisTitleY());
        yAxis.setCrosses(AxisCrosses.AUTO_ZERO);
        yAxis.setCrossBetween(AxisCrossBetween.BETWEEN);

        XDDFDataSource<String> categories = XDDFDataSourcesFactory.fromStringCellRange(sheet,
                new CellRangeAddress(1, lastRow, 0, 0));
        XDDFBarChartData data = (XDDFBarChartData) chart.createData(ChartTypes.BAR, xAxis, yAxis);
        data.setBarDirection(BarDirection.COL);
        data.setBarGrouping(BarGrouping.CLUSTERED);
        data.setVaryColors(false);

        for (int c = 1; c < columns; c++) {
            XDDFNumericalDataSource<Double> values = XDDFDataSourcesFactory.fromNumericCellRange(sheet,
                    new CellRangeAddress(1, lastRow, c, c));
            XDDFChartData.Series series = data.addSeries(categories, values);
            series.setTitle(table.headers().get(c), new CellReference(sheet.getSheetName(), 0, c, true, true));
        }
        chart.plot(data);

        for (int i = 0; i < data.getSeriesCount(); i++) {
            int[] rgb = PALETTE[i % PALETTE.length];
            XDDFSolidFillProperties fill = new XDDFSolidFillProperties(
                    XDDFColor.from(new byte[]{(byte) rgb[0], (byte) rgb[1], (byte) rgb[2]}));
            XDDFChartData.Series series = data.getSeries(i);
            XDDFShapeProperties properties = series.getShapeProperties();
            if (properties == null) {
                properties = new XDDFShapeProperties();
            }
            properties.setFillProperties(fill);
            series.setShapeProperties(properties);
        }
    }

    private static final class Styles {
        final CellStyle header;
        final CellStyle text;
        final CellStyle integer;
        final CellStyle decimal;

        Styles(XSSFWorkbook wb) {
            Font bold = wb.createFont();
            bold.setBold(true);
            bold.setColor(IndexedColors.WHITE.getIndex());

            header = wb.createCellStyle();
            header.setFont(bold);
            header.setFillForegroundColor(IndexedColors.GREY_80_PERCENT.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setAlignment(HorizontalAlignment.CENTER);
            header.setVerticalAlignment(VerticalAlignment.CENTER);
            header.setWrapText(true);
            header.setBorderBottom(BorderStyle.THIN);

            DataFormat format = wb.createDataFormat();
            text = wb.createCellStyle();
            integer = wb.createCellStyle();
            integer.setDataFormat(format.getFormat("#,##0"));
            decimal = wb.createCellStyle();
            decimal.setDataFormat(format.getFormat("#,##0.000"));
        }
    }
}
