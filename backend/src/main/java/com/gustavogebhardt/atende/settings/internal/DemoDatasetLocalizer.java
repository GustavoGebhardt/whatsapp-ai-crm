package com.gustavogebhardt.atende.settings.internal;

import com.gustavogebhardt.atende.shared.DemoLocale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
public class DemoDatasetLocalizer implements ApplicationRunner {

    private final DataSource dataSource;
    private final String locale;

    public DemoDatasetLocalizer(
            DataSource dataSource,
            @Value("${atende.demo.locale:pt-BR}") String locale
    ) {
        this.dataSource = dataSource;
        this.locale = DemoLocale.normalize(locale);
    }

    @Override
    public void run(ApplicationArguments args) {
        apply(locale);
    }

    public void apply(String requestedLocale) {
        String normalized = DemoLocale.normalize(requestedLocale);
        String script = DemoLocale.english(normalized) ? "db/demo/en.sql" : "db/demo/pt-BR.sql";
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(new ClassPathResource(script));
        populator.setSeparator(";");
        populator.execute(dataSource);
    }
}
