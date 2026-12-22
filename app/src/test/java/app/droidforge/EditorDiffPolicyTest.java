package app.droidforge;
import org.junit.Test;
import static org.junit.Assert.*;
public class EditorDiffPolicyTest {
 @Test public void countsMatchingAndDifferentLinePositions() {
  assertEquals("LINE COMPARISON  ·  1 differing line position(s)  ·  2 matching",
   EditorDiffPolicy.summary("a\nb\nc", "a\nB\nc"));
 }
 @Test public void handlesDifferentLineCounts() {
  assertTrue(EditorDiffPolicy.summary("a", "a\nb").contains("1 differing"));
 }
 @Test public void handlesNullAsEmpty() {
  assertTrue(EditorDiffPolicy.summary(null, "").contains("0 differing"));
 }
}