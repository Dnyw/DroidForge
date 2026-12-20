package app.droidforge;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class TerminalPolicyTest {
    @Test public void parsesSupportedCommandsAndRejectsShellExecution() {
        assertTrue(TerminalPolicy.isSupported("help"));
        assertTrue(TerminalPolicy.isSupported("run android-build"));
        assertFalse(TerminalPolicy.isSupported("rm -rf /"));
        assertFalse(TerminalPolicy.isSupported("sh"));
    }
    @Test public void validatesAndPersistsEnvironmentVariables() {
        assertTrue(TerminalPolicy.isValidVariable("ANDROID_HOME"));
        assertFalse(TerminalPolicy.isValidVariable("BAD=KEY"));
        LinkedHashMap<String,String> values=new LinkedHashMap<>();
        values.put("MODE","debug");
        assertEquals("debug",TerminalPolicy.parseVariables(TerminalPolicy.serializeVariables(values)).get("MODE"));
    }
    @Test public void boundsCommandHistory() {
        List<String> h=TerminalPolicy.appendHistory(Arrays.asList("one","two"),"three",2);
        assertEquals(Arrays.asList("two","three"),h);
    }
    @Test public void validatesOnlyKnownCloudTasks() {
        assertTrue(TerminalPolicy.isTask("android-build"));
        assertFalse(TerminalPolicy.isTask("arbitrary-shell"));
    }
}