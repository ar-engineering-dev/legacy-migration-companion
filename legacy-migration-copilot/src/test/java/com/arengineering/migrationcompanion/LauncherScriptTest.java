package com.arengineering.migrationcompanion;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LauncherScriptTest {
    @Test
    void portableLauncherKeepsStartupVisible() throws Exception {
        String bat = Files.readString(Path.of("start-companion-portable.bat"));
        assertTrue(bat.contains("companion.log"));
        assertTrue(bat.contains("PASS: panel answered"));
        assertTrue(bat.contains("choice /c YN /t 20 /d N"));
        assertTrue(bat.contains("--no-transfer-progress"));
        assertFalse(bat.contains("/min cmd /c \"set OLLAMA_MODELS"));
    }
}
