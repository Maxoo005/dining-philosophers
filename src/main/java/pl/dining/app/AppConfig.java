package pl.dining.app;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pl.dining.export.CsvReportExporter;
import pl.dining.export.ExcelReportExporter;
import pl.dining.export.ReportExporter;

@Configuration(proxyBeanMethods = false)
public class AppConfig {

    @Bean
    ReportExporter excelReportExporter() {
        return new ExcelReportExporter();
    }

    @Bean
    ReportExporter csvReportExporter() {
        return new CsvReportExporter();
    }
}
