package app.droidforge;
import org.junit.Test;
import static org.junit.Assert.*;
public class ProjectSearchPolicyTest {
 @Test public void countsMatchesWithCaseOption(){assertEquals(2,ProjectSearchPolicy.count("Foo foo FOO","foo",false));assertEquals(1,ProjectSearchPolicy.count("Foo foo","Foo",true));}
 @Test public void replacesLiteralText(){assertEquals("x$1 x$1",ProjectSearchPolicy.replace("a+b a+b","a+b","x$1",true));}
 @Test public void emptyQueryDoesNotChangeSource(){assertEquals("abc",ProjectSearchPolicy.replace("abc","","z",false));}
}
