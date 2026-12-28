package com.arengineering.migrationcompanion;

import com.arengineering.migrationcompanion.rules.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RuleCatalogExpansionTest {

    @TempDir Path project;

    private List<Finding> scan(String file, String content) throws Exception {
        Path target = project.resolve(file);
        Files.createDirectories(target.getParent());
        Files.writeString(target, content);
        RuleEngine engine = new RuleEngine();
        engine.setPath(new MigrationPath(2, 3, 8, 21));
        return engine.scan(project);
    }

    @ParameterizedTest
    @CsvSource({
        "javax-ws-rs, import javax.ws.rs.GET;",
        "javax-websocket, import javax.websocket.Session;",
        "javax-mail, import javax.mail.Message;",
        "jaxb-removed, import javax.xml.bind.JAXBContext;",
        "javax-activation, import javax.activation.DataSource;",
        "webmvc-adapter, class C extends WebMvcConfigurerAdapter {}",
        "oauth2-legacy, @EnableAuthorizationServer class C {}",
        "ehcache2, import net.sf.ehcache.Cache;"
    })
    void detectsExpandedRules(String ruleId, String line) throws Exception {
        List<Finding> findings = scan("src/main/java/A.java", line + "\n");
        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals(ruleId)),
                () -> "missing " + ruleId + " in " + findings);
    }

    @Test
    void jakartaSnippetsAreCopyPasteReady() throws Exception {
        List<Finding> findings = scan("src/main/java/A.java",
                "import javax.ws.rs.GET;\nimport javax.xml.bind.JAXBContext;\n");
        assertTrue(findings.stream().anyMatch(f -> f.suggestedCode().equals("import jakarta.ws.rs.GET;")));
        assertTrue(findings.stream().anyMatch(f -> f.suggestedCode().equals("import jakarta.xml.bind.JAXBContext;")));
    }

    @Test
    void detectsPropertyRules() throws Exception {
        List<Finding> findings = scan("src/main/resources/application.properties",
                "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQL95Dialect\n"
                        + "management.endpoints.web.exposure.include=*\n");
        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("hibernate-dialect")));
        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("actuator-endpoints-old")));
    }

    @Test
    void catalogHasUniqueIdsAndAdvice() {
        List<MigrationRule> rules = RuleCatalog.all();
        assertEquals(rules.size(), rules.stream().map(MigrationRule::id).distinct().count());
        assertTrue(rules.size() >= 45, "expected expanded catalog, got " + rules.size());
        assertTrue(rules.stream().allMatch(r -> !r.explanation().isBlank() && !r.recommendedStep().isBlank()));
    }
}
