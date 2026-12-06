package dev.jbaby.shadwick.examples;

import jakarta.servlet.DispatcherType;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.protocol.http.WicketFilter;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.error.ErrorPage;
import org.springframework.boot.web.error.ErrorPageRegistrar;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;

/** Runs the showcase on Spring Boot's embedded server: {@code ./mvnw spring-boot:run -pl shadwick-examples}. */
@SpringBootApplication
public class ShadwickExamplesApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShadwickExamplesApplication.class, args);
    }

    @Bean
    WebApplication wicketApp() {
        return new ExamplesApplication();
    }

    // Wicket also answers the container's error dispatches, so the 404 mapped below renders Shadwick's page
    @Bean
    FilterRegistrationBean<WicketFilter> wicketFilter(WebApplication wicketApp) {
        WicketFilter filter = new WicketFilter(wicketApp);
        filter.setFilterPath("/");
        FilterRegistrationBean<WicketFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setDispatcherTypes(DispatcherType.REQUEST, DispatcherType.ERROR);
        return registration;
    }

    // An address nothing answers shows SwNotFoundPage, mounted at /not-found
    @Bean
    ErrorPageRegistrar notFoundPage() {
        return registry -> registry.addErrorPages(new ErrorPage(HttpStatus.NOT_FOUND, "/not-found"));
    }
}
