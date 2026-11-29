package in.vedyya.ultron;
import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.RobolectricTestRunner;import org.robolectric.annotation.Config;
import java.util.*;import org.json.*;import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=29)
public class AnswerTest {
 @Test public void followupAndSpokenResponse()throws Exception{
  List<JSONObject> chat=Arrays.asList(GeminiAnswers.turn("user","What is DNS?"),GeminiAnswers.turn("model","DNS finds addresses."));
  JSONObject req=GeminiAnswers.body(chat,"Give me an example","Marathi");
  assertEquals(3,req.getJSONArray("contents").length());assertTrue(req.getJSONObject("systemInstruction").toString().contains("Marathi"));
  assertEquals("Answer",GeminiAnswers.extract(new JSONObject("{\"candidates\":[{\"content\":{\"parts\":[{\"thought\":true,\"text\":\"internal\"},{\"text\":\"Answer\"}]}}]}")));
 }
}